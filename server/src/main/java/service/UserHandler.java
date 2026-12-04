package service;

import com.google.gson.Gson;
import dataaccess.DataAccessException;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;

import javax.naming.AuthenticationException;
import java.util.Map;

public class UserHandler {

    private final Gson gson = new Gson();
    public final UserService service;

    public UserHandler(UserService service) {
        this.service = service;
    }

    private void sendError(Context ctx, int status, String message) {
        ctx.status(status).result(gson.toJson(Map.of("message", message)));
    }

    private void badRequest(Context ctx) {
        sendError(ctx, 400, "Error: bad request");
    }

    private void unauthorized(Context ctx) {
        sendError(ctx, 401, "Error: unauthorized");
    }

    private void forbidden(Context ctx, String message) {
        sendError(ctx, 403, message);
    }

    private void serverError(Context ctx) {
        sendError(ctx, 500, "Error: something broke");
    }
    public void register(Context ctx) throws Exception {
        try {
            RegisterRequest request = gson.fromJson(ctx.body(), RegisterRequest.class);
            RegisterResult result = service.register(request);
            ctx.status(200).result(gson.toJson(result));
        }
        catch (com.google.gson.JsonParseException e) {
            badRequest(ctx);
        }
        catch (AuthenticationException e) {
            if ("Bad request".equals(e.getMessage())) {
                badRequest(ctx);
            }
            else if ("Username already exists".equals(e.getMessage())) {
                forbidden(ctx, "Error: already taken");
            }
            else {
                serverError(ctx);
            }
        }
        catch (DataAccessException e) {
            serverError(ctx);
        }
    }
    public void login(Context ctx) throws Exception {
        try {
            LoginRequest request = gson.fromJson(ctx.body(), LoginRequest.class);
            LoginResult result = service.login(request);
            ctx.status(200).result(gson.toJson(result));
        }
        catch (com.google.gson.JsonParseException e) {
            badRequest(ctx);
        }
        catch (AuthenticationException e) {
            if ("empty field".equals(e.getMessage())) {
                badRequest(ctx);
            }
            else if ("Unauthorized".equals(e.getMessage())) {
                unauthorized(ctx);
            }
            else {
                serverError(ctx);
            }
        }
        catch (DataAccessException e) {
            serverError(ctx);
        }
    }
    public void logout(Context ctx) throws Exception {
        try {
            String token = ctx.header("Authorization");
            LogoutRequest request = new LogoutRequest(token);

            service.logout(request);
            ctx.status(200).result("{}");
        }
        catch (AuthenticationException e) {
            if ("Unauthorized".equals(e.getMessage())) {
                unauthorized(ctx);
            }
            else {
                serverError(ctx);
            }
        }
        catch (DataAccessException e) {
            serverError(ctx);
        }
        catch (BadRequestResponse e) {
            badRequest(ctx);
        }
    }

    public void listGame(Context ctx) {
        try {
            String token = ctx.header("Authorization");
            ListGameRequest request = new ListGameRequest(token);

            ListGameResult result = service.listGame(request);
            ctx.status(200).result(gson.toJson(result));
        }
        catch (AuthenticationException e) {
            if ("Unauthorized".equals(e.getMessage())) {
                unauthorized(ctx);
            }
            else {
                serverError(ctx);
            }
        }
        catch (DataAccessException e) {
            serverError(ctx);
        }
        catch (BadRequestResponse e) {
            if ("bad request".equals(e.getMessage())) {
                badRequest(ctx);
            }
            else {
                serverError(ctx);
            }
        }
    }

    public void createGame(Context ctx) {
        try {
            String token = ctx.header("Authorization");

            CreateGameRequest body = gson.fromJson(ctx.body(), CreateGameRequest.class);

            if (body == null) {
                throw new BadRequestResponse("bad request");
            }

            CreateGameRequest request = new CreateGameRequest(token, body.gameName());
            CreateGameResult result = service.createGame(request);

            ctx.status(200).result(gson.toJson(result));
        }
        catch (com.google.gson.JsonParseException e) {
            badRequest(ctx);
        }
        catch (DataAccessException e) {
            if ("Game Already Made".equals(e.getMessage())) {
                badRequest(ctx);
                // Preserve the specific message for an existing game.
                sendError(ctx, 400, "Error: game already exists");
            }
            else {
                serverError(ctx);
            }
        }
        catch (AuthenticationException e) {
            if ("Unauthorized".equals(e.getMessage())) {
                unauthorized(ctx);
            }
            else {
                serverError(ctx);
            }
        }
        catch (BadRequestResponse e) {
            if ("bad request".equals(e.getMessage())) {
                badRequest(ctx);
            }
            else {
                serverError(ctx);
            }
        }
    }
    public void joinGame(Context ctx) {
        try {
            String token = ctx.header("Authorization");

            JoinGameRequest body = gson.fromJson(ctx.body(), JoinGameRequest.class);

            if (body == null) {
                throw new BadRequestResponse("bad request");
            }

            JoinGameRequest request = new JoinGameRequest(
                    token,
                    body.playerColor(),
                    body.gameID()
            );

            service.joinGame(request);
            ctx.status(200).result("{}");
        }
        catch (com.google.gson.JsonParseException e) {
            badRequest(ctx);
        }
        catch (BadRequestResponse e) {
            if ("bad request".equals(e.getMessage())) {
                badRequest(ctx);
            }
            else {
                serverError(ctx);
            }
        }
        catch (AuthenticationException e) {
            if ("Unauthorized".equals(e.getMessage())) {
                unauthorized(ctx);
            }
            else {
                serverError(ctx);
            }
        }
        catch (DataAccessException e) {
            if ("already taken".equals(e.getMessage())) {
                forbidden(ctx, "Error: game already taken");
            }
            else {
                serverError(ctx);
            }
        }
    }
    public void clear(Context ctx) throws DataAccessException {
        try {
            service.clear();
            ctx.status(200).result("{}");
        }
        catch (DataAccessException e) {
            serverError(ctx);
        }
    }



}
