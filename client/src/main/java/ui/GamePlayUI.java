package ui;
import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import client.WebSocketFacade;
import java.util.Scanner;

public class GamePlayUI {
    private final WebSocketFacade webSocket;
    private final Scanner scanner;
    private final String authToken;
    private final int gameID;
    private final String color;
    private ChessGame currentGame;

    public GamePlayUI(WebSocketFacade webSocket, Scanner scanner, String authToken, int gameID, String color, ChessGame currentGame){
        this.webSocket = webSocket;
        this.scanner = scanner;
        this.authToken = authToken;
        this.gameID = gameID;
        this.color = color;
        this.currentGame = currentGame;

    }

    public void updateGame(ChessGame game){
        this.currentGame = game;
    }

    private void makeMove(){
        if (color.equals("OBSERVER")) {
            System.out.println("Observers cannot make moves.");
            return;
        }
        try {
            System.out.print("Starting position (Example: e2): ");
            String start = scanner.nextLine().trim();
            System.out.println("Ending position (example: e4): ");
            String end = scanner.nextLine().trim();

            ChessPosition startPosition = parsePosition(start);

            ChessPosition endPosition = parsePosition(end);

            ChessMove move = new ChessMove(startPosition, endPosition, null);

            webSocket.makeMove(authToken, gameID, move);


        } catch (Exception e){
            System.out.println("Invalid move coordinates/");
        }

    }

    private ChessPosition parsePosition(String position){
        if (!position.matches("[a-h][1-8]")){
            throw new IllegalArgumentException("Invalid position");
        }
        int column = position.charAt(0) - 'a' + 1;
        int row = position.charAt(1) - '0';
        return new ChessPosition(row, column);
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
                    ChessPainter.printBoard(currentGame, color.equals("WHITE") || color.equals("OBSERVER"));

                    break;
                case "make move:":
                    makeMove();
                    break;

                case "leave":
                    webSocket.leaveGame(authToken, gameID);
                    webSocket.close();
                    return;
                case "highlight legal moves":
                    highlightLegalMoves();
                    break;

                case "resign":
                    if (color.equals("OBSERVER")) {
                        System.out.println("Observers cannot resign.");
                        break;
                    }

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

    private void highlightLegalMoves(){
        if (color.equals("OBSERVER")) {
            System.out.println("Observers can view the board but cannot make moves.");
        }
        System.out.println("Enter piece position (example: e2): ");


        try {
            String position = scanner.nextLine().trim();
            ChessPosition chessPosition = parsePosition(position);
            var moves = currentGame.validMoves(chessPosition);
            if (moves == null || moves.isEmpty()){
                System.out.println("No legal moves for that piece.");
                return;
            }
            System.out.println("Legal moves:");
            java.util.Set<ChessPosition> highlightedSquares = new java.util.HashSet<>();

            for (var move : moves){
                highlightedSquares.add(move.getEndPosition());
            }
            ChessPainter.printBoard(currentGame, color.equals("WHITE") || color.equals("OBSERVER"), highlightedSquares);


        } catch (Exception e){
            System.out.println("Invalid position.");
        }

    }

    public static void help(){
        System.out.println("""
                Gameplay commands:
                help
                redraw
                leave
                make move
                resign
                highlight legal moves
                """);
    }
}
