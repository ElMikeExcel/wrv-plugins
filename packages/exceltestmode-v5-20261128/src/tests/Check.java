/** Tiny check harness (house pattern: plain-JVM suites, no framework). */
public final class Check {
    public static int passed = 0;
    public static int failed = 0;

    public static void ok(boolean cond, String name) {
        if (cond) { passed++; System.out.println("  PASS " + name); }
        else { failed++; System.out.println("  FAIL " + name); }
    }

    public static void close(double expected, double actual, String name) {
        boolean same = Math.abs(expected - actual) < 1e-9;
        if (!same) System.out.println("    expected=" + expected + " actual=" + actual);
        ok(same, name);
    }

    /** Tolerance close for distribution means over many trials (added for the party-drops suites, Wave 3). */
    public static void near(double expected, double actual, double tol, String name) {
        boolean same = Math.abs(expected - actual) <= tol;
        if (!same) System.out.println("    expected=" + expected + " actual=" + actual + " tol=" + tol);
        ok(same, name);
    }

    public static void band(double low, double high, double actual, String name) {
        boolean in = actual >= low && actual <= high;
        if (!in) System.out.println("    expected band [" + low + ", " + high + "] actual=" + actual);
        ok(in, name);
    }

    /** v5 suite helpers: name-first variants used by FloorGuardTest. */
    public static void isTrue(String name, boolean cond) {
        ok(cond, name);
    }

    public static void eq(String name, double expected, double actual) {
        close(expected, actual, name);
    }

    public static void eq(Object expected, Object actual, String name) {
        boolean same = expected == null ? actual == null : expected.equals(actual);
        if (!same) System.out.println("    expected=" + expected + " actual=" + actual);
        ok(same, name);
    }
}
