package ui;
import client.WebSocketFacade;
import java.util.Scanner;

public class GamePlayUI {
    private final WebSocketFacade webSocket;
    private final Scanner scanner;
    private final String authToken;
    private final int gameID;
    private final String color;

    public GamePlayUI(WebSocketFacade webSocket, Scanner scanner, String authToken, int gameID, String color){
        this.webSocket = webSocket;
        this.scanner = scanner;
        this.authToken = authToken;
        this.gameID = gameID;
        this.color = color;

    }

    public void run() {
        while (true) {
            System.out.print("[GAME] >>> ");
            String command = scanner.nextLine().trim().toLowerCase();

            switch (command) {
                case "help":
                    help();
                    break;

                case "redraw":
                    System.out.println("The board will be displayed when the server sends an update.");
                    break;

                case "leave":
                    webSocket.leaveGame(authToken, gameID);
                    return;

                case "resign":
                    System.out.print("Are you sure you want to resign? (yes/no): ");
                    String answer = scanner.nextLine().trim().toLowerCase();

                    if (answer.equals("yes")) {
                        webSocket.resignGame(authToken, gameID);
                    }
                    break;

                default:
                    System.out.println("Unknown command.");
            }
        }
    }
}
