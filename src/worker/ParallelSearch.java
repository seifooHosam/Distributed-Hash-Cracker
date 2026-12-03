
package worker;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

public class ParallelSearch {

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

    public static String search(
            String targetHash,
            int length,
            int numberOfThreads) {

        if (numberOfThreads <= 0 || length <= 0) {
            throw new IllegalArgumentException(
                    "Thread count and password length must be positive"
            );
        }

        byte[] targetBytes = hexToBytes(targetHash);

        long total = 1;

        for (int i = 0; i < length; i++) {
            total *= CHARSET.length();
        }

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfThreads);

        CompletionService<String> completionService =
                new ExecutorCompletionService<>(executor);

        AtomicBoolean found = new AtomicBoolean(false);

        try {

            long chunkSize =
                    (total + numberOfThreads - 1) / numberOfThreads;

            for (int i = 0; i < numberOfThreads; i++) {

                long start = i * chunkSize;
                long end = Math.min(start + chunkSize, total);

                final long rangeStart = start;
                final long rangeEnd = end;

                Callable<String> task = () -> {

                    MessageDigest digest =
                            MessageDigest.getInstance("SHA-256");

                    for (long index = rangeStart;
                         index < rangeEnd && !found.get();
                         index++) {

                        String candidate =
                                indexToPassword(index, length);

                        byte[] candidateHash = digest.digest(
                                candidate.getBytes(StandardCharsets.UTF_8)
                        );

                        if (MessageDigest.isEqual(
                                candidateHash, targetBytes)) {

                            found.set(true);
                            return candidate;
                        }
                    }

                    return null;
                };

                completionService.submit(task);
            }

            for (int i = 0; i < numberOfThreads; i++) {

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
