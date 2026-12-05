package com.cityblock.backend.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cityblock.backend.service.RoomService;
import com.cityblock.backend.entity.Player;
import com.cityblock.backend.entity.Room;

@RestController
@RequestMapping ("/api/rooms")
public class RoomController {
    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping ("/create")
    public Room createRoom(@RequestHeader("X-Session-Token") String token) {
        Player player = roomService.getPlayerByToken(token);
        if (player == null) {
            throw new IllegalArgumentException("Invalid token");
        }
        return roomService.createRoom(player.getId());
    }

    @PostMapping ("/join")
    public void joinRoom(@RequestHeader("X-Session-Token") String token, @RequestHeader("X-Room-Code") String roomCode) {
        Player player = roomService.getPlayerByToken(token);
        if (player == null) {
            throw new IllegalArgumentException("Invalid token");
        }
        roomService.joinRoom(roomCode, player.getId());
    }

    @PostMapping ("/start")
    public void startGame(@RequestHeader("X-Session-Token") String token, @RequestHeader("X-Room-Code") String roomCode) {
        Player player = roomService.getPlayerByToken(token);
        Room room = roomService.getRoomByCode(roomCode);
        if (player == null || room == null || !room.getCreatorId().equals(player.getId())) {
            throw new IllegalArgumentException("Invalid token");
        }
        roomService.startGame(room.getId());
    }

    @PostMapping ("/reset")
    public void resetGame(@RequestHeader("X-Session-Token") String token, @RequestHeader("X-Room-Code") String roomCode) {
        Player player = roomService.getPlayerByToken(token);
        Room room = roomService.getRoomByCode(roomCode);
        if (player == null || room == null || !room.getCreatorId().equals(player.getId())) {
            throw new IllegalArgumentException("Invalid token");
        }
        roomService.resetGame(room.getId());
    }
}
