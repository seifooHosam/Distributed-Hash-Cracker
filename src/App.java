
import worker.ParallelSearch;

public class App {

    public static void main(String[] args) {

        int length = 5;
        int threads = 2;

        testCase(
            "Lower Bound",
            "ed968e840d10d2d313a870bc131a4e2c311d7ad09bdf32b3418147221f51a6e2",
            "aaaaa",
            length,
            threads
        );

        testCase(
            "Medium Run",
            "4bb69746315810346f5e4262a0c4e3bc5ee6e609625c9afee2b32b9e06fbd75f",
            "z9x2a",
            length,
            threads
        );

        testCase(
            "Upper Bound",
            "fd5f56b40a79a385708428e7b32ab996a681080a166a2206e750eb4819186145",
            "99999",
            length,
            threads
        );

        testCase(
            "Exhaustion",
            "0000000000000000000000000000000000000000000000000000000000000000",
            null,
            length,
            threads
        );
    }

    private static void testCase(
            String testName,
            String targetHash,
            String expected,
            int length,
            int threads) {

        System.out.println("\n==============================");
        System.out.println("Test: " + testName);

        long start = System.nanoTime();

        String result = ParallelSearch.search(
            targetHash,
            length,
            threads
        );

        long end = System.nanoTime();

        double seconds =
            (end - start) / 1_000_000_000.0;

        System.out.println("Expected: " +
            (expected == null ? "NOT FOUND" : expected));

        System.out.println("Actual: " +
            (result == null ? "NOT FOUND" : result));

        System.out.printf("Time: %.3f seconds%n", seconds);

        if (expected == null ? result == null : expected.equals(result)) {
            System.out.println("Result: PASS");
        } else {
            System.out.println("Result: FAIL");
        }
    }
}
