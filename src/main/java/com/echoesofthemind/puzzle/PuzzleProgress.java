package com.echoesofthemind.puzzle;

import java.util.EnumSet;
import java.util.Set;

/**
 * Tracks clue inspection, puzzle solves, and inventory flags for Act 1.
 */
public final class PuzzleProgress {

    public static final int CLOCK_COMBINATION = 315;
    /** Dial code for sofa chest B — from the assembled reel / shadow clue. */
    public static final int SOFA_DIAL_CODE = 428;

    private final Set<ClueId> inspected = EnumSet.noneOf(ClueId.class);
    private final Set<ClueId> solved = EnumSet.noneOf(ClueId.class);

    private boolean hasIronKey;
    private boolean hasFilmSlice;
    private boolean hasBrassKey;
    private boolean act1Complete;

    public boolean canFullyOpen(ClueId id) {
        return switch (id) {
            case MEMORY_LOCKET -> true;
            case CLOCK_BOX -> isSolved(ClueId.CLOCK_BOX);
            case LIBRARY_BOX -> hasIronKey() || isSolved(ClueId.LIBRARY_BOX);
            case FILM_REEL -> canInsertFilmSlice() || isSolved(ClueId.FILM_REEL);
            case SOFA_CHEST_A -> canUnlockSofaChestA() || isSolved(ClueId.SOFA_CHEST_A);
            case SOFA_CHEST_B -> isSolved(ClueId.SOFA_CHEST_B);
            default -> false;
        };
    }

    public boolean canUnlockSofaChestA() {
        return hasBrassKey() && hasInspected(ClueId.FILM_REEL) && !isSolved(ClueId.SOFA_CHEST_A);
    }

    public boolean canInsertFilmSlice() {
        return hasFilmSlice() && hasInspected(ClueId.LIBRARY_BOX) && !isSolved(ClueId.FILM_REEL);
    }

    /** True when E should open the rotary lock UI instead of a plain examine panel. */
    public boolean needsCombination(ClueId id) {
        if (id == ClueId.CLOCK_BOX) {
            return hasInspected(ClueId.MEMORY_LOCKET) && !isSolved(ClueId.CLOCK_BOX);
        }
        if (id == ClueId.SOFA_CHEST_B) {
            return isSolved(ClueId.SOFA_CHEST_A) && !isSolved(ClueId.SOFA_CHEST_B);
        }
        return false;
    }

    public int getCombinationCode(ClueId id) {
        return switch (id) {
            case CLOCK_BOX -> CLOCK_COMBINATION;
            case SOFA_CHEST_B -> SOFA_DIAL_CODE;
            default -> -1;
        };
    }

    public String getCombinationInteractHint(ClueId id) {
        return id == ClueId.SOFA_CHEST_B ? "Enter dial code" : "Enter combination";
    }

    public String getCombinationLockTitle(ClueId id) {
        return id == ClueId.SOFA_CHEST_B ? "Dial Lock" : "Rotary Lock";
    }

    public String getCombinationLockHint(ClueId id) {
        return switch (id) {
            case CLOCK_BOX -> "Enter the time from the photograph.\n0–9 to dial · Esc to cancel";
            case SOFA_CHEST_B -> "Enter the code from the film reel note.\n0–9 to dial · Esc to cancel";
            default -> "0–9 to dial · Esc to cancel";
        };
    }

    public boolean isSolved(ClueId id) {
        return solved.contains(id);
    }

    public boolean isAct1Complete() {
        return act1Complete;
    }

    /** Bedroom exit — unlocked in Act 2 when the living-room key is found. */
    public boolean isBedroomDoorUnlocked() {
        return false;
    }

    public String getDeskNoteText() {
        return "Darkroom log — fixer almost gone.\n"
                + "Without it the reel will blank in minutes.\n"
                + "Last spare bottle: the old storehouse.\n\n"
                + "(Press E to close)";
    }

    public String getDoorLockedAfterAct1Hint() {
        return "The lock holds. You need the living room key.";
    }

    public boolean hasIronKey() {
        return hasIronKey;
    }

    public boolean hasFilmSlice() {
        return hasFilmSlice;
    }

    public boolean hasBrassKey() {
        return hasBrassKey;
    }

    public boolean hasInspected(ClueId id) {
        return inspected.contains(id);
    }

    public void markInspected(ClueId id) {
        inspected.add(id);
    }

    public void solveClockBox() {
        solved.add(ClueId.CLOCK_BOX);
        hasIronKey = true;
        inspected.add(ClueId.CLOCK_BOX);
    }

    public void solveLibraryBox() {
        solved.add(ClueId.LIBRARY_BOX);
        hasIronKey = false;
        hasFilmSlice = true;
        inspected.add(ClueId.LIBRARY_BOX);
    }

    public void solveFilmReel() {
        solved.add(ClueId.FILM_REEL);
        hasFilmSlice = false;
        hasBrassKey = true;
        inspected.add(ClueId.FILM_REEL);
    }

    public void solveSofaChestA() {
        solved.add(ClueId.SOFA_CHEST_A);
        hasBrassKey = false;
        inspected.add(ClueId.SOFA_CHEST_A);
    }

    public void solveSofaChestB() {
        solved.add(ClueId.SOFA_CHEST_B);
        act1Complete = true;
        inspected.add(ClueId.SOFA_CHEST_B);
    }

    public String getLookHint(ClueId id) {
        return switch (id) {
            case MEMORY_LOCKET -> "Inspect wooden box";
            case CLOCK_BOX -> isSolved(ClueId.CLOCK_BOX) ? "Inspect box"
                    : hasInspected(ClueId.MEMORY_LOCKET) ? "Enter combination"
                    : "Inspect locked box";
            case LIBRARY_BOX -> hasIronKey() ? "Unlock chest"
                    : isSolved(ClueId.LIBRARY_BOX) ? "Inspect chest"
                    : "Inspect wooden chest";
            case FILM_REEL -> canInsertFilmSlice() ? "Insert film slice"
                    : isSolved(ClueId.FILM_REEL) ? "Inspect reel"
                    : "Inspect film reel";
            case SOFA_CHEST_A -> canUnlockSofaChestA() ? "Unlock chest"
                    : isSolved(ClueId.SOFA_CHEST_A) ? "Inspect chest"
                    : "Inspect chest";
            case SOFA_CHEST_B -> isSolved(ClueId.SOFA_CHEST_B) ? "Inspect chest"
                    : isSolved(ClueId.SOFA_CHEST_A) ? "Enter dial code"
                    : "Inspect chest";
        };
    }

    public String getExamineText(ClueId id) {
        return switch (id) {
            case MEMORY_LOCKET -> "";
            case CLOCK_BOX -> {
                if (!hasInspected(ClueId.MEMORY_LOCKET)) {
                    yield "A small trinket box with a stiff rotary lock.\n"
                            + "Three digits — but you don't have a combination yet.";
                }
                if (!isSolved(ClueId.CLOCK_BOX)) {
                    yield "A three-digit rotary lock.\n"
                            + "The photograph showed hands frozen at 3:15…";
                }
                yield "";
            }
            case LIBRARY_BOX -> {
                if (!hasIronKey() && !isSolved(ClueId.LIBRARY_BOX)) {
                    yield "A locked wooden chest wedged between books.\nIt won't budge.";
                }
                yield "";
            }
            case FILM_REEL -> {
                if (!hasInspected(ClueId.LIBRARY_BOX)) {
                    yield "A metal canister for film reels.\nSomething about it feels incomplete.";
                }
                if (!hasFilmSlice() && !isSolved(ClueId.FILM_REEL)) {
                    yield "A slice of celluloid is missing from the reel.\n"
                            + "You don't have a piece that fits yet.";
                }
                yield "";
            }
            case SOFA_CHEST_A -> {
                if (!hasInspected(ClueId.FILM_REEL)) {
                    yield "It's locked shut by a complex mechanism.\nYou can't even find a keyhole.";
                }
                if (!hasBrassKey() && !isSolved(ClueId.SOFA_CHEST_A)) {
                    yield "A brass lock faces you — but you don't have the right key.";
                }
                yield "";
            }
            case SOFA_CHEST_B -> {
                if (!hasInspected(ClueId.FILM_REEL)) {
                    yield "It's locked shut by a complex mechanism.\nYou can't even find a keyhole.";
                }
                if (!isSolved(ClueId.SOFA_CHEST_A)) {
                    yield "A three-digit dial lock.\nIt won't turn until the brass lock on the other chest is open.";
                }
                yield "";
            }
        };
    }

    public String getOpenedText(ClueId id) {
        return switch (id) {
            case MEMORY_LOCKET -> "A faded photograph of a child holding a pocket watch.\n"
                    + "The hands are frozen at 3:15.\n\n"
                    + "Scrawled on the back:\n"
                    + "\"Time stood still the night the noise started.\"";
            case CLOCK_BOX -> "The lock clicks.\n\n"
                    + "Inside: a heavy iron key engraved with a feather.";
            case LIBRARY_BOX -> "A missing slice of celluloid and a note:\n"
                    + "\"Look where the shadow falls.\"";
            case FILM_REEL -> "The slice slides into the reel with a soft click.\n\n"
                    + "For a heartbeat a frame burns on the wall — a long shadow\n"
                    + "stretching toward the floorboards.\n\n"
                    + "Inside the tin: a brass key and a scrap of paper.\n"
                    + "Dial code for the second chest: " + SOFA_DIAL_CODE + ".";
            case SOFA_CHEST_A -> "The brass key turns.\n\n"
                    + "The first lock yields — but the dial on the second chest still holds.";
            case SOFA_CHEST_B -> "Both locks click open.\n\n"
                    + "A handwritten note inside:\n"
                    + "\"The storehouse key is in the living room.\"";
        };
    }

    public boolean prerequisiteMet(ClueId id) {
        return switch (id) {
            case MEMORY_LOCKET -> true;
            case CLOCK_BOX -> hasInspected(ClueId.MEMORY_LOCKET);
            case LIBRARY_BOX -> hasIronKey() || isSolved(ClueId.LIBRARY_BOX);
            case FILM_REEL -> hasInspected(ClueId.LIBRARY_BOX);
            case SOFA_CHEST_A -> hasInspected(ClueId.FILM_REEL);
            case SOFA_CHEST_B -> isSolved(ClueId.SOFA_CHEST_A);
        };
    }
}
