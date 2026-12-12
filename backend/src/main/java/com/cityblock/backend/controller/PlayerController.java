package com.cityblock.backend.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cityblock.backend.service.RoomService;
import com.cityblock.backend.service.RoomService.PlayerCredentials;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/players")
public class PlayerController {
    private final RoomService roomService;

    public PlayerController(RoomService roomService) {
        this.roomService = roomService;
    }

    public record CreatePlayerRequest(String username) {}
    
    @Valid
    @PostMapping
    public PlayerCredentials createPlayer(@Valid @RequestBody CreatePlayerRequest request) {
        return roomService.createPlayer(request.username());
    }
}