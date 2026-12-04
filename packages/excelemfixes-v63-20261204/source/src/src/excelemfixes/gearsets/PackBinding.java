package excelemfixes.gearsets;

/**
 * One gear set's binding to its ExcelExpansions pack (auto-register
 * rework, Dec 1, 2026 - Mike's direction, 1:07 PM CT: gear-set
 * registration is AUTOMATIC, never a manual step in a release pass).
 *
 * A set ships in config ENABLED but stays INACTIVE while its pack is
 * unreleased; the module watches pack state and registers the set
 * the moment the pack is live. The binding names the three facts
 * the watcher needs:
 *  - packSlug: the pack's ExcelExpansions manifest slug
 *    (e.g. "yggdrasil");
 *  - rowId: the pack's ExcelExpansions manifest row id ("M-12") -
 *    the key of plugins/ExcelExpansions/release-state.txt, the
 *    live release-state overlay;
 *  - descriptorFile: the pack's EliteMobs content-package META
 *    descriptor filename under plugins/EliteMobs/content_packages
 *    (e.g. "yggdrasil_realm.yml") - its isEnabled flag is the
 *    in-game ground truth of the pack being live;
 *  - initialState: the row's state in ExcelExpansions' bundled
 *    releases.yml, used when the overlay carries no entry for the
 *    row (ReleaseState.stateOf semantics, ExcelExpansions 0.1.1).
 *    Every bound row ships "unreleased" there today.
 */
public record PackBinding(
        String setId,
        String packSlug,
        String rowId,
        String descriptorFile,
        String initialState) {

    public PackBinding {
        initialState = initialState == null || initialState.isBlank()
                ? "unreleased" : initialState.trim();
    }

    public boolean wellFormed() {
        return setId != null && !setId.isBlank()
                && packSlug != null && !packSlug.isBlank()
                && rowId != null && !rowId.isBlank()
                && descriptorFile != null && !descriptorFile.isBlank();
    }
}
