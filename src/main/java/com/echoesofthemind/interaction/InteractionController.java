package com.echoesofthemind.interaction;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.audio.SfxPlayer;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.puzzle.ClueId;
import com.echoesofthemind.puzzle.PuzzleProgress;
import com.echoesofthemind.world.InteractableBox;
import com.echoesofthemind.world.WorldBuilder;
import javafx.geometry.Point3D;

/**
 * Handles note + clue-box interactions via look-ray / AABB tests.
 */
public class InteractionController {

    private final WorldBuilder world;
    private final PuzzleProgress puzzle;

    private boolean notePanelOpen;
    private boolean noteRead;

    private boolean boxPanelOpen;
    /** True when showing locked-box examine text (no 3D fly animation). */
    private boolean examinePanelOpen;
    private boolean combinationPanelOpen;
    private InteractableBox activeBox;
    private String activeClueText = "";
    private String combinationLockTitle = "";
    private String combinationLockHint = "";

    private String transientHudMessage = "";
    private long transientHudUntilMs;

    private Runnable onLeaveBedroom;

    public InteractionController(WorldBuilder world, PuzzleProgress puzzle) {
        this.world = world;
        this.puzzle = puzzle;
    }

    public boolean isNotePanelOpen() {
        return notePanelOpen;
    }

    public boolean isNoteRead() {
        return noteRead;
    }

    public boolean isBoxPanelOpen() {
        return boxPanelOpen;
    }

    public boolean isExaminePanelOpen() {
        return examinePanelOpen;
    }

    public boolean isCombinationPanelOpen() {
        return combinationPanelOpen;
    }

    public boolean isUiBlocking() {
        return notePanelOpen || boxPanelOpen || examinePanelOpen || combinationPanelOpen;
    }

    public String getActiveClueText() {
        return activeClueText;
    }

    public String getDeskNoteText() {
        return puzzle.getDeskNoteText();
    }

    public String getCombinationLockTitle() {
        return combinationLockTitle;
    }

    public String getCombinationLockHint() {
        return combinationLockHint;
    }

    public String getTransientHudMessage() {
        if (transientHudMessage.isEmpty() || System.currentTimeMillis() > transientHudUntilMs) {
            transientHudMessage = "";
            return "";
        }
        return transientHudMessage;
    }

    public void setOnLeaveBedroom(Runnable onLeaveBedroom) {
        this.onLeaveBedroom = onLeaveBedroom;
    }

    public InteractableBox getLookedAtBox(CameraManager camera) {
        Point3D origin = new Point3D(camera.getX(), camera.getY(), camera.getZ());
        Point3D direction = camera.getViewDirection();
        InteractableBox closest = null;
        double bestT = Double.MAX_VALUE;
        for (InteractableBox box : world.getInteractableBoxes()) {
            double t = rayEnterAabb(origin, direction, box);
            if (t >= 0 && t < bestT && t <= GameConstants.MAX_INTERACT_DISTANCE) {
                bestT = t;
                closest = box;
            }
        }
        return closest;
    }

    public boolean canInteractWithNote(CameraManager camera) {
        if (boxPanelOpen || examinePanelOpen || combinationPanelOpen) {
            return false;
        }
        return getNoteRayDistance(camera) >= 0;
    }

    public boolean canInteractWithDoor(CameraManager camera) {
        if (isUiBlocking() || puzzle.isBedroomDoorUnlocked()) {
            return false;
        }
        return getDoorRayDistance(camera) >= 0;
    }

    public boolean canInteract(CameraManager camera) {
        return canInteractWithNote(camera)
                || canInteractWithDoor(camera)
                || getLookedAtBox(camera) != null;
    }

    public String getInteractHint(CameraManager camera) {
        return getInteractHint(camera, getLookedAtBox(camera));
    }

    public String getInteractHint(CameraManager camera, InteractableBox box) {
        double noteDist = getNoteRayDistance(camera);
        double doorDist = getDoorRayDistance(camera);

        if (box != null) {
            if (puzzle.needsCombination(box.getClueId())) {
                return "[ E ] " + puzzle.getCombinationInteractHint(box.getClueId());
            }
            String label = puzzle.getLookHint(box.getClueId());
            if (puzzle.canFullyOpen(box.getClueId())) {
                return "[ E ] " + label;
            }
            return "[ E ] Examine — " + label;
        }

        if (doorDist >= 0 && (noteDist < 0 || doorDist <= noteDist)) {
            if (puzzle.isBedroomDoorUnlocked()) {
                return "[ E ] Open door";
            }
            if (puzzle.isAct1Complete()) {
                return "[ E ] Leave bedroom";
            }
            return "[ E ] Try door";
        }
        if (noteDist >= 0) {
            return "[ E ] Read note";
        }
        return "";
    }

    public void handleInteractPress(CameraManager camera) {
        if (combinationPanelOpen) {
            return;
        }
        if (notePanelOpen) {
            notePanelOpen = false;
            return;
        }
        if (examinePanelOpen) {
            closeExaminePanel();
            return;
        }
        if (boxPanelOpen) {
            closeBoxPanel();
            return;
        }

        InteractableBox box = getLookedAtBox(camera);
        if (box != null) {
            if (puzzle.needsCombination(box.getClueId())) {
                openCombinationPanel(box);
            } else if (puzzle.canFullyOpen(box.getClueId())) {
                openBox(box, camera);
            } else {
                openExamine(box);
            }
            return;
        }

        double doorDist = getDoorRayDistance(camera);
        double noteDist = getNoteRayDistance(camera);
        if (doorDist >= 0 && (noteDist < 0 || doorDist <= noteDist)) {
            tryBedroomDoor();
            return;
        }

        if (noteDist >= 0) {
            notePanelOpen = true;
            noteRead = true;
            SfxPlayer.playPaperNoteUnfold(GameConstants.PAPER_SFX_VOLUME);
        }
    }

    private void tryBedroomDoor() {
        if (puzzle.isAct1Complete()) {
            if (onLeaveBedroom != null) {
                onLeaveBedroom.run();
            }
            return;
        }
        if (puzzle.isBedroomDoorUnlocked()) {
            SfxPlayer.play("door-unlock.wav");
            return;
        }
        SfxPlayer.playDoorLockedLimited(
                GameConstants.DOOR_LOCKED_SFX_SECONDS,
                GameConstants.DOOR_LOCKED_SFX_COOLDOWN_MS);
    }

    public boolean submitCombination(int code, CameraManager camera) {
        if (!combinationPanelOpen || activeBox == null) {
            return false;
        }

        ClueId clueId = activeBox.getClueId();
        int expected = puzzle.getCombinationCode(clueId);
        if (expected < 0 || code != expected) {
            return false;
        }

        switch (clueId) {
            case CLOCK_BOX -> {
                puzzle.solveClockBox();
                SfxPlayer.playPaperNoteUnfold(GameConstants.PAPER_SFX_VOLUME);
            }
            case SOFA_CHEST_B -> {
                puzzle.solveSofaChestB();
                SfxPlayer.play("door-unlock.wav");
            }
            default -> {
                return false;
            }
        }

        combinationPanelOpen = false;
        openBox(activeBox, camera);
        return true;
    }

    public void closeCombinationPanel() {
        combinationPanelOpen = false;
        activeBox = null;
        combinationLockTitle = "";
        combinationLockHint = "";
    }

    private void openCombinationPanel(InteractableBox box) {
        activeBox = box;
        combinationPanelOpen = true;
        combinationLockTitle = puzzle.getCombinationLockTitle(box.getClueId());
        combinationLockHint = puzzle.getCombinationLockHint(box.getClueId());
    }

    private void openExamine(InteractableBox box) {
        activeBox = box;
        activeClueText = puzzle.getExamineText(box.getClueId()) + "\n\n(Press E to close)";
        examinePanelOpen = true;
        SfxPlayer.playPaperNoteUnfold(GameConstants.PAPER_SFX_VOLUME);
    }

    private void closeExaminePanel() {
        examinePanelOpen = false;
        if (activeBox != null) {
            puzzle.markInspected(activeBox.getClueId());
            activeBox = null;
        }
        activeClueText = "";
    }

    private void openBox(InteractableBox box, CameraManager camera) {
        if (box.getClueId() == ClueId.LIBRARY_BOX && puzzle.hasIronKey() && !puzzle.isSolved(ClueId.LIBRARY_BOX)) {
            puzzle.solveLibraryBox();
            world.triggerLibraryBulbFlicker();
            world.revealChandelierShadowClue();
            world.queueLibraryChairHorror();
        }
        if (box.getClueId() == ClueId.FILM_REEL && puzzle.canInsertFilmSlice()) {
            puzzle.solveFilmReel();
            world.queueFilmHorror();
        }
        if (box.getClueId() == ClueId.SOFA_CHEST_A && puzzle.canUnlockSofaChestA()) {
            puzzle.solveSofaChestA();
            SfxPlayer.play("door-unlock.wav");
        }

        activeBox = box;
        activeClueText = puzzle.getOpenedText(box.getClueId()) + "\n\n(Press E to close)";

        Point3D origin = new Point3D(camera.getX(), camera.getY(), camera.getZ());
        Point3D dir = camera.getViewDirection();

        double boxDist = rayEnterAabb(origin, dir, box);
        if (boxDist < 0) {
            boxDist = origin.distance(box.getCenterX(), box.getCenterY(), box.getCenterZ());
        }
        double holdDist = computeInspectHoldDistance(boxDist);

        double holdX = origin.getX() + dir.getX() * holdDist;
        double holdY = origin.getY() + dir.getY() * holdDist;
        double holdZ = origin.getZ() + dir.getZ() * holdDist;

        box.playInspectAnimation(holdX, holdY, holdZ, null);
        boxPanelOpen = true;
        puzzle.markInspected(box.getClueId());
        SfxPlayer.playPaperNoteUnfold(GameConstants.PAPER_SFX_VOLUME);
    }

    private double computeInspectHoldDistance(double distanceAlongRayToBox) {
        double adaptive = distanceAlongRayToBox - GameConstants.INSPECT_HOLD_CLEARANCE;
        double holdDist = Math.min(GameConstants.INSPECT_HOLD_DISTANCE, adaptive);
        return Math.max(GameConstants.INSPECT_HOLD_MIN_DISTANCE, holdDist);
    }

    private void closeBoxPanel() {
        boolean act1JustFinished = puzzle.isAct1Complete();
        boxPanelOpen = false;
        if (activeBox != null) {
            activeBox.returnToRest();
            activeBox = null;
        }
        activeClueText = "";
        world.playPendingLibraryChairHorror();
        world.playPendingFilmHorror();
        if (act1JustFinished) {
            world.playAct1CompleteWhisper();
        }
    }

    private double getNoteRayDistance(CameraManager camera) {
        Point3D origin = new Point3D(camera.getX(), camera.getY(), camera.getZ());
        Point3D direction = camera.getViewDirection();
        return getNoteRayDistance(origin, direction);
    }

    private double getNoteRayDistance(Point3D origin, Point3D direction) {
        double halfW = world.getNoteWidth() / 2.0;
        double halfH = world.getNoteHeight() / 2.0;
        double halfD = world.getNoteDepth() / 2.0;
        return rayEnterAabb(
                origin,
                direction,
                world.getNoteCenterX(),
                world.getNoteCenterY(),
                world.getNoteCenterZ(),
                halfW,
                halfH,
                halfD);
    }

    private double getDoorRayDistance(CameraManager camera) {
        Point3D origin = new Point3D(camera.getX(), camera.getY(), camera.getZ());
        Point3D direction = camera.getViewDirection();
        return rayEnterAabb(
                origin,
                direction,
                world.getDoorCenterX(),
                world.getDoorCenterY(),
                world.getDoorCenterZ(),
                world.getDoorHalfW(),
                world.getDoorHalfH(),
                world.getDoorHalfD());
    }

    private double rayEnterAabb(Point3D origin, Point3D direction, InteractableBox box) {
        return rayEnterAabb(
                origin,
                direction,
                box.getCenterX(),
                box.getCenterY(),
                box.getCenterZ(),
                box.getHalfW(),
                box.getHalfH(),
                box.getHalfD());
    }

    private double rayEnterAabb(
            Point3D origin,
            Point3D direction,
            double cx,
            double cy,
            double cz,
            double halfW,
            double halfH,
            double halfD) {
        double[] originArr = { origin.getX(), origin.getY(), origin.getZ() };
        double[] dirArr = { direction.getX(), direction.getY(), direction.getZ() };
        double[] minArr = { cx - halfW, cy - halfH, cz - halfD };
        double[] maxArr = { cx + halfW, cy + halfH, cz + halfD };

        double tEnter = 0.0;
        double tExit = GameConstants.MAX_INTERACT_DISTANCE;

        for (int axis = 0; axis < 3; axis++) {
            double d = dirArr[axis];
            double o = originArr[axis];
            if (Math.abs(d) < 1e-9) {
                if (o < minArr[axis] || o > maxArr[axis]) {
                    return -1;
                }
                continue;
            }
            double t1 = (minArr[axis] - o) / d;
            double t2 = (maxArr[axis] - o) / d;
            if (t1 > t2) {
                double tmp = t1;
                t1 = t2;
                t2 = tmp;
            }
            tEnter = Math.max(tEnter, t1);
            tExit = Math.min(tExit, t2);
            if (tEnter > tExit) {
                return -1;
            }
        }
        return tEnter;
    }
}
