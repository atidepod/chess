package websocket;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.websocket.WsMessageContext;
import service.UserService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
public class WebSocketHandler {
    private final UserService service;
    private final Gson gson = new Gson();

    public WebSocketHandler(UserService service){
        this.service = service;
    }
    public void onMessage(WsMessageContext ctx){
        try{
            UserGameCommand command = gson.fromJson(ctx.message(), UserGameCommand.class);
            if (command == null || command.getCommandType() == null || command.getGameID() == null){
                sendError(ctx, "Error: invalid command");
                return;
            }
            System.out.println("Received command: " + command.getCommandType());

        } catch (JsonParseException e){
            sendError(ctx, "Error: incalid JSON");
        }
    }
    private void sendError(WsMessageContext ctx, String message){
        ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.ERROR, message);
        ctx.send(gson.toJson(response));
    }
}
