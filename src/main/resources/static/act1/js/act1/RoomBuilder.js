/**
 * RoomBuilder.js
 * Builds room environment, loads .obj + .mtl models via MTLLoader,
 * with explicit hardcoded scale (0.005) and position values for Echoes of the Mind — Act 1.
 */

import * as THREE from 'https://cdn.jsdelivr.net/npm/three@0.160.0/build/three.module.js';
import { OBJLoader } from 'https://cdn.jsdelivr.net/npm/three@0.160.0/examples/jsm/loaders/OBJLoader.js';
import { MTLLoader } from 'https://cdn.jsdelivr.net/npm/three@0.160.0/examples/jsm/loaders/MTLLoader.js';

export class RoomBuilder {
    constructor(scene) {
        this.scene = scene;
        this.boxes = [];
        this.colliders = [];

        this.buildRoom();
        this.loadFurnitureModels();
        this.buildPuzzleBoxes();
    }

    buildRoom() {
        // Floor
        const floorGeo = new THREE.PlaneGeometry(12, 12);
        const floorMat = new THREE.MeshStandardMaterial({ color: 0x2c241c, roughness: 0.8 });
        const floor = new THREE.Mesh(floorGeo, floorMat);
        floor.rotation.x = -Math.PI / 2;
        floor.receiveShadow = true;
        this.scene.add(floor);

        // Walls
        const wallMat = new THREE.MeshStandardMaterial({ color: 0x3a322c, roughness: 0.9 });
        
        // Back wall
        const backWall = new THREE.Mesh(new THREE.PlaneGeometry(12, 4), wallMat);
        backWall.position.set(0, 2, -6);
        backWall.receiveShadow = true;
        this.scene.add(backWall);

        // Left wall
        const leftWall = new THREE.Mesh(new THREE.PlaneGeometry(12, 4), wallMat);
        leftWall.position.set(-6, 2, 0);
        leftWall.rotation.y = Math.PI / 2;
        leftWall.receiveShadow = true;
        this.scene.add(leftWall);

        // Right wall
        const rightWall = new THREE.Mesh(new THREE.PlaneGeometry(12, 4), wallMat);
        rightWall.position.set(6, 2, 0);
        rightWall.rotation.y = -Math.PI / 2;
        rightWall.receiveShadow = true;
        this.scene.add(rightWall);

        // Front wall
        const frontWall = new THREE.Mesh(new THREE.PlaneGeometry(12, 4), wallMat);
        frontWall.position.set(0, 2, 6);
        frontWall.rotation.y = Math.PI;
        frontWall.receiveShadow = true;
        this.scene.add(frontWall);

        // Ceiling
        const ceilingMat = new THREE.MeshStandardMaterial({ color: 0x1a1614 });
        const ceiling = new THREE.Mesh(new THREE.PlaneGeometry(12, 12), ceilingMat);
        ceiling.position.y = 4;
        ceiling.rotation.x = Math.PI / 2;
        this.scene.add(ceiling);
    }

    loadFurnitureModels() {
        const basePath = '/Assets/Act-1/';

        // EXPLICIT HARDCODED SCALES AND POSITIONS
        const modelsToLoad = [
            {
                name: 'Wooden Bed',
                mtl: basePath + 'Wooden_Bed.mtl',
                obj: basePath + 'Wooden_Bed.obj',
                transform: { position: [-2.5, 0, -2.5], rotation: [0, Math.PI / 2, 0], scale: [0.005, 0.005, 0.005] }
            },
            {
                name: 'Wooden Bookshelf',
                mtl: basePath + 'Wooden_Bookshelf.mtl',
                obj: basePath + 'Wooden_Bookshelf.obj',
                transform: { position: [3.0, 0, -1.0], rotation: [0, -Math.PI / 2, 0], scale: [0.005, 0.005, 0.005] }
            },
            {
                name: 'Office Sofa',
                mtl: basePath + 'Office_Sofa.mtl',
                obj: basePath + 'Office_Sofa.obj',
                transform: { position: [1.5, 0, 2.5], rotation: [0, Math.PI, 0], scale: [0.005, 0.005, 0.005] }
            },
            {
                name: 'Wooden Door',
                mtl: basePath + 'Wooden_Door.mtl',
                obj: basePath + 'Wooden_Door.obj',
                transform: { position: [0, 0, 4.0], rotation: [0, 0, 0], scale: [0.005, 0.005, 0.005] }
            },
            {
                name: 'Medieval Chandelier',
                mtl: basePath + 'Medieval_Chandelier.mtl',
                obj: basePath + 'Medieval_Chandelier.obj',
                transform: { position: [0, 2.8, 0], rotation: [0, 0, 0], scale: [0.005, 0.005, 0.005] }
            },
            {
                name: 'Chest Box',
                mtl: basePath + 'Chest-box.mtl',
                obj: basePath + 'Chest-box.obj',
                transform: { position: [-3.0, 0, 1.5], rotation: [0, Math.PI / 4, 0], scale: [0.005, 0.005, 0.005] }
            }
        ];

        modelsToLoad.forEach(m => {
            this.loadModelWithMTL(m.mtl, m.obj, m.transform);
        });
    }

    loadModelWithMTL(mtlPath, objPath, transform) {
        const mtlLoader = new MTLLoader();
        const mtlFilename = mtlPath.split('/').pop();
        const mtlDir = mtlPath.substring(0, mtlPath.lastIndexOf('/') + 1);

        mtlLoader.setPath(mtlDir);
        mtlLoader.load(mtlFilename, (materials) => {
            materials.preload();

            const objLoader = new OBJLoader();
            const objFilename = objPath.split('/').pop();
            const objDir = objPath.substring(0, objPath.lastIndexOf('/') + 1);

            objLoader.setMaterials(materials);
            objLoader.setPath(objDir);
            objLoader.load(objFilename, (object) => {
                object.traverse((child) => {
                    if (child.isMesh) {
                        child.castShadow = true;
                        child.receiveShadow = true;
                        if (child.material) {
                            if (Array.isArray(child.material)) {
                                child.material.forEach(mat => {
                                    mat.side = THREE.DoubleSide;
                                });
                            } else {
                                child.material.side = THREE.DoubleSide;
                            }
                        }
                    }
                });

                if (transform.position) object.position.set(...transform.position);
                if (transform.rotation) object.rotation.set(...transform.rotation);
                if (transform.scale) object.scale.set(...transform.scale);

                this.scene.add(object);
            }, undefined, (err) => {
                console.warn(`OBJ load warning for ${objPath}:`, err);
            });
        }, undefined, (err) => {
            console.warn(`MTL load warning for ${mtlPath}, attempting raw OBJ fallback:`, err);
            const objLoader = new OBJLoader();
            const objFilename = objPath.split('/').pop();
            const objDir = objPath.substring(0, objPath.lastIndexOf('/') + 1);

            objLoader.setPath(objDir);
            objLoader.load(objFilename, (object) => {
                object.traverse((child) => {
                    if (child.isMesh) {
                        child.castShadow = true;
                        child.receiveShadow = true;
                    }
                });

                if (transform.position) object.position.set(...transform.position);
                if (transform.rotation) object.rotation.set(...transform.rotation);
                if (transform.scale) object.scale.set(...transform.scale);

                this.scene.add(object);
            });
        });
    }

    buildPuzzleBoxes() {
        // DARK NON-EMISSIVE MATERIAL FOR ALL PUZZLE BOXES (emissive: 0x000000)
        const createDarkBoxMaterial = (baseColor = 0x4a3b30) => {
            return new THREE.MeshStandardMaterial({
                color: baseColor,
                roughness: 0.7,
                metalness: 0.1,
                emissive: 0x000000, // Explicitly non-emissive (no yellow glow)
                emissiveIntensity: 0.0
            });
        };

        const boxGeo = new THREE.BoxGeometry(0.4, 0.3, 0.3);

        const boxConfigs = [
            { id: 1, name: 'Desk Box', pos: [-2.5, 0.95, -1.8], color: 0x4a3b30, hint: 'Inspect Desk Box' },
            { id: 2, name: 'Clock Box', pos: [2.2, 1.1, -5.5], color: 0x3d3028, hint: 'Examine Clock Box' },
            { id: 3, name: 'Bookshelf Box', pos: [5.2, 1.3, -1.2], color: 0x544135, hint: 'Inspect Bookshelf Box' },
            { id: 4, name: 'Projector Box', pos: [-5.0, 1.0, 1.5], color: 0x362c26, hint: 'Inspect Projector Box' },
            { id: 5, name: 'Sofa Box 1', pos: [1.8, 0.45, 3.5], color: 0x47392e, hint: 'Inspect Sofa Box 1' },
            { id: 6, name: 'Sofa Box 2', pos: [2.5, 0.45, 3.8], color: 0x403227, hint: 'Inspect Sofa Box 2' }
        ];

        boxConfigs.forEach(cfg => {
            const mat = createDarkBoxMaterial(cfg.color);
            const mesh = new THREE.Mesh(boxGeo, mat);
            mesh.position.set(...cfg.pos);
            mesh.castShadow = true;
            mesh.receiveShadow = true;

            mesh.userData = {
                boxId: cfg.id,
                name: cfg.name,
                hint: cfg.hint,
                restPosition: mesh.position.clone()
            };

            this.scene.add(mesh);
            this.boxes.push(mesh);
        });
    }

    getBoxes() {
        return this.boxes;
    }

    getColliders() {
        return this.colliders;
    }
}
