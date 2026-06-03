package com.echoesofthemind.model;

/**
 * Identifies collectible clues discovered during exploration.
 */
public enum ClueId {

    BEDROOM_JOURNAL("bedroom_journal", "Torn Journal Page");

    private final String key;
    private final String title;

    ClueId(String key, String title) {
        this.key = key;
        this.title = title;
    }

    public String getKey() {
        return key;
    }

    public String getTitle() {
        return title;
    }
}
