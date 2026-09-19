# Echoes of the Mind — CSE 4402

**Echoes of the Mind** is a first-person horror puzzle game developed as a **CSE 4402 (Visual Laboratory)** team project. The player moves through **four connected acts** in one session: solve clues in a locked bedroom, survive the living room, infiltrate a storehouse for photographic fixer, and develop a reel in a darkroom where the truth—and something hunting them—finally surfaces.

---

## Project objectives

| Goal | What we delivered |
|------|-------------------|
| Playable 3D first-person experience | JavaFX 3D rooms, FPS camera, collision, flashlight lighting |
| Story-driven progression | Four acts with fades, scripted audio, and environmental horror |
| Puzzle / gating logic | Act 1 clue chain; Act 2 exploration + padlock; Act 3 survival; Act 4 linear beat |
| Custom tech (no Unity/Unreal) | Own OBJ pipeline, game loop, interaction raycasts, act orchestration |
| Full run from menu to ending | `GameSession` chains Act 1 → 2 → 3 → 4; Act 4 ending offers replay from Act 1 |

---

## Story breakdown (short)

**Premise:** You are trapped in a house that “remembers” through photographs, clocks frozen at **3:15**, and a damaged film reel. The darkroom log says fixer is almost gone—you must reach the **storehouse** for one last bottle before the images blank out. The house and the reel are not separate; what you develop develops *you*.

### Act 1 — The Bedroom

- You wake in near-total dark with a flashlight.
- A **desk note** mentions fixer running out and a spare in the **storehouse**.
- **Six clue boxes** (same 3D prop, different puzzle IDs) form a **strict chain**: photograph time **3:15** → combination **315** → iron key → library chest → film slice → reel → brass key + dial **428** → two sofa chests.
- Horror beats trigger on specific unlocks (chandelier flicker, chair turn, projector flash)—queued so scares play **after** you close the clue panel.
- Completing the chain reveals the **living room key** is still ahead; **E** at the door starts the transition to Act 2.

### Act 2 — The Living Room

- You enter a colder, larger space from the bedroom door (door slam, ambience shift).
- Explore **radio clips**, a **wall clock** (again tied to **3:15**), **table lamps**, and a **padlocked chest** (combination **315** after room beats complete).
- Chest reward: **storehouse key**. Far door opens the path to Act 3 after a chase/audio buildup (footsteps, whispers, entity pass scare on radio completion).
- Narrative bridge: the house keeps repeating the same minute; the storehouse door is the next threshold.

### Act 3 — The Storehouse

- Entry: door **slams** behind you; brief torch light reveals the space and something **standing ahead**.
- Torch **dies** (flicker + darkness); exploration uses **glowsticks** (**Q** to throw) for short-lived light.
- Objective: find and take the **fixer bottle**, then return to the **entrance** while an **entity stalks** in the dark.
- Failure: entity **capture** → game over → **R** retries the full entry beat.
- Success: escape fade → Act 4.

### Act 4 — The Darkroom

- You burst back into a **safelight darkroom** (red ambient, projector desk, chemical flasks, photo frame).
- Gameplay is a **scripted phase machine**: pour fixer → watch **film reel** (four projected frames with captions linking family photo, 3:15, storehouse trauma, and the entity) → examine photo → distortion + reverse whisper → **blackout** (flicker, silence) → **jumpscare** → slow **finale text crawl**.
- **R** on the ending card restarts from **Act 1** (full loop).

Finale lines (in-game): *“You developed the truth. It was never in the tray…”* — see `Act4Constants` / `Act4FinaleOverlay`.

---

## Engine, framework, and tools

We do **not** use Unity, Unreal, or Godot.

| Layer | Choice | Role |
|-------|--------|------|
| **Language** | Java 21 | Game logic, tooling, Maven build |
| **Build** | Maven 3.9+ | Compile, JavaFX run, dev profiles |
| **“Engine”** | **JavaFX 3D** (OpenJFX 21) | Scene graph, `PerspectiveCamera`, meshes, lights, 2D HUD stacked on `SubScene` |
| **Audio** | JavaFX Media | SFX, loops, stingers (`SfxPlayer`, `AmbientAudio`) |
| **Assets** | Wavefront OBJ/MTL + PNG/JPG textures | Loaded at runtime from `Assets/` |
| **IDE / VCS** | Cursor / IntelliJ, Git, GitHub | Development and submission |

JavaFX is a **UI toolkit with 3D support**, not a game engine: we implemented our own loop, collision, interaction, and act switching.

---

## How we implemented it

### Runtime architecture

```
App.java
  └── GameSession
        ├── StackPane: SubScene (3D) + HudOverlay + ScreenFadeOverlay
        ├── CameraManager, InputHandler, PointLight (flashlight)
        └── Per act:
              *WorldBuilder     — geometry, props, colliders, act lights
              *InteractionController — E key, rays, puzzle/phase state
              *GameLoop         — AnimationTimer: input → update → HUD/audio
```

- **`GameSession`** — Only component that knows the whole game; fades, stops audio, swaps world root, rebinds loop.
- **`ActNConstants`** — Tuning per act (room size, light colours, timings, copy for HUD).
- **Dev apps** — `Act2DevApp`, `Act3DevApp`, `Act4DevApp` + Maven profiles skip earlier acts for testing.

### 3D world

- **`ObjLoader` / `MtlLoader`** — Parse OBJ/MTL, build `TriangleMesh` + `PhongMaterial`, re-centre props on the floor.
- **Placement** — `Translate`, `Rotate`, `Scale` on `Group` / `MeshView`; face limits (`MAX_OBJ_FACES`) to avoid FPS drops on heavy meshes.
- **Collision** — Axis-aligned **`CollisionBounds`**; camera movement clamped before accepting a step.
- **Lighting** — `AmbientLight` (very low) + player **`PointLight`**; act-specific lights (chandelier, lamps, safelight, projector, glowsticks).

### Input and camera

- **`InputHandler`** — Key state, **E** / **R** / lock digits; mouse capture via **`Robot`** warp (FPS look).
- **`CameraManager`** — Yaw/pitch rig, 180° X fix for JavaFX camera convention, room bounds, optional shake.

### Interaction and puzzles

- **Ray–AABB** from camera forward (`MAX_INTERACT_DISTANCE` ~2.5 m) picks notes, doors, boxes.
- **Act 1:** `ClueId` enum + **`PuzzleProgress`** (inspected / solved / keys); three outcomes — examine, combination UI, full open with **`InteractableBox`** inspect animation.
- **Act 2+:** Separate controllers (chest padlock, lamps, storehouse door, fixer pickup, entity stalker, Act 4 phase enum).

### Presentation (2D on 3D)

- **`HudOverlay`** — Hints, note panels, vignette/grain, game over, Act 4 finale.
- **`CombinationLockPanel`** — Rotary/dial entry.
- **`ScreenFadeOverlay`** — Act transitions and Act 4 blackout beats.
- **`Timeline` / `AnimationTimer`** — Light flicker, chair rotation, projector frames, finale text reveals.

### Audio

- Paths under `Assets/Act-N/` (and shared Act 1 / Act 2 SFX where referenced).
- Layered stingers, slow-mo stretches for whispers, ambient ducking on transitions.

---

## Features (submission checklist)

- [x] First-person movement and mouse look  
- [x] Flashlight and room/atmosphere lighting  
- [x] Interactable objects (E) with distance checks  
- [x] Multi-step puzzle chain (Act 1)  
- [x] Combination / padlock UIs  
- [x] Four distinct levels with transitions  
- [x] Horror scripting (audio + light + animation)  
- [x] Act 3 enemy stalk + fail/retry  
- [x] Act 4 cinematic reel + ending + replay  
- [x] Maven dev profiles for per-act testing  

---

## Limitations and challenges

| Area | Issue | What we did |
|------|--------|-------------|
| **GitHub / assets** | `Assets/Act-2/` is ~**480 MB** (one OBJ ~140 MB > GitHub 100 MB limit) | Act 2 **gitignored**; teammates copy folder manually; Acts 2–4 audio/models live there |
| **Performance** | Some OBJs are extremely high poly | Face caps in loader; substitute `Office_Box` where a mesh was too heavy (e.g. library chest) |
| **Not a game engine** | No built-in physics, navmesh, or editor | Manual colliders, scripted entity movement, hand-placed props in `*WorldBuilder` |
| **JavaFX 3D** | Less tooling than Unity; inverted camera quirks | Documented camera rig; matte materials to reduce specular blowout in torch light |
| **Platform** | JavaFX native libs are **classifier-specific** (`win`, etc.) | Primary target **Windows**; other OS need matching JavaFX platform JARs |
| **Distribution** | Players need **JDK 21** for dev build | Optional local itch bundle (not in repo): zip + `Play.bat` + JavaFX module path |
| **Repo history** | Early **Spring Boot / web** prototype files remain under `src/main/resources/static/` | **Not used** by `mvn javafx:run`; current game is JavaFX-only via `App` → `GameSession` |
| **Scope** | Single-player, local, no save slots | Act 4 **R** restarts Act 1; no mid-game save |

---

## Requirements

- **JDK 21** (`java`, `javac` on PATH)
- **Maven 3.9+**
- **`Assets/`** at project root (see below)

Run from the directory that contains `pom.xml`.

---

## Run the full game

```bash
mvn javafx:run
```

PowerShell:

```powershell
mvn javafx:run
```

## Dev profiles (single act)

| Act | Command |
|-----|---------|
| Act 2 — Living room | `mvn javafx:run -Pact2-dev` |
| Act 3 — Storehouse | `mvn javafx:run -Pact3-dev` |
| Act 4 — Darkroom | `mvn javafx:run -Pact4-dev` |

---

## Controls

| Input | Action |
|-------|--------|
| **WASD** | Move |
| **Mouse** | Look (click view to capture; **Esc** to release) |
| **E** | Interact |
| **Q** | Throw glowstick (Act 3, when enabled) |
| **0–9**, **Enter**, **Backspace** | Lock / dial UI |
| **R** | Retry (Act 3 game over / Act 4 finale) |

---

## Act 1 puzzle order (reference)

Desk note → Box 1 (photo **3:15**) → Box 2 (**315**) → Box 3 (iron key) → Box 4 (film slice → reel) → Box 5 (brass key) → Box 6 (**428**) → leave bedroom.

Logic: `PuzzleProgress`, `ClueId`, `InteractionController`.

---

## Project layout

```
src/main/java/com/echoesofthemind/
  App.java                    Full-game entry
  GameConstants.java          Act 1 tuning
  Act2Constants … Act4Constants
  core/                       GameSession, GameLoop, Act*GameLoop
  world/                      WorldBuilder, Act*WorldBuilder, InteractableBox, collision
  interaction/                Act interaction + phase machines
  puzzle/                     ClueId, PuzzleProgress (Act 1)
  camera/                     CameraManager
  input/                      InputHandler
  audio/                      SfxPlayer, AmbientAudio, Act*Sfx
  ui/                         HUD, locks, fades, Act 4 finale
  assets/                     ObjLoader, MtlLoader
  dev/act2|act3|act4/         Dev entry points

Assets/
  Act-1/  Act-3/  Act-4/      In GitHub repository
  Act-2/                      Local / team share only (gitignored)
```

---

## Assets and cloning

Runtime paths are **`Assets/...`** relative to the working directory.

| Folder | On GitHub | Required for |
|--------|-----------|--------------|
| `Act-1/` | Yes | Act 1 + shared audio |
| `Act-2/` | **No** | Acts 2–4 models and most Act 2 SFX |
| `Act-3/` | Yes | Act 3 |
| `Act-4/` | Yes | Act 4 |

**After `git clone`:** copy the team’s **`Assets/Act-2/`** into the repo root. Without it, later acts break or miss audio/models.

---

## Repository

https://github.com/KraKEn-bit/Echoes-of-the-Mind---CSE-4402-

---

## Course and deliverables

- **Course:** CSE 4402 — Visual Laboratory  
- **Deliverables:** playable build, GitHub source, presentation video (demo + implementation + team contributions)  
- **Contributions:** see course presentation / report for per-member breakdown  

---

## Optional distribution (not in this repo)

A **local-only** Windows zip for [itch.io](https://itch.io) can be built outside Git (`itch-local/` — do not commit). Requires Java 21 on the player’s machine unless a bundled JRE build is produced separately.
