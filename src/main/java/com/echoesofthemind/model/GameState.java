package com.echoesofthemind.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Core representation of the player's progress, stored in the HTTP session between requests.
 */
public class GameState implements Serializable {

    private static final long serialVersionUID = 1L;

    private RoomId currentRoom;
    private int glowsticks;
    private final List<ClueId> discoveredClues;

    public GameState() {
        this(RoomId.BEDROOM, 3, new ArrayList<>());
    }

    public GameState(RoomId currentRoom, int glowsticks, List<ClueId> discoveredClues) {
        this.currentRoom = currentRoom;
        this.glowsticks = glowsticks;
        this.discoveredClues = new ArrayList<>(discoveredClues);
    }

    public static GameState newGame() {
        return new GameState();
    }

    public RoomId getCurrentRoom() {
        return currentRoom;
    }

    public void setCurrentRoom(RoomId currentRoom) {
        this.currentRoom = currentRoom;
    }

    public void moveTo(RoomId targetRoom) {
        this.currentRoom = targetRoom;
    }

    public int getGlowsticks() {
        return glowsticks;
    }

    public void setGlowsticks(int glowsticks) {
        this.glowsticks = glowsticks;
    }

    public List<ClueId> getDiscoveredClues() {
        return Collections.unmodifiableList(discoveredClues);
    }

    public boolean hasClue(ClueId clue) {
        return discoveredClues.contains(clue);
    }

    public void addClue(ClueId clue) {
        if (!discoveredClues.contains(clue)) {
            discoveredClues.add(clue);
        }
    }

    public boolean useGlowstick() {
        if (glowsticks <= 0) {
            return false;
        }
        glowsticks--;
        return true;
    }
}
