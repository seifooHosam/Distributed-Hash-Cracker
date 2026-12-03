
import worker.RangeSearch;

public class RangeSearchTest {

    public static void main(String[] args) {

        String targetHash =
            "4bb69746315810346f5e4262a0c4e3bc5ee6e609625c9afee2b32b9e06fbd75f";

        System.out.println("Test 1: Password inside range");

        String result1 = RangeSearch.searchRange(
            targetHash, 5, 0, 50000000, 2
        );

        System.out.println("Expected: z9x2a");
        System.out.println("Actual: " + result1);
        System.out.println(
            "Result: " +
            ("z9x2a".equals(result1) ? "PASS" : "FAIL")
        );

        System.out.println("\nTest 2: Password outside range");

        String result2 = RangeSearch.searchRange(
            targetHash, 5, 0, 100000, 2
        );

        System.out.println("Expected: NOT FOUND");
        System.out.println(
            "Actual: " +
            (result2 == null ? "NOT FOUND" : result2)
        );
        System.out.println(
            "Result: " +
            (result2 == null ? "PASS" : "FAIL")
        );
    }
}
