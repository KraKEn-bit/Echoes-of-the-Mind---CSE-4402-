package com.echoesofthemind.model;

/**
 * Identifies every navigable room in the game world.
 * Each constant maps to a pre-rendered scene asset under /static/images/rooms/.
 */
public enum RoomId {

    BEDROOM("bedroom", "Bedroom"),
    HALLWAY("hallway", "Hallway");

    private final String assetKey;
    private final String displayName;

    RoomId(String assetKey, String displayName) {
        this.assetKey = assetKey;
        this.displayName = displayName;
    }

    public String getAssetKey() {
        return assetKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Web path to this room's pre-rendered background image.
     */
    public String getImagePath() {
        return "/images/rooms/" + assetKey + ".png";
    }
}
