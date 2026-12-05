package com.cityblock.backend.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cityblock.backend.service.GameService;

@RestController 
@RequestMapping ("/api/game")
public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping ("/roll-dice")
    public void rollDice(@RequestHeader("X-Session-Token") String token, @RequestHeader("X-Room-Code") String roomCode) {
        gameService.handleDiceRoll(token, roomCode);
    }
}
