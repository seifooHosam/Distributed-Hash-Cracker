
package worker;

import common.HashUtils;

public class SearchEngine {

    private static final String CHARSET =
            "abcdefghijklmnopqrstuvwxyz0123456789";

    public static String indexToPassword(
            long index, int length) {

        int base = CHARSET.length();
        char[] password = new char[length];

        for (int i = length - 1; i >= 0; i--) {

            int remainder = (int) (index % base);

            password[i] = CHARSET.charAt(remainder);

            index = index / base;
        }

        return new String(password);
    }

    public static String search(
            String targetHash, int length) {

        long total = (long) Math.pow(CHARSET.length(), length);

        for (long i = 0; i < total; i++) {

            String candidate = indexToPassword(i, length);

            String candidateHash = HashUtils.sha256(candidate);

            if (candidateHash.equalsIgnoreCase(targetHash)) {
                return candidate;
            }
        }

        return null;
    }
}
