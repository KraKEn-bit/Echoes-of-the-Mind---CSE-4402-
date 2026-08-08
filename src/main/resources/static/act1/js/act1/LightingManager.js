/**
 * LightingManager.js
 * Lighting manager for Echoes of the Mind — Act 1.
 * Controls room ambient light, directional moonlight, flashlight, and desk lamp effects.
 */

import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js';

export class LightingManager {
    constructor(scene) {
        this.scene = scene;

        this.ambientLight = null;
        this.dirLight = null;
        this.deskLamp = null;
        this.flashlight = null;

        this.deskLampDefaultIntensity = 2.5;
        this.isFlickeringDeskLamp = false;
        this.flickerInterval = null;

        this.initLights();
    }

    initLights() {
        // Subtle dark ambient light
        this.ambientLight = new THREE.AmbientLight(0x2a2420, 0.4);
        this.scene.add(this.ambientLight);

        // Directional moon light
        this.dirLight = new THREE.DirectionalLight(0x708090, 0.8);
        this.dirLight.position.set(5, 10, 5);
        this.dirLight.castShadow = true;
        this.scene.add(this.dirLight);

        // Desk Lamp Point Light
        this.deskLamp = new THREE.PointLight(0xffaa44, this.deskLampDefaultIntensity, 8);
        this.deskLamp.position.set(-2.5, 2.2, -1.5);
        this.deskLamp.castShadow = true;
        this.scene.add(this.deskLamp);

        // Flashlight (SpotLight tied to camera)
        this.flashlight = new THREE.SpotLight(0xfff5ea, 4.0, 15, Math.PI / 6, 0.4, 1.5);
        this.flashlight.position.set(0, 1.6, 0);
        this.scene.add(this.flashlight);
        this.scene.add(this.flashlight.target);
    }

    updateFlashlight(camera) {
        if (!this.flashlight) return;
        this.flashlight.position.copy(camera.position);

        const targetPos = new THREE.Vector3();
        camera.getWorldDirection(targetPos);
        targetPos.add(camera.position);

        this.flashlight.target.position.copy(targetPos);
    }

    /**
     * Box 3 Solved Event — Flickers desk lamp point light for `durationSeconds` seconds.
     */
    flickerDeskLamp(durationSeconds = 3) {
        if (this.isFlickeringDeskLamp || !this.deskLamp) return;
        this.isFlickeringDeskLamp = true;

        const startTime = Date.now();
        const durationMs = durationSeconds * 1000;

        if (this.flickerInterval) {
            clearInterval(this.flickerInterval);
        }

        this.flickerInterval = setInterval(() => {
            const elapsed = Date.now() - startTime;
            if (elapsed >= durationMs) {
                clearInterval(this.flickerInterval);
                this.flickerInterval = null;
                this.deskLamp.intensity = this.deskLampDefaultIntensity;
                this.isFlickeringDeskLamp = false;
                return;
            }

            // Rapid strobe / flicker effect with randomized intensity
            const rand = Math.random();
            if (rand < 0.3) {
                this.deskLamp.intensity = 0.0;
            } else if (rand < 0.6) {
                this.deskLamp.intensity = this.deskLampDefaultIntensity * (0.2 + Math.random() * 0.4);
            } else {
                this.deskLamp.intensity = this.deskLampDefaultIntensity * (1.2 + Math.random() * 0.8);
            }
        }, 60);
    }
}
