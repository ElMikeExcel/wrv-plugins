package excelemfixes.guildgate;

/**
 * ExcelGuildGate 0.4.1 (BB-16 back-button fix): the pure navigation
 * contract for the Bedrock quest view (showSeals, /seals).
 *
 * In 0.4.0 the form carried a single "Close" button whose handler
 * did nothing, so a Bedrock player had no way back to the Server
 * Menu from the quest view. The form now carries a single
 * "Back to Server Menu" button; tapping it runs the fleet-standard
 * Server Menu opener (the "menu" command, ExcelMenu's /menu — the
 * same opener ExcelShops and the other back-button fixes use).
 *
 * Form-close (the Bedrock X) is unchanged: GateForms only fires
 * the handler for a valid button tap, so closing the form still
 * just closes it, exactly as in 0.4.0. No seal, guild, or state
 * behaviour lives here — this class is navigation labels and ids
 * only, kept pure so the contract is testable without Bukkit.
 */
final class SealsNav {

    private SealsNav() {}

    /** The quest view's single button, labelled as a Back control. */
    static final String BACK_LABEL = "Back to Server Menu";

    /** Button array sent with the quest-view form (Back is id 0). */
    static final String[] BUTTONS = {BACK_LABEL};

    /** Clicked-button id of the Back button. */
    static final int BACK_BUTTON_ID = 0;

    /** The fleet-standard Server Menu opener command. */
    static final String SERVER_MENU_COMMAND = "menu";

    /** True when a form result id is the Back button tap. Any other
     *  id (including -1 / no valid tap) is not a Back tap. */
    static boolean isBack(int clickedId) {
        return clickedId == BACK_BUTTON_ID;
    }
}
