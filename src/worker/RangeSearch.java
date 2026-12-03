
package worker;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class RangeSearch {

    private static final String CHARSET =
            "abcdefghijklmnopqrstuvwxyz0123456789";

    public static String indexToPassword(long index, int length) {

        int base = CHARSET.length();
        char[] password = new char[length];

        for (int i = length - 1; i >= 0; i--) {
            int remainder = (int) (index % base);
            password[i] = CHARSET.charAt(remainder);
            index /= base;
        }

        return new String(password);
    }

    public static String searchRange(
            String targetHash,
            int length,
            long startInclusive,
            long endExclusive,
            int numberOfThreads) {

        if (length <= 0 || numberOfThreads <= 0) {
            throw new IllegalArgumentException(
                    "Length and thread count must be positive"
            );
        }

        if (startInclusive < 0 || endExclusive < startInclusive) {
            throw new IllegalArgumentException("Invalid search range");
        }

        byte[] targetBytes = hexToBytes(targetHash);

        long rangeSize = endExclusive - startInclusive;

        if (rangeSize == 0) {
            return null;
        }

        int taskCount = (int) Math.min(numberOfThreads, rangeSize);

        ExecutorService executor =
                Executors.newFixedThreadPool(taskCount);

        CompletionService<String> completionService =
                new ExecutorCompletionService<>(executor);

        AtomicBoolean found = new AtomicBoolean(false);

        try {

            long chunkSize =
                    (rangeSize + taskCount - 1) / taskCount;

            for (int i = 0; i < taskCount; i++) {

                long start =
                        startInclusive + (long) i * chunkSize;

                long end = Math.min(start + chunkSize, endExclusive);

                if (start >= end) {
                    break;
                }

                final long rangeStart = start;
                final long rangeEnd = end;

                Callable<String> task = () -> {

                    MessageDigest digest =
                            MessageDigest.getInstance("SHA-256");

                    for (long index = rangeStart;
                         index < rangeEnd && !found.get()
                                 && !Thread.currentThread().isInterrupted();
                         index++) {

                        String candidate =
                                indexToPassword(index, length);

                        byte[] hash = digest.digest(
                                candidate.getBytes(StandardCharsets.UTF_8)
                        );

                        if (MessageDigest.isEqual(hash, targetBytes)) {
                            found.set(true);
                            return candidate;
                        }
                    }

                    return null;
                };

                completionService.submit(task);
            }

            for (int i = 0; i < taskCount; i++) {

                Future<String> future = completionService.take();

                String result = future.get();

                if (result != null) {
                    return result;
                }
            }

            return null;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
            throw new RuntimeException(e);

        } catch (ExecutionException e) {

            throw new RuntimeException(e);

        } finally {

            found.set(true);
            executor.shutdownNow();
        }
    }

    private static byte[] hexToBytes(String hex) {

        if (hex == null || hex.length() != 64) {
            throw new IllegalArgumentException(
                    "Target hash must contain 64 hexadecimal characters"
            );
        }

        byte[] bytes = new byte[32];

        for (int i = 0; i < bytes.length; i++) {

            int high = Character.digit(hex.charAt(i * 2), 16);
            int low = Character.digit(hex.charAt(i * 2 + 1), 16);

            if (high == -1 || low == -1) {
                throw new IllegalArgumentException(
                        "Invalid hexadecimal hash"
                );
            }

            bytes[i] = (byte) ((high << 4) + low);
        }

        return bytes;
    }
}
