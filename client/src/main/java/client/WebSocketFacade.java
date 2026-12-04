package client;
import chess.ChessMove;
import com.google.gson.Gson;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
import java.util.function.Consumer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class WebSocketFacade implements WebSocket.Listener{
    private final Gson gson = new Gson();
    private WebSocket webSocket;
    private final String serverUrl;
    private StringBuilder messageBuffer = new StringBuilder();
    private Consumer<ServerMessage> messageHandler;

    public WebSocketFacade(String serverUrl){
        this.serverUrl = serverUrl;
    }
    public void setMessageHandler(Consumer<ServerMessage> messageHandler){
        this.messageHandler=messageHandler;
    }

    public void connect(){
        String wsUrl = serverUrl.replace("http://", "ws://") + "/ws";

        try {
            this.webSocket = HttpClient.newHttpClient()
                    .newWebSocketBuilder()
                    .buildAsync(URI.create(wsUrl), this)
                    .join();

        } catch (Exception e) {
            throw new RuntimeException("Could not connect to WebSocket server.", e);
        }
    }

    public void connectToGame(String authToken, int gameID){
        if (webSocket == null) {
            throw new IllegalStateException("WebSocket is not connected.");
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID, null);
        String message = gson.toJson(command);
        webSocket.sendText(message, true);

    }

    public void makeMove(String authToken, int gameID, ChessMove move){
        if (webSocket == null) {
            throw new IllegalStateException("WebSocket is not connected.");
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.MAKE_MOVE, authToken, gameID, move);

        String message = gson.toJson(command);
        webSocket.sendText(message, true);

    }
    public void leaveGame(String authToken, int gameID){
        if (webSocket == null) {
            throw new IllegalStateException("WebSocket is not connected.");
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID, null);
        String message = gson.toJson(command);
        webSocket.sendText(message, true);

    }
    public void resignGame(String authToken, int gameID){
        if (webSocket == null) {
            throw new IllegalStateException("WebSocket is not connected.");
        }
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID, null);
        String message = gson.toJson(command);
        webSocket.sendText(message, true);

    }

    @Override
    public void onOpen(WebSocket webSocket){
        this.webSocket = webSocket;
        webSocket.request(1);
        System.out.println("WebSocket connected to server.");

    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last){
        messageBuffer.append(data);
        if (last) {
            String message = messageBuffer.toString();
            messageBuffer.setLength(0);

            ServerMessage serverMessage = gson.fromJson(message, ServerMessage.class);

            if (messageHandler != null) {
                messageHandler.accept(serverMessage);
            }
        }
        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason){
        System.out.println("WebSocket closed: " + reason);
        return null;

    }

    @Override
    public void onError(WebSocket websocket, Throwable error){
        System.out.println("WebSocket error: " + error.getMessage());

    }

    public void close(){
        if (webSocket != null){
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Leaving fame");
            webSocket = null;
        }
    }


}
