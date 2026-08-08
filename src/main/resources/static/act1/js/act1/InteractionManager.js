/**
 * InteractionManager.js
 * Sequential State-Machine Puzzle Logic (puzzleState 0 -> 5)
 * for Echoes of the Mind — Act 1.
 */

import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js';

export class InteractionManager {
    constructor(camera, scene, boxes, audioManager, lightingManager, hudOverlay) {
        this.camera = camera;
        this.scene = scene;
        this.boxes = boxes || [];
        this.audioManager = audioManager;
        this.lightingManager = lightingManager;
        this.hudOverlay = hudOverlay;

        // State Machine (0 -> 5)
        this.puzzleState = 0;

        // Player Inventory
        this.inventory = {
            hasFilmSlice: false,
            hasMasterKey: false
        };

        this.raycaster = new THREE.Raycaster();
        this.targetedBox = null;
        this.inspectedBox = null;
        this.isModalOpen = false;
        this.isScreenShaking = false;
        this.shakeTimer = 0;
        this.shakeIntensity = 0.08;

        this.setupKeyboardListeners();
    }

    setupKeyboardListeners() {
        window.addEventListener('keydown', (e) => {
            if (e.key === 'e' || e.key === 'E') {
                this.handleInteractPress();
            }
            if (e.key === 'Escape') {
                this.closeCurrentModalOrInspection();
            }
        });
    }

    update(deltaTime) {
        if (this.isScreenShaking) {
            this.shakeTimer -= deltaTime;
            if (this.shakeTimer <= 0) {
                this.isScreenShaking = false;
                this.shakeTimer = 0;
            } else {
                // Apply 0.5s camera screen shake jitter
                this.camera.position.x += (Math.random() - 0.5) * this.shakeIntensity;
                this.camera.position.y += (Math.random() - 0.5) * this.shakeIntensity;
            }
        }

        if (this.isModalOpen) return;

        // Raycast crosshair target box detection
        this.raycaster.setFromCamera(new THREE.Vector2(0, 0), this.camera);
        const intersects = this.raycaster.intersectObjects(this.boxes, true);

        if (intersects.length > 0 && intersects[0].distance <= 3.5) {
            const hitObj = intersects[0].object;
            const box = this.findParentBox(hitObj);
            this.targetedBox = box;
            this.updateHudPrompt(box);
        } else {
            this.targetedBox = null;
            this.clearHudPrompt();
        }
    }

    findParentBox(obj) {
        let cur = obj;
        while (cur) {
            if (cur.userData && cur.userData.boxId !== undefined) {
                return cur;
            }
            cur = cur.parent;
        }
        return null;
    }

    updateHudPrompt(box) {
        if (!box || !this.hudOverlay) return;
        const boxId = box.userData.boxId;

        // Ensure non-emissive material relies purely on crosshair HUD prompt
        let promptText = '';

        if (this.isBoxInteractable(boxId)) {
            if (boxId === 1) promptText = '[ E ] Inspect Desk Box';
            else if (boxId === 2) promptText = '[ E ] Examine Clock Box (Passcode Required)';
            else if (boxId === 3) promptText = '[ E ] Open Bookshelf Box';
            else if (boxId === 4) promptText = '[ E ] Insert Film Slice into Projector Box';
            else if (boxId === 5 || boxId === 6) promptText = '[ E ] Unlock Sofa Box';
        } else {
            promptText = '[ Locked — Solve prior clues first ]';
        }

        if (typeof this.hudOverlay.setPrompt === 'function') {
            this.hudOverlay.setPrompt(promptText);
        }
    }

    clearHudPrompt() {
        if (this.hudOverlay && typeof this.hudOverlay.clearPrompt === 'function') {
            this.hudOverlay.clearPrompt();
        }
    }

    isBoxInteractable(boxId) {
        switch (boxId) {
            case 1:
                return this.puzzleState >= 0; // Box 1 available at puzzleState 0
            case 2:
                return this.puzzleState >= 1; // Box 2 available when puzzleState >= 1
            case 3:
                return this.puzzleState >= 2; // Box 3 available when puzzleState >= 2
            case 4:
                return this.puzzleState >= 3; // Box 4 available when puzzleState >= 3
            case 5:
            case 6:
                return this.puzzleState >= 4; // Boxes 5 & 6 available when puzzleState >= 4
            default:
                return false;
        }
    }

    handleInteractPress() {
        if (this.isModalOpen) {
            this.closeCurrentModalOrInspection();
            return;
        }

        if (!this.targetedBox) return;

        const boxId = this.targetedBox.userData.boxId;

        if (!this.isBoxInteractable(boxId)) {
            if (this.audioManager) this.audioManager.playErrorSound();
            if (this.hudOverlay && typeof this.hudOverlay.showMessage === 'function') {
                this.hudOverlay.showMessage('This box is locked. You need to solve previous clues first.');
            }
            return;
        }

        // Handle Box Interactions based on puzzleState
        switch (boxId) {
            case 1:
                this.interactBox1();
                break;
            case 2:
                this.interactBox2();
                break;
            case 3:
                this.interactBox3();
                break;
            case 4:
                this.interactBox4();
                break;
            case 5:
            case 6:
                this.interactBox5And6(boxId);
                break;
        }
    }

    /**
     * Box 1 (Desk Box):
     * Unlocked -> Inspecting gives photo clue note ("Time stood still at 3:15"), sets puzzleState = 1.
     * Drops ambient wind audio briefly.
     */
    interactBox1() {
        if (this.audioManager) {
            this.audioManager.dropAmbientWindBriefly(3500);
        }

        if (this.puzzleState === 0) {
            this.puzzleState = 1;
        }

        const noteHtml = `
            <div style="background: rgba(20, 16, 12, 0.95); border: 2px solid #8b6d43; padding: 25px; color: #e6d7c3; max-width: 450px; text-align: center; border-radius: 8px; font-family: serif;">
                <h3 style="color: #d4af37; margin-top: 0;">Faded Photograph Clue</h3>
                <p style="font-style: italic; font-size: 1.15em; line-height: 1.6;">"Time stood still at 3:15..."</p>
                <hr style="border-color: #5a462e; margin: 15px 0;">
                <p style="font-size: 0.9em; color: #a89885;">(Check the clock box with this passcode time.)</p>
                <button id="close-modal-btn" style="margin-top: 15px; padding: 8px 18px; background: #5a462e; color: #fff; border: none; cursor: pointer; border-radius: 4px;">Close [E]</button>
            </div>
        `;
        this.openModal(noteHtml);
    }

    /**
     * Box 2 (Clock Box):
     * Uninteractable until puzzleState === 1. Prompts 3-digit modal (315).
     * Solving it gives Film Slice item, sets puzzleState = 2, and calls onBox2Solved() (book fall animation & sound).
     */
    interactBox2() {
        const passModalHtml = `
            <div style="background: rgba(20, 16, 12, 0.95); border: 2px solid #8b6d43; padding: 25px; color: #e6d7c3; max-width: 420px; text-align: center; border-radius: 8px;">
                <h3 style="color: #d4af37; margin-top: 0;">Clock Box Lock</h3>
                <p>Enter the 3-digit passcode:</p>
                <input type="text" id="clock-passcode-input" maxlength="3" placeholder="___" style="font-size: 1.8em; letter-spacing: 10px; width: 120px; text-align: center; background: #1a1410; color: #ffd700; border: 1px solid #8b6d43; padding: 5px; border-radius: 4px;">
                <br><br>
                <button id="submit-passcode-btn" style="padding: 8px 20px; background: #8b6d43; color: #fff; border: none; cursor: pointer; border-radius: 4px; font-weight: bold;">Unlock</button>
                <button id="close-modal-btn" style="margin-left: 10px; padding: 8px 16px; background: #44372c; color: #ccc; border: none; cursor: pointer; border-radius: 4px;">Cancel</button>
                <p id="passcode-error-msg" style="color: #ff5555; display: none; margin-top: 10px;"></p>
            </div>
        `;
        this.openModal(passModalHtml);

        setTimeout(() => {
            const input = document.getElementById('clock-passcode-input');
            const submitBtn = document.getElementById('submit-passcode-btn');
            if (input) input.focus();

            if (submitBtn) {
                submitBtn.addEventListener('click', () => this.verifyBox2Passcode());
            }
            if (input) {
                input.addEventListener('keyup', (e) => {
                    if (e.key === 'Enter') this.verifyBox2Passcode();
                });
            }
        }, 50);
    }

    verifyBox2Passcode() {
        const input = document.getElementById('clock-passcode-input');
        const errorMsg = document.getElementById('passcode-error-msg');
        if (!input) return;

        if (input.value.trim() === '315') {
            this.inventory.hasFilmSlice = true;
            this.puzzleState = 2;
            this.closeCurrentModalOrInspection();
            this.onBox2Solved();
        } else {
            if (this.audioManager) this.audioManager.playErrorSound();
            if (errorMsg) {
                errorMsg.innerText = 'Incorrect Passcode!';
                errorMsg.style.display = 'block';
            }
        }
    }

    /**
     * Event when Box 2 is solved:
     * Gives Film Slice item, triggers book fall animation & sound.
     */
    onBox2Solved() {
        if (this.audioManager) {
            this.audioManager.playSuccessSound();
            setTimeout(() => this.audioManager.playBookFallSound(), 400);
        }

        if (this.hudOverlay && typeof this.hudOverlay.showMessage === 'function') {
            this.hudOverlay.showMessage('Unlocked Clock Box! Acquired Item: [Film Slice]. A heavy book fell from the shelf!');
        }
    }

    /**
     * Box 3 (Bookshelf Box):
     * Uninteractable until puzzleState === 2. Solving sets puzzleState = 3
     * and calls onBox3Solved() (flickers desk lamp point light for 3 seconds).
     */
    interactBox3() {
        if (this.puzzleState === 2) {
            this.puzzleState = 3;
        }

        this.onBox3Solved();

        const box3Html = `
            <div style="background: rgba(20, 16, 12, 0.95); border: 2px solid #8b6d43; padding: 25px; color: #e6d7c3; max-width: 450px; text-align: center; border-radius: 8px;">
                <h3 style="color: #d4af37; margin-top: 0;">Bookshelf Box Unlocked</h3>
                <p style="font-size: 1.1em;">You found notes on light reflection! The desk lamp starts flickering ominously...</p>
                <button id="close-modal-btn" style="margin-top: 15px; padding: 8px 18px; background: #5a462e; color: #fff; border: none; cursor: pointer; border-radius: 4px;">Continue [E]</button>
            </div>
        `;
        this.openModal(box3Html);
    }

    /**
     * Event when Box 3 is solved:
     * Flickers desk lamp point light for 3 seconds.
     */
    onBox3Solved() {
        if (this.audioManager) {
            this.audioManager.playSuccessSound();
        }
        if (this.lightingManager && typeof this.lightingManager.flickerDeskLamp === 'function') {
            this.lightingManager.flickerDeskLamp(3);
        }
        if (this.hudOverlay && typeof this.hudOverlay.showMessage === 'function') {
            this.hudOverlay.showMessage('Bookshelf Box Solved! The desk lamp lights begin to flicker...');
        }
    }

    /**
     * Box 4 (Projector Box):
     * Uninteractable until puzzleState === 3. Inserting film slice sets puzzleState = 4
     * and calls onBox4Solved() (triggers 0.5s camera screen shake + deep whisper audio).
     */
    interactBox4() {
        if (!this.inventory.hasFilmSlice) {
            if (this.audioManager) this.audioManager.playErrorSound();
            const needItemHtml = `
                <div style="background: rgba(20, 16, 12, 0.95); border: 2px solid #8b6d43; padding: 25px; color: #e6d7c3; max-width: 420px; text-align: center; border-radius: 8px;">
                    <h3 style="color: #ff5555; margin-top: 0;">Projector Box Slot Empty</h3>
                    <p>Requires item: <strong>[Film Slice]</strong> to operate.</p>
                    <button id="close-modal-btn" style="margin-top: 15px; padding: 8px 18px; background: #5a462e; color: #fff; border: none; cursor: pointer; border-radius: 4px;">Close [E]</button>
                </div>
            `;
            this.openModal(needItemHtml);
            return;
        }

        if (this.puzzleState === 3) {
            this.puzzleState = 4;
        }

        this.onBox4Solved();

        const box4Html = `
            <div style="background: rgba(20, 16, 12, 0.95); border: 2px solid #8b6d43; padding: 25px; color: #e6d7c3; max-width: 450px; text-align: center; border-radius: 8px;">
                <h3 style="color: #d4af37; margin-top: 0;">Projector Box Activated</h3>
                <p style="font-size: 1.1em;">You inserted the [Film Slice]. The room vibrates as a deep whisper echoes!</p>
                <button id="close-modal-btn" style="margin-top: 15px; padding: 8px 18px; background: #5a462e; color: #fff; border: none; cursor: pointer; border-radius: 4px;">Continue [E]</button>
            </div>
        `;
        this.openModal(box4Html);
    }

    /**
     * Event when Box 4 is solved:
     * Triggers 0.5s camera screen shake + deep whisper audio.
     */
    onBox4Solved() {
        // Trigger 0.5s camera screen shake
        this.isScreenShaking = true;
        this.shakeTimer = 0.5;

        if (this.audioManager) {
            this.audioManager.playDeepWhisperSound();
        }
        if (this.hudOverlay && typeof this.hudOverlay.showMessage === 'function') {
            this.hudOverlay.showMessage('Inserted Film Slice into Projector Box! A chilling whisper echoes through the room...');
        }
    }

    /**
     * Boxes 5 & 6 (Sofa Boxes):
     * Uninteractable until puzzleState === 4. Unlocking grants Storehouse Master Key note and plays door unlock audio.
     */
    interactBox5And6(boxId) {
        this.inventory.hasMasterKey = true;
        if (this.puzzleState === 4) {
            this.puzzleState = 5;
        }

        if (this.audioManager) {
            this.audioManager.playDoorUnlockSound();
        }

        const box56Html = `
            <div style="background: rgba(20, 16, 12, 0.95); border: 2px solid #d4af37; padding: 25px; color: #e6d7c3; max-width: 460px; text-align: center; border-radius: 8px;">
                <h3 style="color: #d4af37; margin-top: 0;">Sofa Box Unlocked!</h3>
                <p style="font-size: 1.15em; font-weight: bold; color: #ffd700;">Acquired: [Storehouse Master Key]</p>
                <p style="font-style: italic;">"You have retrieved the master key to unlock the exit door."</p>
                <button id="close-modal-btn" style="margin-top: 15px; padding: 8px 20px; background: #8b6d43; color: #fff; border: none; cursor: pointer; border-radius: 4px; font-weight: bold;">Claim Key & Exit [E]</button>
            </div>
        `;
        this.openModal(box56Html);

        if (this.hudOverlay && typeof this.hudOverlay.showMessage === 'function') {
            this.hudOverlay.showMessage('Sofa Box Solved! Acquired Storehouse Master Key!');
        }
    }

    openModal(contentHtml) {
        this.isModalOpen = true;
        let modalContainer = document.getElementById('game-puzzle-modal');
        if (!modalContainer) {
            modalContainer = document.createElement('div');
            modalContainer.id = 'game-puzzle-modal';
            modalContainer.style.position = 'fixed';
            modalContainer.style.top = '0';
            modalContainer.style.left = '0';
            modalContainer.style.width = '100vw';
            modalContainer.style.height = '100vh';
            modalContainer.style.backgroundColor = 'rgba(0, 0, 0, 0.7)';
            modalContainer.style.display = 'flex';
            modalContainer.style.alignItems = 'center';
            modalContainer.style.justifyContent = 'center';
            modalContainer.style.zIndex = '9999';
            document.body.appendChild(modalContainer);
        }

        modalContainer.innerHTML = contentHtml;
        modalContainer.style.display = 'flex';

        const closeBtn = document.getElementById('close-modal-btn');
        if (closeBtn) {
            closeBtn.addEventListener('click', () => this.closeCurrentModalOrInspection());
        }
    }

    closeCurrentModalOrInspection() {
        const modalContainer = document.getElementById('game-puzzle-modal');
        if (modalContainer) {
            modalContainer.style.display = 'none';
        }
        this.isModalOpen = false;
        if (this.audioManager) {
            this.audioManager.playUiClick();
        }
    }
}
