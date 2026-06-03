package com.echoesofthemind.session;

import com.echoesofthemind.model.GameState;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Binds {@link GameState} to the servlet {@link HttpSession} under a single attribute key.
 */
@Service
public class GameSessionService {

    public static final String SESSION_ATTRIBUTE = "echoesGameState";

    public void initializeSession(HttpSession session) {
        session.setAttribute(SESSION_ATTRIBUTE, GameState.newGame());
    }

    public boolean hasGameState(HttpSession session) {
        return session.getAttribute(SESSION_ATTRIBUTE) instanceof GameState;
    }

    public GameState getGameState(HttpSession session) {
        Object value = session.getAttribute(SESSION_ATTRIBUTE);
        if (value instanceof GameState gameState) {
            return gameState;
        }
        return null;
    }

    public GameState getRequiredGameState(HttpSession session) {
        GameState gameState = getGameState(session);
        if (gameState == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No active game session. Start at /.");
        }
        return gameState;
    }

    public void saveGameState(HttpSession session, GameState gameState) {
        session.setAttribute(SESSION_ATTRIBUTE, gameState);
    }
}
