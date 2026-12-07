package coordinator;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Coordinator {

    private static final int PORT = 5000;

    private static final Map<String, Socket> workers =
            new ConcurrentHashMap<>();

    public static void main(String[] args) {

        System.out.println("Coordinator is starting...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Coordinator is listening on port " + PORT);
            System.out.println("Waiting for Workers to connect...");

            while (true) {

                Socket workerSocket = serverSocket.accept();

                System.out.println("New Worker connected!");

                Thread workerThread = new Thread(() -> {
                    handleWorker(workerSocket);
                });

                workerThread.start();
            }

        } catch (Exception e) {

            System.out.println("Coordinator error: " + e.getMessage());

        }
    }

    private static void handleWorker(Socket workerSocket) {

        try (
            Socket socket = workerSocket;

            BufferedReader input = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );

            PrintWriter output = new PrintWriter(
                socket.getOutputStream(), true
            )
        ) {

            String workerId = input.readLine();

            if (workerId == null || workerId.isBlank()) {
                return;
            }

            workers.put(workerId, socket);

            System.out.println("Registered Worker: " + workerId);
            System.out.println("Total Workers: " + workers.size());

            output.println("Registration successful!");

            while (true) {

                output.println("PING");

                String response = input.readLine();

                if (response == null) {
                    break;
                }

                System.out.println("Response from " + workerId + ": " + response);

                Thread.sleep(3000);
            }

        } catch (Exception e) {

            System.out.println("Worker connection error: " + e.getMessage());

        } finally {

            workers.entrySet().removeIf(
                entry -> entry.getValue() == workerSocket
            );

            System.out.println("Worker disconnected.");
            System.out.println("Total Workers: " + workers.size());
        }
    }
}