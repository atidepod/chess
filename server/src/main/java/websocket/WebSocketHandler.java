package websocket;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.websocket.WsMessageContext;
import service.UserService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
import dataaccess.DataAccessException;
import model.GameData;

import javax.naming.AuthenticationException;
import javax.xml.crypto.Data;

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
            if (command.getCommandType() == UserGameCommand.CommandType.CONNECT){
                handleConnect(ctx, command);

            } else{
                sendError(ctx, "Error: command not implemented yet");
            }


        } catch (JsonParseException e){
            sendError(ctx, "Error: incalid JSON");
        }
    }

    private void handleConnect(WsMessageContext ctx, UserGameCommand command){
        try {
            service.getUsernameFromAuth(command.getAuthToken());
            GameData gameData = service.getGame(command.getGameID());
            ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game(), null);

            ctx.send(gson.toJson(response));

        } catch (AuthenticationException e){
            sendError(ctx, "Error: invalid authentication token);");
        } catch (DataAccessException e){
            sendError(ctx, "Error: could not access game data");
        }


    }


    private void sendError(WsMessageContext ctx, String message){
        ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.ERROR, null, message);
        ctx.send(gson.toJson(response));
    }
}
