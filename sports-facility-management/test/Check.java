// File: Check.java
// Tiny assertion helper for the tests (no libraries needed)
public class Check {
    static int passed = 0;
    static int failed = 0;

    static void that(boolean condition, String name) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    static void equal(Object expected, Object actual, String name) {
        boolean same = (expected == null) ? actual == null : expected.equals(actual);
        that(same, name + " (expected <" + expected + "> but was <" + actual + ">)");
    }

    // The action must throw this kind of exception
    static void throwsType(Class<? extends Throwable> type, Action action, String name) {
        try {
            action.run();
            that(false, name + " (nothing thrown)");
        } catch (Throwable t) {
            that(type.isInstance(t), name + " (threw " + t + ")");
        }
    }

    interface Action {
        void run() throws Exception;
    }

    // Prints the totals and exits with an error code if anything failed
    static void finish(String suite) {
        System.out.println(suite + ": " + passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
