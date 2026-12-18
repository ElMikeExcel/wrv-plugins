package excelemfixes.bedrockabilities;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * The packet seam of the guide-text leg (ExcelEMFixes v39):
 * a per-player Netty write-path handler that rewrites
 * EliteMobs' class-skills tutorial lines into the player's
 * own input style before the packet is encoded.
 *
 * WHY THIS SHAPE: EliteMobs hardcodes the tutorial text in
 * ClassSkillTutorial and sends it with Player.sendMessage -
 * no config key, no lang file, no event (v39 RESEARCH.md).
 * The outgoing system-chat packet on the player's own
 * connection is the only place the text can change.
 *
 * THE HOUSE PATTERN: this is the CalmBars gate's injection
 * (live on this pack's server since Nov 24, 2026) re-pointed
 * at a different packet: same anchor search (the pipeline
 * entry holding the server's Connection, else
 * "packet_handler", else "encoder"), same addBefore on the
 * channel's event loop, same reflection posture as the
 * quest-giver-glow bridge - resolve every internal class
 * once, and if anything fails to resolve on a future server
 * build the bridge reports unavailable and the leg idles.
 * CalmBars' gate sits ahead of protocol translation, which
 * is why the same position serves Bedrock players through
 * Geyser's translation of the same packets.
 *
 * FAIL-OPEN BY CONSTRUCTION: the handler never cancels a
 * write and never delays one. It inspects ONLY the
 * system-chat packet class; every other packet object
 * passes through as the same reference. A packet is
 * replaced only when its whole plain text is byte-for-byte
 * one of the four stock tutorial bodies (GuideText) AND
 * the rewriter returns a styled line for the recipient;
 * the replacement is a new packet carrying the styled
 * component and the original overlay flag. The whole
 * inspect/replace step is wrapped so ANY failure falls
 * back to writing the original packet - the worst case on
 * any error is the stock text the player would have seen
 * anyway.
 *
 * Verified against the live build's server jar (Paper
 * 26.3): ClientboundSystemChatPacket is a record
 * (Component content, boolean overlay) with a public
 * constructor taking a Kyori Adventure Component directly,
 * so the styled line rides Paper's own conversion - no
 * internal component factory is touched.
 */
public final class GuideTextBridge {

    /** The decision surface: styled legacy line for a plain-text
     *  tutorial line addressed to this player, or null to pass
     *  the packet through untouched. Implemented by
     *  GuideTextRuntime; called on the channel's event loop. */
    public interface Rewriter {
        String rewrite(UUID playerId, String plainText);
    }

    public static final String HANDLER_NAME = "excelemfixes_guide_text";

    private static volatile boolean resolved;
    private static volatile boolean unavailable;

    private static Class<?> packetClass;
    private static Constructor<?> packetConstructor;
    private static Method contentAccessor;
    private static Method overlayAccessor;
    private static Method componentGetString;

    private GuideTextBridge() {}

    public static boolean available() {
        if (unavailable) return false;
        if (!resolved) resolve();
        return !unavailable;
    }

    private static synchronized void resolve() {
        if (resolved || unavailable) return;
        try {
            packetClass = Class.forName(
                    "net.minecraft.network.protocol.game."
                            + "ClientboundSystemChatPacket");
            Class<?> componentClass = Class.forName(
                    "net.minecraft.network.chat.Component");
            contentAccessor = packetClass.getMethod("content");
            overlayAccessor = packetClass.getMethod("overlay");
            componentGetString = componentClass.getMethod("getString");
            // Paper's own Adventure-accepting constructor
            // (Paper 26.3 server jar, verified by javap).
            packetConstructor = packetClass.getConstructor(
                    Component.class, boolean.class);
            resolved = true;
        } catch (Throwable t) {
            unavailable = true;
        }
    }

    // ------------------------------------------------------ rewriting

    /**
     * The packet to write in place of msg, or msg itself
     * when nothing about it should change. Never throws:
     * any failure returns msg (fail-open).
     */
    static Object maybeRewrite(Rewriter rewriter, UUID playerId,
                               Object msg) {
        try {
            if (rewriter == null || msg == null
                    || !packetClass.isInstance(msg)) {
                return msg;
            }
            Object content = contentAccessor.invoke(msg);
            if (content == null) {
                return msg;
            }
            Object text = componentGetString.invoke(content);
            if (!(text instanceof String plain) || plain.isEmpty()) {
                return msg;
            }
            String styled = rewriter.rewrite(playerId, plain);
            if (styled == null) {
                return msg;
            }
            boolean overlay = (Boolean) overlayAccessor.invoke(msg);
            Component component = LegacyComponentSerializer
                    .legacyAmpersand().deserialize(styled);
            return packetConstructor.newInstance(component, overlay);
        } catch (Throwable t) {
            return msg;
        }
    }

    // ------------------------------------------------------ injection

    /**
     * Inserts the rewrite handler into the player's channel
     * pipeline. Runs the mutation on the channel's event
     * loop (the CalmBars discipline). Returns false when
     * the bridge is unavailable or the channel cannot be
     * reached yet - the caller treats that as "stock text
     * for this player", never as an error worth a retry
     * storm; the runtime retries once on a short delay,
     * like CalmBars.
     */
    public static boolean install(Player player, Rewriter rewriter) {
        if (!available() || player == null || rewriter == null) {
            return false;
        }
        Channel channel = channelOf(player);
        if (channel == null) {
            return false;
        }
        Object connection = connectionOf(player);
        UUID playerId = player.getUniqueId();
        channel.eventLoop().execute(() -> {
            try {
                if (channel.pipeline().get(HANDLER_NAME) != null) {
                    return;
                }
                String anchor = null;
                for (java.util.Map.Entry<String,
                        io.netty.channel.ChannelHandler> e
                        : channel.pipeline()) {
                    Object h = e.getValue();
                    if (h == connection
                            || h.getClass().getName().equals(
                                    "net.minecraft.network.Connection")) {
                        anchor = e.getKey();
                        break;
                    }
                }
                if (anchor == null
                        && channel.pipeline().get("packet_handler") != null) {
                    anchor = "packet_handler";
                }
                if (anchor == null
                        && channel.pipeline().get("encoder") != null) {
                    anchor = "encoder";
                }
                Handler handler = new Handler(rewriter, playerId);
                if (anchor != null) {
                    channel.pipeline().addBefore(anchor, HANDLER_NAME,
                            handler);
                } else {
                    channel.pipeline().addLast(HANDLER_NAME, handler);
                }
            } catch (Throwable t) {
                // Fail-open: this player simply keeps stock text.
            }
        });
        return true;
    }

    /** Removes the handler from the player's channel, if present. */
    public static void remove(Player player) {
        if (player == null) {
            return;
        }
        Channel channel = channelOf(player);
        if (channel == null) {
            return;
        }
        channel.eventLoop().execute(() -> {
            try {
                if (channel.pipeline().get(HANDLER_NAME) != null) {
                    channel.pipeline().remove(HANDLER_NAME);
                }
            } catch (Throwable t) {
                // Connection already gone - nothing to clean.
            }
        });
    }

    // ------------------------------------------------------ the handler

    /** Thin shell: every decision lives behind the Rewriter. */
    public static final class Handler extends ChannelDuplexHandler {

        private final Rewriter rewriter;
        private final UUID playerId;

        public Handler(Rewriter rewriter, UUID playerId) {
            this.rewriter = rewriter;
            this.playerId = playerId;
        }

        @Override
        public void write(ChannelHandlerContext ctx, Object msg,
                          ChannelPromise promise) throws Exception {
            Object out = msg;
            if (available()) {
                out = maybeRewrite(rewriter, playerId, msg);
            }
            super.write(ctx, out, promise);
        }
    }

    // ------------------------------------------------------ connection

    /** The packet listener riding the player's handle
     *  (handle.connection), or null. Per-object lookup, like
     *  the glow bridge: runtime classes differ per build. */
    private static Object listenerOf(Player player) {
        try {
            Method m = player.getClass().getMethod("getHandle");
            Object handle = m.invoke(player);
            if (handle == null) return null;
            Field f = findPublicField(handle.getClass(), "connection");
            return f == null ? null : f.get(handle);
        } catch (Throwable t) {
            return null;
        }
    }

    /** The server's Connection object for the player, or null. */
    private static Object connectionOf(Player player) {
        try {
            Object listener = listenerOf(player);
            if (listener == null) return null;
            Field f = findPublicField(listener.getClass(), "connection");
            return f == null ? null : f.get(listener);
        } catch (Throwable t) {
            return null;
        }
    }

    /** The player's Netty channel, or null. */
    private static Channel channelOf(Player player) {
        try {
            Object connection = connectionOf(player);
            if (connection == null) return null;
            Field f = findPublicField(connection.getClass(), "channel");
            if (f == null) return null;
            Object channel = f.get(connection);
            return channel instanceof Channel ch ? ch : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Field findPublicField(Class<?> c, String name) {
        while (c != null) {
            try {
                return c.getField(name);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        return null;
    }
}
