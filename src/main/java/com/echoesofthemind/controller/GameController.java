package com.echoesofthemind.controller;

import com.echoesofthemind.model.GameState;
import com.echoesofthemind.model.RoomId;
import com.echoesofthemind.session.GameSessionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Main entry controller for the game. GameState lives in the HTTP session between form submissions.
 */
@Controller
public class GameController {

    private final GameSessionService gameSessionService;

    public GameController(GameSessionService gameSessionService) {
        this.gameSessionService = gameSessionService;
    }

    @GetMapping("/")
    public String startGame(HttpSession session, Model model) {
        gameSessionService.initializeSession(session);
        return renderCurrentRoom(session, model);
    }

    @GetMapping("/game")
    public String continueGame(HttpSession session, Model model) {
        if (!gameSessionService.hasGameState(session)) {
            return "redirect:/";
        }
        return renderCurrentRoom(session, model);
    }

    @GetMapping("/room/bedroom")
    public String bedroomShortcut() {
        return "redirect:/game";
    }

    @PostMapping("/action/move")
    public String move(@RequestParam("targetRoom") RoomId targetRoom, HttpSession session) {
        GameState gameState = gameSessionService.getRequiredGameState(session);
        gameState.moveTo(targetRoom);
        gameSessionService.saveGameState(session, gameState);
        return "redirect:/game";
    }

    private String renderCurrentRoom(HttpSession session, Model model) {
        GameState gameState = gameSessionService.getRequiredGameState(session);
        model.addAttribute("gameState", gameState);
        model.addAttribute("room", gameState.getCurrentRoom());
        return gameState.getCurrentRoom().getAssetKey();
    }
}
