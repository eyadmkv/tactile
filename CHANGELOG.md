# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
aims to follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html) from 1.0.

## [Unreleased]

Everything below is in the tree and is what 0.1.0 will be. Nothing here has been released yet, so
nothing here has been tested by anyone other than the person who wrote it.

### Added

- `TactileSpring`: six presets on Apple's response and damping ratio model, `of(response, damping)`
  for SwiftUI's `spring(response:dampingFraction:)`, `from(duration, bounce)` for the iOS 17 model,
  and `spec<T>()` for any Compose animation type.
- Spring maths exposed as values: stiffness, damping, overshoot and settling duration, all derived
  from the two parameters.
- Reduce motion: springs degrade to a short tween with no overshoot when the system animator
  duration scale is zero, resolved in the motion layer through `LocalTactileMotion`.
- Semantic haptics: Selection, Tick, ImpactLight, ImpactMedium, ImpactHeavy, Success, Warning and
  Error, played through `View.performHapticFeedback` with a documented fallback chain per API level.
- `HapticCapabilities`, so an app can report what the device in hand actually did, and
  `TactileHapticsConfig(useCustomEffects = true)` for composed effects on API 30 and later.
- Haptics are on by default and honour the system haptics setting; `TactileHaptics.Disabled` silences
  a tree, and `LocalTactileHaptics` routes events through a custom sink.
- `Modifier.pressScale`: press-driven scale with no click handling of its own.
- `Modifier.tactileClickable`: a click with press scale and one haptic, on the platform `clickable`,
  so role, label, focus and TalkBack activation survive.
- `Modifier.springOffset`: a spring-driven draw offset that carries velocity across retargets and
  does not recompose the content it moves.
- `Modifier.tactileDraggable` with `rememberTactileDragState`: anchors, a rubber band past the ends,
  a Tick per anchor crossed, velocity projection on release, and next/previous accessibility actions.
- `Modifier.tactileSwipeToDismiss` with `rememberTactileSwipeState`: travel or velocity dismissal,
  a Tick at the threshold, the caller's haptic on dismiss, and a dismiss accessibility action whose
  label is a parameter.
- Overscroll: `rememberTactileOverscrollEffect()` for one container and `ProvideTactileOverscroll { }`
  for every scroll container on a screen, built on `OverscrollFactory`.
- A demo app with a motion lab, a haptics bench and a gestures screen.
- JVM renders of every component state and 60 fps clips of each interaction, in
  `docs/assets/previews`.
- Documentation: motion, haptics, decisions, verification, environment, device results, release
  checklist, and three issue templates.

### Known limits

- Haptics have not been checked on real hardware. `docs/DEVICE_RESULTS.md` collects those reports
  and is empty.
- The clips and stills come from a JVM render. They show layout and the shape of the motion, not
  how it feels, and nothing about haptics.
- The parameters match Apple's; the solver does not. Compose stops an animation at a visibility
  threshold, so settling time differs.
- No Compose Multiplatform or iOS target.
- No published artifact yet: no tag exists, so the JitPack coordinate is untested.

[Unreleased]: https://github.com/eyadmkv/tactile/commits/main
