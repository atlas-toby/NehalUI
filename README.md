# NehalUI

Tactile, physics-driven UI primitives and interactive components for Jetpack Compose on Android (minSdk 24, Kotlin 2.x, AGSL RuntimeShader enhanced on Android 13+).

## Architecture

NehalUI uses a two-layer modular architecture so you can either depend on the library via Gradle or copy individual component files straight into your codebase (`registry/components.json`).

- `:core-motion` — `MotionTokens`, `MotionPersonality` (`Snappy`, `Playful`, `Calm`, `Crisp`), `NehalEasings` (`SnapWave`, `EmphasizedOut`, `TactileSettle`, `CrispIn`), `TactilePhysics`, automatic `ANIMATOR_DURATION_SCALE` reduced-motion detection, and low-level `tactilePress` / `magneticPull` modifiers.
- `:haptics` — Permission-free `NehalHapticEngine` with `Subtle`, `Crisp`, `Heavy`, and `Off` profiles mapped to Android 11/14 semantic haptic constants with API 24 fallbacks.
- `:components` — High-contrast monochrome studio theme (`NehalTheme`), AGSL domain-warped FBM misty-ink theme transition (`NehalThemeTransitionContainer` + `NehalThemeToggle`), and 8 tactile components:
  - `LiquidToggle` — Press-stretch, rubber-band drag, velocity fling, and AGSL metaball SDF bridge (Canvas bezier fallback on API 24–32).
  - `MagneticSegmentPicker` — Continuous scrub/drag indicator pill, velocity-coupled squash-and-stretch, detent haptics, and magnetic label tracking.
  - `VoiceNote` — Hold-to-record expanding pill with live 28-bar waveform, slide-left-to-cancel physics, and inline scrubbable playback clip.
  - `RollingCounter` — Odometer digit wheel with per-column stagger, hold-to-repeat steppers, vertical scrub gesture, and dynamic motion blur.
  - `LabelInput` — Outlined text field with animated bidirectional top-border cutout, per-character wave label lift, and password reveal toggle.
  - `SlideToConfirm` — High-friction slide capsule with trailing wash pill, threshold takeover, and full-width confirmation sweep.
  - `MorphSearchBar` — Single-object spring morph from magnetic circular icon button to inline search pill.
  - `GooeyCreateMenu` — Liquid-morphing `+ Create` pill expanding into a staggered 4-row action menu.
- `:app` — Interactive Showcase & **The Bench** live physics playground with real-time Kotlin code generation and clipboard export.

## License

MIT License — see [LICENSE](LICENSE).
