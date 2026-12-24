# FlashGuesture // Gesture Flashlight & Sensor Lab (v1.0)

A precision-crafted **Native Android (Kotlin + Jetpack Compose)** flashlight application designed as a hands-on engineering playground for learning **sensor fusion, real-time audio DSP (FFT), haptics, foreground services, and high-craft procedural motion UI**.

---

## Design Language

FlashGuesture blends three iconic real-world industrial & mobile UI designs:
- **Apple iOS 18 Dynamic Flashlight Beam** — spatial 2D touch manipulation directly on the beam canvas (`↕` intensity/brightness, `↔` beam cone spread from `18° SPOT` to `120° FLOOD`, tap emitter to ignite/kill).
- **Teenage Engineering (OP-1 Field / TP-7)** — matte obsidian canvas (`#060608`), anodized dark aluminum bezels, 60-tick rotary detent dial, safety orange (`#FF5C1A`) armed LEDs, and mechanical haptic feedback (`VibrationEffect.Composition`).
- **Nothing OS** — illuminated dot-matrix background grid that lights up radially inside the volumetric cone, crisp monospace telemetry readouts, and hardware patch-bay mode toggles.

---

## 18 Real Gesture Triggers (5 Sensor Subsystems)

| Subsystem | # | Gesture | Sensor / Algorithm | Default Action |
|---|---|---|---|---|
| **Motion & IMU** | 1 | Moto Double-Chop | Lateral X-accel + gyro sign reversal | Toggle Torch |
| | 2 | Rapid Double-Shake | High-pass gravity removal + peak counter | Toggle Torch |
| | 3 | Triple-Shake SOS | 3 high-energy bursts in 1.2 s | Emergency Morse SOS |
| | 4 | Back Double-Knock | Z-axis jerk derivative (`da_z/dt`) | Quick Flash Pulse |
| | 5 | Drop & Catch Pulse | Brief low-G free fall → catch spike | Max Turbo Flare |
| **Gyroscope** | 6 | Wrist Twist Toggle | Alternating `ω_y` angular velocity flip | Toggle Torch |
| | 7 | Rotary Dimmer Dial | Continuous slow `ω_y` integration + detents | Smooth Dimmer |
| | 8 | Sky Pitch Flick | Fast `ω_x` pitch flick up / down | Turbo / Night Dim |
| | 9 | Barrel Roll Strobe | Leaky-integrated roll angle (`∫ω_y dt > 260°`) | Toggle Strobe |
| **Acoustic DSP** | 10 | Double-Clap | Adaptive EMA noise floor + crest factor | Toggle Torch |
| | 11 | Triple-Clap Turbo | 3 sharp acoustic transients in 1.28 s | Max Turbo |
| | 12 | Crisp Finger Snap | 512-pt Cooley-Tukey FFT (`2.2–6.5 kHz` ratio) | Quick Flash Pulse |
| | 13 | Sustained Whistle | Narrowband FFT tonal peak (`1.1–3.2 kHz`) | Toggle Torch |
| | 14 | Loud Shout / Cue | Sustained RMS burst above room baseline | Toggle Strobe |
| **Proximity & Lux** | 15 | Flip Face-Down Kill | Gravity `a_z < -7.6 m/s²` with 360 ms dwell | Force Off |
| | 16 | IR Proximity Wave | 2× `NEAR → FAR` transitions in 1.3 s | Toggle Torch |
| | 17 | Dark Room Pick-Up | 3-sensor fusion (`Lux < 10 ∧ FAR ∧ tilt`) | Night Dim (20%) |
| **Hardware** | 18 | Volume Double-Tap | Dual hardware volume key down in 360 ms | Toggle Torch |

> **Pocket Guard Fusion:** Automatically suppresses accidental IMU/acoustic triggers when `PROXIMITY = NEAR` and `AMBIENT_LUX < 5`, logging the exact rejection reason inside **X-Ray Lab**.

---

## Core Screens

1. **Beam Stage (`01`)** — Fullscreen volumetric beam canvas with illuminated dot-matrix grid, 48 drifting caustic dust motes lit *only* inside the beam cone, Fresnel arcs, 60-tick rotary dial, shockwave rings, warmth slider (`5600K ↔ 2700K`), strobe frequency slider (`1–20 Hz`), and 7 lighting modes (`SOLID`, `STROBE`, `SOS`, `BREATH`, `CANDLE`, `BEACON`, `ALERT`).
2. **Gesture Studio (`02`)** — Filterable bento grid of all **18 gestures**, each featuring its own custom live animated Jetpack Compose `Canvas` micro-illustration, live confidence meter, trigger counter, sensitivity calibration slider, action remapper, **Test Fire** button, and an **"Under the Hood" Learning Sheet** explaining the exact math pipeline.
3. **X-Ray Lab (`03`)** — Real-time rolling oscilloscope for **Accel / Gyro / Audio**, a **32-band 512-point FFT spectrum analyzer**, draggable threshold line, live proximity/lux/crest-factor/jerk readouts, and an explanatory **Signal Decision Log**.
4. **Screen Softbox (`04`)** — Edge-to-edge OLED studio fill light with 6 calibrated color gels (`Daylight 5600K`, `Tungsten 2700K`, `Night Red 660nm`, `Cyber Amber`, `Cyan Studio`, `Emerald Calm`) and automatic display brightness override.

---

## Extra Android Integrations

- **Android 13+ Variable Torch Brightness** (`CameraManager.turnOnTorchWithStrengthLevel`) with graceful binary fallback.
- **Quick Settings Tile** (`LumenTileService`) to toggle FlashGuesture directly from the notification shade.
- **Foreground Gesture Service** (`LumenGestureService`) for continuous screen-off listening with pause/toggle actions.

---

## Build Locally

```bash
./gradlew assembleDebug
```

Debug APK outputs to `app/build/outputs/apk/debug/app-debug.apk`.
Every push to `main` also triggers **GitHub Actions** to build and upload the latest APK artifact automatically.
