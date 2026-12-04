package excelemfixes.guildgate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * BB-16 back-button tests for the 0.4.1 quest-view fix.
 *
 * Pure-contract checks pin the SealsNav navigation contract
 * (label, button id, opener command, tap classification), and
 * source-contract checks pin the wiring in ExcelGuildGate:
 * showSeals must send SealsNav.BUTTONS with a handler that opens
 * the Server Menu on a Back tap, the 0.4.0 no-op "Close" handler
 * must be gone, and the Java chat fallback plus the /seals route
 * must be unchanged. Same main-method harness as the other
 * suites; run via run-tests.sh from the tree root.
 */
public final class BackNavTest {

    private static int checks = 0;
    private static int failures = 0;

    private static void check(String name, boolean condition) {
        checks++;
        if (!condition) {
            failures++;
            System.out.println("FAIL: " + name);
        }
    }

    private static void checkEq(String name, Object expected, Object actual) {
        checks++;
        if (!expected.equals(actual)) {
            failures++;
            System.out.println("FAIL: " + name + " expected=" + expected + " actual=" + actual);
        }
    }

    public static void main(String[] args) throws Exception {
        pureContract();
        sourceContract();
        System.out.println("BackNavTest: " + checks + " checks, " + failures + " failures");
        if (failures > 0) {
            System.exit(1);
        }
        System.out.println("BackNavTest: ALL PASS");
    }

    private static void pureContract() {
        checkEq("buttons length is 1", 1, SealsNav.BUTTONS.length);
        checkEq("button label", "Back to Server Menu", SealsNav.BUTTONS[0]);
        checkEq("back label constant", "Back to Server Menu", SealsNav.BACK_LABEL);
        check("label is not the old Close", !"Close".equals(SealsNav.BACK_LABEL));
        check("label says Back", SealsNav.BACK_LABEL.contains("Back"));
        check("label names the Server Menu", SealsNav.BACK_LABEL.contains("Server Menu"));
        checkEq("back button id", 0, SealsNav.BACK_BUTTON_ID);
        checkEq("server menu command", "menu", SealsNav.SERVER_MENU_COMMAND);
        check("tap 0 is Back", SealsNav.isBack(0));
        check("form-close id -1 is not Back", !SealsNav.isBack(-1));
        check("id 1 is not Back", !SealsNav.isBack(1));
    }

    private static String readMainSource() throws Exception {
        List<Path> candidates = List.of(
                Path.of("src/src/excelemfixes/guildgate/GuildGateModule.java"),
                Path.of("tree/src/com/winkreyes/excelguildgate/ExcelGuildGate.java"),
                Path.of("build-0.4.1/tree/src/com/winkreyes/excelguildgate/ExcelGuildGate.java"));
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                return Files.readString(p);
            }
        }
        return "";
    }

    private static void sourceContract() throws Exception {
        String src = readMainSource();
        check("main source readable for contract checks", !src.isEmpty());
        if (src.isEmpty()) {
            return;
        }
        check("showSeals sends the SealsNav buttons", src.contains("SealsNav.BUTTONS"));
        check("handler routes a Back tap to openServerMenu",
                src.contains("if (SealsNav.isBack(id)) openServerMenu(player);"));
        check("openServerMenu performs the SealsNav command",
                src.contains("player.performCommand(SealsNav.SERVER_MENU_COMMAND)"));
        check("failed open tells the player",
                src.contains("The main menu could not open."));
        check("0.4.0 no-op Close handler is gone", !src.contains("nothing to do"));
        check("no bare Close button remains in showSeals",
                !src.contains("new String[]{\"Close\"}"));
        check("Java chat fallback still follows the form attempt",
                src.contains("sendQuestPanel(player);"));
        check("/seals still routes to showSeals", src.contains("showSeals((Player) sender);"));
    }
}
