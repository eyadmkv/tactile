<p align="center"> <img src="docs/assets/icon.png" width="112" alt="Tactile icon" /> </p>
<h1 align="center">Tactile</h1>
<p align="center"> <b>Native-feeling motion. Tactile interactions. One Compose dependency.</b><br/> Apple-calibrated springs, semantic haptics and tactile gestures for Jetpack Compose. </p>
<p align="center"> <a href="https://jitpack.io/#eyadmkv/tactile"><img alt="JitPack" src="https://jitpack.io/v/eyadmkv/tactile.svg" /></a> <img alt="License" src="https://img.shields.io/badge/license-Apache--2.0-blue" /> <img alt="minSdk" src="https://img.shields.io/badge/minSdk-24-green" /> <img alt="Status" src="https://img.shields.io/badge/status-pre--1.0-orange" /> </p>

Status: pre-1.0. The API may change between minor versions until 1.0. Haptics have not been verified on every device. See Compatibility and docs/DEVICE_RESULTS.md.

## Why Tactile

Compose already ships a good spring solver. What it doesn't give you is Apple's spring vocabulary, a consistent haptic API that degrades gracefully, and the gestures you keep rebuilding by hand.

Tactile adds:

- **Springs with real numbers.** Presets and factories built on Apple's response / dampingFraction and duration / bounce models, mapped exactly onto Compose's stiffness and dampingRatio.
- **Semantic haptics.** Selection, Tick, Impact, Success, Warning and Error, built on the platform performHapticFeedback path: no VIBRATE permission, the system haptics setting is honored, and each event has a documented fallback chain.
- **Interaction modifiers.** Press scale, tactile click, spring offset, drag with spring-back, swipe to dismiss and an iOS-style rubber-band overscroll.
- **Accessibility built in.** Reduce-motion support, semantics preserved, custom accessibility actions for gestures, and a global haptics switch.

This is a focused interaction toolkit. It is not a widget set; see Non-goals.

## Previews

Rendered from the components in this repository on the JVM, so they show layout and the shape of the motion, not how it feels.

| Press | Drag |
| --- | --- |
| ![Press and release](docs/assets/previews/clips/press.gif) | ![Drag and settle](docs/assets/previews/clips/drag.gif) |
| **Swipe to dismiss** | **Overscroll** |
| ![Swipe past the threshold](docs/assets/previews/clips/swipe.gif) | ![Pull past the top](docs/assets/previews/clips/overscroll.gif) |

Still frames of every state live in `docs/assets/previews/stills`. Regenerate both with `bash scripts/render-previews.sh`.

## Installation

1. Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

2. Add the dependency to your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.eyadmkv:tactile:v0.1.0")
}
```

No `v0.1.0` tag has been published yet, so this coordinate will not resolve until that tag exists.
To try the current branch before the first release, use
`implementation("com.github.eyadmkv:tactile:main-SNAPSHOT")`. See the
[installation guide](https://eyadmkv.github.io/tactile/installation.html) for the repository block
and snapshot details.

Requirements: minSdk 24, Jetpack Compose (foundation, ui, animation). No Material dependency, no other transitive dependencies.

## Quick start

One modifier is enough to feel the difference:

```kotlin
import com.eyadmkv.tactile.tactileClickable

Box(
    Modifier
        .size(120.dp)
        .tactileClickable(onClick = { /* action */ })
) { /* content */ }
```

That gives you a press-scale on a Snappy spring, a light impact haptic, and standard Compose click semantics.

Wrap the app once so the system motion setting and your haptics policy apply everywhere:

```kotlin
import com.eyadmkv.tactile.TactileRoot

setContent {
    TactileRoot {
        App()
    }
}
```

`TactileRoot` reads the system reduce-motion setting and provides one haptics instance for the tree. Without it the components still work, but springs animate even when the user asked for less motion.

## Motion

### Spring presets

All Apple-derived presets use response = 0.5 s unless noted. Stiffness is (2π / response)² and damping ratio is the preset's ζ.

| Preset | Response | Damping ratio (ζ) | Stiffness | Feel |
| --- | --- | --- | --- | --- |
| Smooth | 0.50 s | 1.00 | 157.9 | No overshoot, general transitions |
| Snappy | 0.50 s | 0.85 | 157.9 | Fast, controlled, tiny overshoot |
| Bouncy | 0.50 s | 0.70 | 157.9 | Noticeable overshoot |
| Interactive | 0.15 s | 0.86 | 1754.6 | Tracks a finger, short and responsive |
| Soft | 0.80 s | 1.00 | 61.7 | Gentle, restrained (Tactile's own preset) |
| Elastic | 0.55 s | 0.45 | 130.5 | Exaggerated overshoot (Tactile's own preset) |

Soft and Elastic are Tactile's own additions, not Apple presets. Soft is the same damping as Smooth with 2.5x less stiffness, so it lands rather than arrives. Elastic overshoots by about 20%, past the point Apple warns about, which is why it is never a default. See docs/MOTION.md.

### Using a spring

```kotlin
import com.eyadmkv.tactile.TactileSpring

val spring = TactileSpring.Bouncy

val scale by animateFloatAsState(
    targetValue = if (pressed) 0.94f else 1f,
    animationSpec = spring.spec(),
    label = "scale",
)
```

### Custom springs

```kotlin
// SwiftUI style: spring(response:dampingFraction:)
val a = TactileSpring.of(response = 0.35, damping = 0.8)

// iOS 17 style: Spring(duration:bounce:)
val b = TactileSpring.from(duration = 0.5, bounce = 0.3)
```

`from(duration = 0.5, bounce = 0.3)` resolves to stiffness 157.9 and damping 17.6, the worked example in Apple's Spring documentation.

### Other types

```kotlin
val offsetSpec = spring.spec<IntOffset>()
val colorSpec = spring.spec<Color>()
```

### How this differs from Apple

Tactile matches Apple's spring parameters, not their solver. Compose stops an animation when it reaches a visibility threshold, so settling time will not be identical to SwiftUI or UIKit. Tactile does not claim identical motion. See docs/MOTION.md for the details.

## Haptics

```kotlin
val haptics = rememberTactileHaptics()

haptics.perform(TactileHaptic.Selection)
haptics.perform(TactileHaptic.ImpactMedium)
haptics.perform(TactileHaptic.Success)
```

| Event | Intended use |
| --- | --- |
| Selection | Selecting or changing an item |
| Tick | Crossing a small threshold |
| ImpactLight / ImpactMedium / ImpactHeavy | Pressing, snapping, landing |
| Success | Successful completion |
| Warning | Warning state |
| Error | Invalid interaction |

### How events are implemented

Tactile uses `View.performHapticFeedback` with `HapticFeedbackConstants`. That path needs no VIBRATE permission, honors the user's system haptics setting, and lets the platform substitute a fallback. Each event has an ordered fallback chain by API level; the full table is in docs/HAPTICS.md.

Custom `VibrationEffect` patterns are off by default and are opt-in:

```kotlin
CompositionLocalProvider(
    LocalTactileHapticsConfig provides TactileHapticsConfig(
        enabled = true,
        useCustomEffects = false, // default
    )
) { App() }
```

### Disable haptics globally

Wire it to your own settings screen:

```kotlin
CompositionLocalProvider(
    LocalTactileHapticsConfig provides TactileHapticsConfig(enabled = userPrefersHaptics)
) { App() }
```

### Inspect device capabilities

```kotlin
val capabilities = rememberTactileHaptics().capabilities
// API level, vibrator present, primitive support, which events use a fallback
```

Haptics are on by default: a component plays its event as soon as the dependency is there, through the view it is attached to, and the system haptics setting still applies. Provide `LocalTactileHaptics` to route events elsewhere, or `TactileHaptics.Disabled` to silence a tree.

Haptics are never required to understand an interaction. Don't rely on them to communicate state.

## Interaction modifiers

Animation and haptics are configured independently. Pass `null` to turn either off.

### pressScale: visual only

Scales on press. It doesn't handle clicks, so it works with your own clickable.

```kotlin
val source = remember { MutableInteractionSource() }

Box(
    Modifier
        .pressScale(
            interactionSource = source,
            pressedScale = 0.96f,
            spring = TactileSpring.Snappy,
        )
        .clickable(interactionSource = source, indication = null) { open() }
)
```

### tactileClickable: click, scale and haptic

Built on the standard `clickable`, so semantics, focus, keyboard and TalkBack activation are preserved.

```kotlin
Modifier.tactileClickable(
    onClick = { open(item) },
    enabled = true,
    onClickLabel = "Open item",
    role = Role.Button,
    pressScale = 0.96f,                   // null disables the scale
    spring = TactileSpring.Snappy,
    haptic = TactileHaptic.ImpactLight,   // null disables the haptic
)
```

### springOffset

```kotlin
Modifier.springOffset(
    targetOffset = offset,
    spring = TactileSpring.Bouncy,
)
```

### tactileDraggable

Drag with spring-driven release (release velocity is handed to the spring) and a Tick at meaningful thresholds.

```kotlin
Modifier.tactileDraggable(
    state = rememberTactileDragState(anchors = listOf(0.dp, 120.dp)),
    spring = TactileSpring.Interactive,
)
```

### tactileSwipeToDismiss

```kotlin
Modifier.tactileSwipeToDismiss(
    state = swipeState,
    onDismiss = { archive(it) },
    threshold = 0.4f,               // 40% travel, or enough velocity
    dismissActionLabel = "Archive", // what TalkBack reads for the action
)
```

Exposes a custom accessibility action ("Dismiss"), so TalkBack users never need the gesture.

### Overscroll

An iOS rubber band: content moves past the edge with growing resistance and springs back. The effect is a real `OverscrollEffect`, so it is handed to the container rather than applied as a modifier.

```kotlin
// One container:
LazyColumn(
    overscrollEffect = rememberTactileOverscrollEffect(),
    state = listState,
) { /* items */ }
```

```kotlin
// Or every scroll container inside a screen:
ProvideTactileOverscroll {
    App()
}
```

Passing it to the container is the whole contract: the container feeds it scroll and fling events and renders it. `Modifier.overscroll` is only for a component you build yourself on `scrollable`, because applying it to `LazyColumn` would attach the effect twice. See docs/DECISIONS.md.

## Performance

Press, drag and offset animations are `Modifier.Node`s that write their animated values into a layer or a draw block, so moving content does not recompose it. The unit tests count compositions for a press, a drag and a spring offset to keep that true. Releasing a drag changes the current anchor once, and that is the only composition a gesture costs.

## Accessibility and compatibility

- **Reduce motion.** With `TactileRoot` in place, the system animator duration scale is read once for the tree: at 0, springs become snaps and the component animations use a short tween with no overshoot. Pass `motion = TactileMotion.Reduced` (or your own value) to override it. Without `TactileRoot` nothing reads the setting, so springs animate as usual.
- **Semantics preserved.** `tactileClickable` keeps role, label, enabled state and click action. Gesture modifiers provide accessibility actions.
- **Haptics are optional.** Disable them globally, per call, or via the system setting.
- **Device variance.** Android devices range from precise LRA actuators to basic ERM motors, and some have none. Tactile does not promise the same physical feedback everywhere. It promises a defined fallback chain and a way to inspect what ran.
- **Verification.** Motion is covered by unit and UI tests. Haptic feel can only be checked on hardware. Results from real devices are collected in docs/DEVICE_RESULTS.md. Please contribute yours with the Device haptics report issue template.

## Demo app and docs

- **Demo app.** Five screens: Motion lab, Haptics bench, Interactions, Combos and About. Every screen has a copyable code panel. Build it with `./gradlew -p demo assembleDebug`.
- **Social preview.** `docs/assets/social-preview.png`, 1280x640, for the repository's social preview setting and for link cards.
- **Docs site.** Component pages with the recorded previews, code and parameter tables: https://eyadmkv.github.io/tactile
- **API reference.** The [hand-written API reference](https://eyadmkv.github.io/tactile/api-reference.html) lists the public declarations. Dokka generation is still deferred, so the source and KDoc remain authoritative.

## Comparison

Tactile adds motion and interaction behaviour beneath your own Compose components. It does not provide a Cupertino widget set. The [comparison page](https://eyadmkv.github.io/tactile/comparison.html) describes its scope and trade-offs against native Compose and widget libraries.

## Non-goals

Tactile is a motion kit, not a UI framework. It deliberately does not include:

- Buttons, switches, sliders, navigation bars, dialogs or pickers (see compose-cupertino).
- Blur, glass or material effects.
- Apple icons (SF Symbols are copyrighted).
- Page transitions or predictive back.
- A custom waveform composer or real-time haptics engine.
- Compose Multiplatform / iOS targets.

## Contributing

Contributions are welcome. Please read CONTRIBUTING.md first. Useful things to contribute: real-device haptic results, spring tuning feedback, bug reports with a minimal reproduction.

```bash
git clone https://github.com/eyadmkv/tactile.git
cd tactile
./gradlew build test
```

## Acknowledgements

Spring parameter mappings follow Apple's published documentation for SwiftUI `Spring` and UIKit spring timing. Tactile is an independent project and is not affiliated with or endorsed by Apple or Google.

## License

Apache License 2.0. See LICENSE.

<p align="center"> Built by <a href="https://github.com/eyadmkv">Eyad (eyadmkv)</a> · <a href="https://eyadmkv.vercel.app">Portfolio</a> </p>
