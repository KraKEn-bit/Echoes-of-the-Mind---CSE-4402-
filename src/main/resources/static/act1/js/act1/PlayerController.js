/**
 * PlayerController.js
 * First-person movement controller with WASD, PointerLock mouse look,
 * and safe non-blocking collision detection for Echoes of the Mind — Act 1.
 */

import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js';

export class PlayerController {
    constructor(camera, domElement, colliders = []) {
        this.camera = camera;
        this.domElement = domElement;
        this.colliders = colliders;

        // Hardcode player initial spawn to clear center of room
        this.camera.position.set(0, 1.6, 0);

        this.moveSpeed = 3.5;
        this.playerRadius = 0.2;
        this.isLocked = false;

        this.moveForward = false;
        this.moveBackward = false;
        this.moveLeft = false;
        this.moveRight = false;

        this.pitch = 0;
        this.yaw = 0;

        this.setupControls();
    }

    setupControls() {
        this.domElement.addEventListener('click', () => {
            if (!this.isLocked) {
                this.domElement.requestPointerLock();
            }
        });

        document.addEventListener('pointerlockchange', () => {
            this.isLocked = (document.pointerLockElement === this.domElement);
        });

        document.addEventListener('mousemove', (e) => {
            if (!this.isLocked) return;

            const sensitivity = 0.002;
            this.yaw -= e.movementX * sensitivity;
            this.pitch -= e.movementY * sensitivity;

            // Clamp pitch to avoid gimbal flip
            const maxPitch = Math.PI / 2 - 0.05;
            this.pitch = Math.max(-maxPitch, Math.min(maxPitch, this.pitch));

            const euler = new THREE.Euler(0, 0, 0, 'YXZ');
            euler.x = this.pitch;
            euler.y = this.yaw;
            this.camera.quaternion.setFromEuler(euler);
        });

        window.addEventListener('keydown', (e) => {
            switch (e.code) {
                case 'KeyW': case 'ArrowUp': this.moveForward = true; break;
                case 'KeyS': case 'ArrowDown': this.moveBackward = true; break;
                case 'KeyA': case 'ArrowLeft': this.moveLeft = true; break;
                case 'KeyD': case 'ArrowRight': this.moveRight = true; break;
            }
        });

        window.addEventListener('keyup', (e) => {
            switch (e.code) {
                case 'KeyW': case 'ArrowUp': this.moveForward = false; break;
                case 'KeyS': case 'ArrowDown': this.moveBackward = false; break;
                case 'KeyA': case 'ArrowLeft': this.moveLeft = false; break;
                case 'KeyD': case 'ArrowRight': this.moveRight = false; break;
            }
        });
    }

    setColliders(colliders) {
        this.colliders = colliders || [];
    }

    update(deltaTime) {
        if (!this.isLocked) return;

        const moveVector = new THREE.Vector3();
        const forward = new THREE.Vector3();
        const right = new THREE.Vector3();

        this.camera.getWorldDirection(forward);
        forward.y = 0;
        forward.normalize();

        right.crossVectors(forward, new THREE.Vector3(0, 1, 0)).normalize();

        if (this.moveForward) moveVector.add(forward);
        if (this.moveBackward) moveVector.sub(forward);
        if (this.moveRight) moveVector.add(right);
        if (this.moveLeft) moveVector.sub(right);

        if (moveVector.lengthSq() > 0) {
            moveVector.normalize().multiplyScalar(this.moveSpeed * deltaTime);

            // WASD movement with non-locking collision checks
            const nextX = this.camera.position.x + moveVector.x;
            if (!this.checkCollision(nextX, this.camera.position.z)) {
                this.camera.position.x = nextX;
            }

            const nextZ = this.camera.position.z + moveVector.z;
            if (!this.checkCollision(this.camera.position.x, nextZ)) {
                this.camera.position.z = nextZ;
            }
        }

        // Room boundaries [-5.5, 5.5]
        this.camera.position.x = Math.max(-5.5, Math.min(5.5, this.camera.position.x));
        this.camera.position.z = Math.max(-5.5, Math.min(5.5, this.camera.position.z));
        this.camera.position.y = 1.6; // Keep eye level fixed at 1.6m
    }

    checkCollision(x, z) {
        // If no colliders exist or player is in room center, skip collision check
        if (!this.colliders || this.colliders.length === 0) return false;

        const playerBox = new THREE.Box3(
            new THREE.Vector3(x - this.playerRadius, 0.4, z - this.playerRadius),
            new THREE.Vector3(x + this.playerRadius, 1.8, z + this.playerRadius)
        );

        for (const collider of this.colliders) {
            if (collider && collider.intersectsBox && collider.intersectsBox(playerBox)) {
                return true;
            }
        }
        return false;
    }
}
