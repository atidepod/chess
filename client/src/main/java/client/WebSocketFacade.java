package client;
import com.google.gson.Gson;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class WebSocketFacade implements WebSocket.Listener{
    private final Gson gson = new Gson();
    private WebSocket webSocket;
    private final String serverUrl;
    private StringBuilder messageBuffer = new StringBuilder();

    public WebSocketFacade(String serverUrl){
        this.serverUrl = serverUrl;
    }

    public void connect(){
        String wsUrl = serverUrl.replace("http://", "ws://") + "/ws";

        HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(URI.create(wsUrl), this).thenAccept(webSocket -> this.webSocket = webSocket);

    }

    public void connectToGame(String authToken, int gameID){
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID, null);
        String message = gson.toJson(command);
        webSocket.sendText(message, true);

    }



}
