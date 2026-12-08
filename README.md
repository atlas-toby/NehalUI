# NehalUI

Tactile, physics-driven UI primitives and interactive components for Jetpack Compose on Android (minSdk 24, Kotlin 2.x, AGSL RuntimeShader enhanced on Android 13+).

## Architecture

NehalUI uses a two-layer modular architecture so you can either depend on the library via Gradle or copy individual component files straight into your codebase (`registry/components.json`).

- `:core-motion` — `MotionTokens`, `MotionPersonality` (`Snappy`, `Playful`, `Calm`, `Crisp`), `NehalEasings` (`SnapWave`, `EmphasizedOut`, `TactileSettle`, `CrispIn`), `TactilePhysics`, automatic `ANIMATOR_DURATION_SCALE` reduced-motion detection, and low-level `tactilePress` / `magneticPull` modifiers.
- `:haptics` — Permission-free `NehalHapticEngine` with `Subtle`, `Crisp`, `Heavy`, and `Off` profiles mapped to Android 11/14 semantic haptic constants with API 24 fallbacks.
- `:components` — High-contrast monochrome studio theme (`NehalTheme`), AGSL domain-warped FBM misty-ink theme transition (`NehalThemeTransitionContainer` + `NehalThemeToggle`), and tactile components:
  - `LiquidToggle` — Press-stretch, rubber-band drag, velocity fling, and AGSL metaball SDF bridge (Canvas bezier fallback on API 24–32).
  - `MagneticSegmentPicker` — Continuous scrub/drag indicator pill, velocity-coupled squash-and-stretch, detent haptics, and magnetic label tracking.
- `:app` — Interactive Showcase & **The Bench** live physics playground with real-time Kotlin code generation and clipboard export.

## Quick Start

```kotlin
var enabled by remember { mutableStateOf(true) }

NehalTheme {
    LiquidToggle(
        checked = enabled,
        onCheckedChange = { enabled = it }
    )
}
```

## Roadmap (v0.1 Milestone)

- [x] Multi-module architecture (`:core-motion`, `:haptics`, `:components`, `:app`)
- [x] AGSL Misty-Ink Theme Transition + Sun/Moon Toggle
- [x] `LiquidToggle`
- [x] `MagneticSegmentPicker`
- [ ] `ElasticSloshSlider`
- [ ] `TactileCardStack`
- [ ] `RadialActionMenu`
- [ ] `HoldConfirmButton`
- [ ] `:benchmark` Macrobenchmark & Baseline Profile module

## License

MIT License — see [LICENSE](LICENSE).
