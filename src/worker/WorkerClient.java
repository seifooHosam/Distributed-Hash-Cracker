
package worker;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class WorkerClient {

    private static final String SERVER_IP = "127.0.0.1";
    private static final int PORT = 5000;

    public static void main(String[] args) {

        String workerId = args.length > 0
                ? args[0]
                : "WORKER-01";

        System.out.println(workerId + " is starting...");

        try (Socket socket = new Socket(SERVER_IP, PORT);

             BufferedReader input = new BufferedReader(
                     new InputStreamReader(socket.getInputStream())
             );

             PrintWriter output = new PrintWriter(
                     socket.getOutputStream(), true
             )) {

            System.out.println("Connected to Coordinator!");

            // Register Worker
            output.println(workerId);

            String response = input.readLine();

            System.out.println("Coordinator: " + response);

            if (!"Registration successful!".equals(response)) {
                return;
            }

            // Receive commands
            while (true) {

                String command = input.readLine();

                if (command == null) {
                    System.out.println("Coordinator disconnected.");
                    break;
                }

                System.out.println("Command received: " + command);

                if (command.equals("DONE")) {

                    System.out.println("All chunks completed.");
                    break;

                } else if (command.equals("ABORT")) {

                    System.out.println("Search aborted by Coordinator.");
                    break;

                } else if (command.startsWith("TASK|")) {

                    processTask(command, output);

                } else {

                    System.out.println("Unknown command: " + command);
                }
            }

        } catch (Exception e) {

            System.out.println("Worker error: " + e.getMessage());
        }
    }

    private static void processTask(
            String command,
            PrintWriter output) {

        try {

            String[] parts = command.split("\\|");

            if (parts.length != 6) {
                throw new IllegalArgumentException("Invalid TASK message");
            }

            String targetHash = parts[1];

            int length = Integer.parseInt(parts[2]);

            long start = Long.parseLong(parts[3]);

            long end = Long.parseLong(parts[4]);

            int threads = Integer.parseInt(parts[5]);

            System.out.println("Starting search...");
            System.out.println("Range: [" + start + ", " + end + ")");
            System.out.println("Threads: " + threads);

            long startTime = System.nanoTime();

            String result = RangeSearch.searchRange(
                    targetHash,
                    length,
                    start,
                    end,
                    threads
            );

            double seconds =
                    (System.nanoTime() - startTime) / 1_000_000_000.0;

            if (result != null) {

                System.out.println("Password found: " + result);

                output.println("FOUND|" + result);

            } else {

                System.out.println("Password not found in this chunk.");

                output.println("NOT_FOUND");
            }

            System.out.printf("Search time: %.3f seconds%n", seconds);

        } catch (Exception e) {

            System.out.println("Task error: " + e.getMessage());

            output.println("ERROR|" + e.getMessage());
        }
    }
}
