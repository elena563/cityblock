package com.cityblock.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;

import com.cityblock.backend.entity.Board;
import com.cityblock.backend.entity.Ownable;
import com.cityblock.backend.entity.Piece;
import com.cityblock.backend.entity.Player;
import com.cityblock.backend.entity.Property;
import com.cityblock.backend.entity.Space;
import com.cityblock.backend.entity.enums.PlayerStatus;
import com.cityblock.backend.entity.enums.SpaceType;
import com.cityblock.backend.factory.BoardFactory;
import com.cityblock.backend.repository.DBRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BoardServiceTest {
    private static final String ROOM_ID = "room-1";
    private static final String PLAYER_ID = "player-1";

    @Mock DBRepository dbRepository;
    @Mock BoardFactory boardFactory;
    @Mock BalanceService balanceService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private BoardService boardService;

    @BeforeEach
    void setUp() {
        boardService = new BoardService(boardFactory, dbRepository, objectMapper, balanceService);
    }

    @Test
    void getUnownedOwnableAt_returnsOwnable_whenUnowned() throws Exception {
        stubBoard(boardWith(0, null, 200));

        Ownable result = boardService.getUnownedOwnableAt(PLAYER_ID, ROOM_ID);

        assertNotNull(result);
        assertEquals(SpaceType.PROPERTY, result.getType());
    }

    @Test
    void getUnownedOwnableAt_returnsNull_whenOwned() throws Exception {
        stubBoard(boardWith(0, "other-player", 200));

        assertNull(boardService.getUnownedOwnableAt(PLAYER_ID, ROOM_ID));
    }

    @Test
    void buyProperty_assignsOwnerAndDeductsBalance_whenAffordable() throws Exception {
        stubBoard(boardWith(0, null, 200));
        when(balanceService.getPlayer(PLAYER_ID)).thenReturn(player(1500));

        boolean bought = boardService.buyProperty(PLAYER_ID, ROOM_ID);

        assertTrue(bought);
        verify(balanceService).subtractBalance(PLAYER_ID, 200);

        ArgumentCaptor<String> patch = ArgumentCaptor.forClass(String.class);
        verify(dbRepository).update(eq("rooms"), eq(ROOM_ID), patch.capture());
        Space saved = objectMapper.convertValue(
            objectMapper.readTree(patch.getValue()).get("board").get("spaces").get(0), Space.class);
        assertTrue(saved instanceof Ownable);
        assertEquals(PLAYER_ID, ((Ownable) saved).getOwnerPlayerId());
    }

    @Test
    void buyProperty_returnsFalse_andDoesNotAssign_whenInsufficientBalance() throws Exception {
        stubBoard(boardWith(0, null, 200));
        when(balanceService.getPlayer(PLAYER_ID)).thenReturn(player(100));

        boolean bought = boardService.buyProperty(PLAYER_ID, ROOM_ID);

        assertFalse(bought);
        verify(balanceService, never()).subtractBalance(anyString(), anyInt());
        verify(dbRepository, never()).update(eq("rooms"), anyString(), anyString());
    }

    @Test
    void buyProperty_throws_whenAlreadyOwned() throws Exception {
        stubBoard(boardWith(0, "other-player", 200));

        assertThrows(IllegalStateException.class,
            () -> boardService.buyProperty(PLAYER_ID, ROOM_ID));
        verify(balanceService, never()).subtractBalance(anyString(), anyInt());
    }

    @Test
    void buyProperty_throws_whenSpaceIsNotOwnable() throws Exception {
        Space freeParking = new Space();
        freeParking.setId("space-1");
        freeParking.setPosition(0);
        freeParking.setType(SpaceType.FREE_PARKING);
        stubBoard(board(freeParking));

        assertThrows(IllegalStateException.class,
            () -> boardService.buyProperty(PLAYER_ID, ROOM_ID));
    }

    private Player player(int balance) {
        return new Player(PLAYER_ID, "user", "token", balance, PlayerStatus.ACTIVE);
    }

    private Board boardWith(int position, String ownerId, int price) {
        Property property = new Property();
        property.setId("space-1");
        property.setPosition(position);
        property.setName("Boardwalk");
        property.setType(SpaceType.PROPERTY);
        property.setOwnerPlayerId(ownerId);
        property.setPrice(price);
        property.setBaseRent(50);
        return board(property);
    }

    private Board board(Space space) {
        Board board = new Board();
        board.setSpaces(new ArrayList<>(List.of(space)));
        Piece piece = new Piece();
        piece.setId("piece-1");
        piece.setPlayerId(PLAYER_ID);
        piece.setPosition(space.getPosition());
        board.setPieces(new ArrayList<>(List.of(piece)));
        board.setDecks(new ArrayList<>());
        return board;
    }

    private void stubBoard(Board board) throws Exception {
        ObjectNode room = objectMapper.createObjectNode();
        room.set("board", objectMapper.valueToTree(board));
        when(dbRepository.findById("rooms", ROOM_ID)).thenReturn("OK " + room.toString());
    }
}