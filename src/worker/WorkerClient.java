package worker;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class WorkerClient {

    private static final String SERVER_IP = "127.0.0.1";
    private static final int PORT = 5000;

    public static void main(String[] args) {

        String workerId = args.length > 0 ? args[0] : "WORKER-01";

        System.out.println(workerId + " is starting...");

        try (Socket socket = new Socket(SERVER_IP, PORT)) {

            System.out.println("Connected to Coordinator!");

            BufferedReader input = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );

            PrintWriter output = new PrintWriter(
                socket.getOutputStream(), true
            );

            // Register Worker
            output.println(workerId);

            String response = input.readLine();

            System.out.println("Coordinator: " + response);

            // Keep connection alive
            while (true) {

            String command = input.readLine();

            if (command == null) {
                System.out.println("Coordinator disconnected.");
                break;
            }

            System.out.println("Command received: " + command);

            if (command.equals("PING")) {
                output.println("PONG");
                System.out.println("Sent response: PONG");

            }
        }

        } catch (Exception e) {

            System.out.println("Worker error: " + e.getMessage());

        }
    }
}