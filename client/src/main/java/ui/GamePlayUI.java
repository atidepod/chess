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
}
