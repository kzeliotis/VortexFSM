package dc.gtest.vortex.support;

import static dc.gtest.vortex.support.MyGlobals.SELECTED_ASSIGNMENT;
import static dc.gtest.vortex.support.MyPrefs.PREF_ASSIGNMENT_ID;

/**
 * Order #71546 / #71547: the keys of the zone pref files are {@code <projectId>_<zoneId>_<assignmentId>}.
 * A key written while SELECTED_ASSIGNMENT was empty (process death) ends in "_" and used to crash the checkout.
 */
public final class ZoneKeys {

    private ZoneKeys() { }

    /**
     * The assignment id of a zone key, or "" when the key is not exactly three parts or its last part is empty
     * ({@code "p_z_a"} → "a"; {@code "p_z_"}, {@code "p_z"}, {@code ""}, null → ""). Never throws.
     */
    public static String assignmentIdOf(String key) {
        if (key == null) return "";
        String[] parts = key.split("_", -1);
        if (parts.length != 3) return "";
        return parts[2].trim();
    }

    /**
     * The current assignment: SELECTED_ASSIGNMENT (in memory) or, when it was lost with the process, the durable
     * PREF_ASSIGNMENT_ID — the same fallback AssignmentActionsActivity.onCreate uses. "" if neither has one.
     */
    public static String currentAssignmentId() {
        String id = null;
        try {
            if (SELECTED_ASSIGNMENT != null) id = SELECTED_ASSIGNMENT.getAssignmentId();
        } catch (Exception ignored) { }
        if (id == null || id.trim().isEmpty()) {
            id = MyPrefs.getString(PREF_ASSIGNMENT_ID, "");
        }
        return id == null ? "" : id.trim();
    }
}
