package websocket;
import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import io.javalin.websocket.WsMessageContext;
import server.Server;
import service.UserService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
import dataaccess.DataAccessException;
import model.GameData;
import io.javalin.websocket.WsContext;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import chess.InvalidMoveException;
import javax.naming.AuthenticationException;
import javax.xml.crypto.Data;

public class WebSocketHandler {
    private final UserService service;
    private final Gson gson = new Gson();
    private final ConcurrentHashMap<Integer, Set<WsContext>> gameConnections = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> sessionGames = new ConcurrentHashMap<>();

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
            if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {
                handleConnect(ctx, command);
            } else if (command.getCommandType() == UserGameCommand.CommandType.LEAVE) {
                handleLeave(ctx, command);
            }else if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
                handleMakeMove(ctx, command);
            } else if (command.getCommandType() == UserGameCommand.CommandType.RESIGN) {
            handleResign(ctx, command);
            } else {
                sendError(ctx, "Error: command not implemented yet");
            }


        } catch (JsonParseException e){
            sendError(ctx, "Error: incalid JSON");
        }
    }

    private void handleConnect(WsMessageContext ctx, UserGameCommand command){
        try {
            String username = service.getUsernameFromAuth(command.getAuthToken());
            GameData gameData = service.getGame(command.getGameID());
            String color = service.getPlayerColor(username, gameData);
            if (color.equals("OBSERVER")){
                broadcastNotification(command.getGameID(), username + " joined as an observer.");

            } else{
                broadcastNotification(command.getGameID(), username + " joined as " + color + ".");

            }
            gameConnections.computeIfAbsent(command.getGameID(), id -> ConcurrentHashMap.newKeySet()).add(ctx);
            sessionGames.put(ctx.sessionId(), command.getGameID());
            ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, gameData.game(), null);

            ctx.send(gson.toJson(response));

        } catch (AuthenticationException e){
            sendError(ctx, "Error: invalid authentication token);");
        } catch (DataAccessException e){
            sendError(ctx, "Error: could not access game data");
        } catch (io.javalin.http.BadRequestResponse e){
            sendError(ctx, "Error: " + e.getMessage());

        }


    }

    public void handleLeave(WsMessageContext ctx, UserGameCommand command){
        try{
            Integer connectedGameID = sessionGames.get(ctx.sessionId());
            if(connectedGameID == null || !connectedGameID.equals(command.getGameID())){
                sendError(ctx, "Error: not connected to this game");
                return;
            }
            String username = service.getUsernameFromAuth(command.getAuthToken());
            service.leaveGame(command.getAuthToken(), command.getGameID());
            Set<WsContext> connections = gameConnections.get(command.getGameID());

            if (connections != null){
                connections.remove(ctx);
                if (connections.isEmpty()){
                    gameConnections.remove(command.getGameID(), connections);

                }

            }
            sessionGames.remove(ctx.sessionId());

            broadcastNotification(command.getGameID(), username + " left the game.");

        } catch (AuthenticationException e){
            sendError(ctx, "Error: invalid authentication token");
        } catch (DataAccessException e){
            sendError(ctx, "Error: could not access game data");
        } catch (io.javalin.http.BadRequestResponse e){
            sendError(ctx, "Error: " + e.getMessage());

        }

    }
    private void handleMakeMove(WsMessageContext ctx, UserGameCommand command){
        try {
            Integer connectedGameID = sessionGames.get(ctx.sessionId());
            if(connectedGameID == null || !connectedGameID.equals(command.getGameID())){
                sendError(ctx, "Error: not connected to this game");
                return;
            }
            String username = service.getUsernameFromAuth(command.getAuthToken());
            ChessMove move = command.getMove();
            GameData originalGame = service.getGame(command.getGameID());
            ChessPiece piece = originalGame.game().getBoard().getPiece(move.getStartPosition());
            String pieceName = piece.getPieceType().name().toLowerCase();
            String startPosition = "" + (char) ('a' + move.getStartPosition().getColumn() - 1) + move.getStartPosition().getRow();
            String endPosition = "" + (char) ('a' + move.getEndPosition().getColumn() - 1) + move.getEndPosition().getRow();




            GameData updatedGame = service.makeMove(command.getAuthToken(), command.getGameID(), command.getMove());

            ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, updatedGame.game(), null);
            Set<WsContext> connections = gameConnections.get(command.getGameID());

            if (connections != null) {
                for (WsContext connection : connections) {
                    connection.send(gson.toJson(response));

                    if (!connection.sessionId().equals(ctx.sessionId())) {
                        ServerMessage notification = new ServerMessage(
                                ServerMessage.ServerMessageType.NOTIFICATION,
                                null,
                                username + " moved " + pieceName + " from "
                                        + startPosition + " to " + endPosition + "."
                        );
                        connection.send(gson.toJson(notification));
                    }
                }
            }

            //broadcastNotification(command.getGameID(), username + " moved " + pieceName + " from " + startPosition + " to " + endPosition + ".");
            var game = updatedGame.game();
            var nextTurn = game.getTeamTurn();
            String nextPlayer = (nextTurn == ChessGame.TeamColor.WHITE) ? updatedGame.whiteUsername() : updatedGame.blackUsername();


            if (game.isInCheckmate(nextTurn)) {
                broadcastNotification(command.getGameID(), nextPlayer + " is in checkmate!");

            } else if (game.isInStalemate(nextTurn)){
                broadcastNotification(command.getGameID(), "The game ended in a stalemate");
            }else if (game.isInCheck(nextTurn)){
                broadcastNotification(command.getGameID(), nextPlayer + " is in check!");
            }




        } catch (AuthenticationException e){
            sendError(ctx, "Error: invalid authentication token");
        } catch (DataAccessException e){
            sendError(ctx, "Error: could not access game data");
        } catch (InvalidMoveException e){
            sendError(ctx, "Error: invalid move");
        } catch (io.javalin.http.BadRequestResponse e){
            sendError(ctx, "Error: " + e.getMessage());

        }
    }

    private void handleResign(WsMessageContext ctx, UserGameCommand command){
        try{
            Integer connectedGameID = sessionGames.get(ctx.sessionId());
            if(connectedGameID == null || !connectedGameID.equals(command.getGameID())){
                sendError(ctx, "Error: not connected to this game");
                return;
            }
            String username = service.getUsernameFromAuth(command.getAuthToken());


            service.resignGame(command.getAuthToken(), command.getGameID());
            broadcastNotification(command.getGameID(), username + " resigned. The game is over.");

        } catch (AuthenticationException e) {
            sendError(ctx, "Error: invalid authentication token");
        } catch (DataAccessException e) {
            sendError(ctx, "Error: could not access game data");
        } catch (io.javalin.http.BadRequestResponse e) {
            sendError(ctx, "Error: " + e.getMessage());
        }
    }

    public void onClose(WsContext ctx){
        String sessionId = ctx.sessionId();
        Integer gameID = sessionGames.remove(sessionId);

        if (gameID != null) {
            Set<WsContext> connections = gameConnections.get(gameID);
            if (connections != null){
                connections.remove(ctx);
                if(connections.isEmpty()){
                    gameConnections.remove(gameID, connections);
                }
            }
        }
    }

    private void broadcast(int gameID, ServerMessage message){
        Set<WsContext> connections = gameConnections.get(gameID);

        if (connections == null){
            return;
        }
        String json = gson.toJson(message);
        for (WsContext connection : connections){
            connection.send(json);
        }
    }

    private void broadcastNotification(int gameID, String message){
        ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, null, message);
        broadcast(gameID, response);
    }


    private void sendError(WsMessageContext ctx, String message){
        ServerMessage response = new ServerMessage(ServerMessage.ServerMessageType.ERROR, null, message);
        ctx.send(gson.toJson(response));
    }
}
