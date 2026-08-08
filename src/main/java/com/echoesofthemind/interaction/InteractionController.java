package com.echoesofthemind.interaction;

import com.echoesofthemind.GameConstants;
import com.echoesofthemind.camera.CameraManager;
import com.echoesofthemind.world.InteractableBox;
import com.echoesofthemind.world.WorldBuilder;
import javafx.geometry.Point3D;

/**
 * Handles note + Office_Box clue interactions via look-ray / AABB tests.
 */
public class InteractionController {

    private final WorldBuilder world;

    private boolean notePanelOpen;
    private boolean noteRead;

    private boolean boxPanelOpen;
    private InteractableBox activeBox;
    private String activeClueText = "";

    public InteractionController(WorldBuilder world) {
        this.world = world;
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

    public boolean isUiBlocking() {
        return notePanelOpen || boxPanelOpen;
    }

    public String getActiveClueText() {
        return activeClueText;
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
        if (boxPanelOpen) {
            return false;
        }
        Point3D origin = new Point3D(camera.getX(), camera.getY(), camera.getZ());
        Point3D direction = camera.getViewDirection();
        return rayHitsNote(origin, direction);
    }

    public boolean canInteract(CameraManager camera) {
        return canInteractWithNote(camera) || getLookedAtBox(camera) != null;
    }

    public String getInteractHint(CameraManager camera) {
        if (canInteractWithNote(camera)) {
            return "[ E ] Read note";
        }
        InteractableBox box = getLookedAtBox(camera);
        if (box != null) {
            return "[ E ] " + box.getHintLabel();
        }
        return "";
    }

    public void handleInteractPress(CameraManager camera) {
        if (notePanelOpen) {
            notePanelOpen = false;
            return;
        }
        if (boxPanelOpen) {
            closeBoxPanel();
            return;
        }

        InteractableBox box = getLookedAtBox(camera);
        if (box != null) {
            openBox(box, camera);
            return;
        }

        if (canInteractWithNote(camera)) {
            notePanelOpen = true;
            noteRead = true;
        }
    }

    private void openBox(InteractableBox box, CameraManager camera) {
        activeBox = box;
        activeClueText = box.getClueText() + "\n\n(Press E to close)";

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
    }

    /**
     * Far away → use the normal hold distance. Up close → pull the box toward the camera
     * so it stays in front of furniture instead of piercing through it.
     */
    private double computeInspectHoldDistance(double distanceAlongRayToBox) {
        double adaptive = distanceAlongRayToBox - GameConstants.INSPECT_HOLD_CLEARANCE;
        double holdDist = Math.min(GameConstants.INSPECT_HOLD_DISTANCE, adaptive);
        return Math.max(GameConstants.INSPECT_HOLD_MIN_DISTANCE, holdDist);
    }

    private void closeBoxPanel() {
        boxPanelOpen = false;
        if (activeBox != null) {
            activeBox.returnToRest();
            activeBox = null;
        }
        activeClueText = "";
    }

    private boolean rayHitsNote(Point3D origin, Point3D direction) {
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
                halfD) >= 0;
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

    /** @return enter distance, or -1 if no hit within max interact range */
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
