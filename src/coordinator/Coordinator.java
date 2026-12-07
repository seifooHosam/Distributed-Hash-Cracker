
package coordinator;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class Coordinator {

    private static final int PORT = 5000;

    private static final String TARGET_HASH =
            "ed968e840d10d2d313a870bc131a4e2c311d7ad09bdf32b3418147221f51a6e2";

    private static final int PASSWORD_LENGTH = 5;
    private static final int THREADS_PER_WORKER = 2;
    private static final long CHUNK_SIZE = 1_000_000;

    private static final long TOTAL_KEYSPACE =
            (long) Math.pow(36, PASSWORD_LENGTH);

    private static final Map<String, PrintWriter> workers =
            new ConcurrentHashMap<>();

    private static long nextChunkStart = 0;

    private static final AtomicBoolean solutionFound =
            new AtomicBoolean(false);

    public static void main(String[] args) {

        System.out.println("Coordinator is starting...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Coordinator is listening on port " + PORT);
            System.out.println("Total keyspace: " + TOTAL_KEYSPACE);
            System.out.println("Waiting for Workers to connect...");

            while (true) {

                Socket workerSocket = serverSocket.accept();

                System.out.println("New Worker connected!");

                Thread workerThread = new Thread(
                        () -> handleWorker(workerSocket)
                );

                workerThread.start();
            }

        } catch (Exception e) {

            System.out.println("Coordinator error: " + e.getMessage());
        }
    }

    private static void handleWorker(Socket workerSocket) {

        String workerId = null;

        try (
            Socket socket = workerSocket;

            BufferedReader input = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
            );

            PrintWriter output = new PrintWriter(
                    socket.getOutputStream(), true
            )
        ) {

            workerId = input.readLine();

            if (workerId == null || workerId.isBlank()) {
                return;
            }

            workers.put(workerId, output);

            System.out.println("Registered Worker: " + workerId);
            System.out.println("Total Workers: " + workers.size());

            output.println("Registration successful!");

            while (!solutionFound.get()) {

                long[] chunk = getNextChunk();

                if (chunk == null) {
                    output.println("DONE");
                    System.out.println(workerId + ": No more chunks.");
                    break;
                }

                long start = chunk[0];
                long end = chunk[1];

                String task = "TASK|" + TARGET_HASH
                        + "|" + PASSWORD_LENGTH
                        + "|" + start
                        + "|" + end
                        + "|" + THREADS_PER_WORKER;

                System.out.println(
                        "Assigning chunk to " + workerId
                        + ": [" + start + ", " + end + ")"
                );

                output.println(task);

                String response = input.readLine();

                if (response == null) {
                    break;
                }

                if (response.startsWith("FOUND|")) {

                    String password =
                            response.substring("FOUND|".length());

                    if (solutionFound.compareAndSet(false, true)) {

                        System.out.println(
                                "Password found: " + password
                        );

                        broadcastAbort();
                    }

                    break;

                } else if (response.equals("NOT_FOUND")) {

                    System.out.println(
                            workerId + " completed chunk: NOT FOUND"
                    );

                } else if (response.equals("ABORTED")) {

                    System.out.println(workerId + " aborted.");
                    break;

                } else {

                    System.out.println(
                            "Unexpected response from "
                            + workerId + ": " + response
                    );

                    break;
                }
            }

        } catch (Exception e) {

            System.out.println(
                    "Worker connection error: " + e.getMessage()
            );

        } finally {

            if (workerId != null) {
                workers.remove(workerId, null);
            }

            workers.entrySet().removeIf(
                    entry -> entry.getValue() == null
            );

            System.out.println("Worker disconnected.");
            System.out.println("Total Workers: " + workers.size());

            try {
                workerSocket.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static synchronized long[] getNextChunk() {

        if (solutionFound.get()
                || nextChunkStart >= TOTAL_KEYSPACE) {
            return null;
        }

        long start = nextChunkStart;

        long end = Math.min(
                start + CHUNK_SIZE,
                TOTAL_KEYSPACE
        );

        nextChunkStart = end;

        return new long[]{start, end};
    }

    private static void broadcastAbort() {

        System.out.println("Broadcasting ABORT to all Workers...");

        for (PrintWriter output : workers.values()) {
            output.println("ABORT");
        }
    }
}
