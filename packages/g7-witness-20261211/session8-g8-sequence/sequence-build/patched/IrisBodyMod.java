package com.excelmc.irisbody;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * IrisBody — Fabric client mod that lets an external controller (the MCP
 * sidecar) perceive and drive this Minecraft client. Control channel is a
 * newline-delimited JSON protocol over a TCP socket bound to 127.0.0.1
 * only. See BodyCore for the protocol and the safety machinery
 * (controller lock with generation, 1 s dead-man's switch, reflex layer).
 */
public class IrisBodyMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("irisbody");

    @Override
    public void onInitializeClient() {
        int port = Integer.getInteger("irisbody.port", 47211);
        BodyCore core = new BodyCore();
        ClientTickEvents.START_CLIENT_TICK.register(mc -> core.onClientTickStart(mc));
        core.startTicker();
        new ControlServer(port, core).start();
        LOGGER.info("[IrisBody] control channel listening on 127.0.0.1:{}", port);
    }
}
