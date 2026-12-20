# Architecture

Tactile is an Android library whose public surface is a set of values, composables, modifiers and
state holders. It does not own an app theme or a set of UI widgets.

## Repository boundaries

- The root Gradle project builds and publishes the Android library as
  `com.github.eyadmkv:tactile`.
- `demo/` is a separate Gradle build. It consumes the root project through a composite build and
  keeps example code in one place for its code panels and snippet-source test.
- `site/` is a static documentation site. GitHub Pages assembles it with the preview assets from
  `docs/assets/`.
- `src/test/` contains JVM tests, including Compose tests run with Robolectric and Roborazzi.

The library's runtime API depends on Compose UI, foundation and animation. Material is not required
by the library or by consumers.

## App-level policy

`TactileRoot` is the app-level entry point. It provides two composition locals:

- `LocalTactileMotion` carries whether motion is reduced.
- `LocalTactileHaptics` carries the haptic controller, while
  `LocalTactileHapticsConfig` carries the default policy used when a controller is created.

By default, `TactileRoot` reads the Android animator duration scale through
`rememberTactileMotion()`, and creates one haptic controller bound to the current view. Apps can
override either policy at the root. Components also work without the root: haptics resolve on the
current view, while motion uses `TactileMotion.Default` and does not read the system setting.

## Spring model

`TactileSpring` stores response and damping ratio. The response maps to Compose stiffness using
`(2 * PI / response)^2`; the damping ratio maps directly. The implementation uses unit mass.

- `spec()` creates a Compose spring specification and does not read a composition local.
- `animatedSpec()` reads `LocalTactileMotion` and returns a snap when motion is reduced.
- Stateful gesture components read the same motion policy when settling after a drag or a
  programmatic state change.

The parameter mapping follows Apple's published spring vocabulary. Compose's animation stopping
condition uses a visibility threshold, so the solver and exact settling point are not claimed to be
identical. See [MOTION.md](MOTION.md).

## Haptic pipeline

Components send semantic `TactileHaptic` events to `TactileHaptics.perform`. The controller
delegates to a `HapticSink`:

1. The default view sink maps an event to an Android `HapticFeedbackConstants` value for the
   current API level.
2. The mapping has an ordered fallback chain. The capabilities object reports which events are
   using a fallback.
3. The optional composition sink can use Android haptic primitives when the app opts into custom
   effects. It checks vibrator availability and primitive support before using them.
4. The system touch-feedback setting is respected by the view path. No `VIBRATE` permission is
   needed for that path.

Haptics are additive. No state or action is communicated by vibration alone. Tests inject a
`HapticSink` fake so mapping and policy can be checked without a physical actuator. Real feel
remains a device-only check.

## Interaction components

- `pressScale` is visual-only. It observes press interactions and draws the scale change without
  asking the host content to recompose.
- `tactileClickable` delegates click handling to Compose's `clickable`, then adds optional press
  scale and haptics. Role, label, focus and keyboard activation remain the platform clickable's
  responsibility.
- `springOffset`, `tactileDraggable` and `tactileSwipeToDismiss` use modifier nodes and explicit
  state holders. Animated values are consumed in draw or layout paths so pointer movement does not
  recompose the content.
- Overscroll is provided as a real `OverscrollEffect`. Use
  `rememberTactileOverscrollEffect()` for one container or `ProvideTactileOverscroll { }` for a
  subtree. The effect is passed to the scroll container through its `overscrollEffect` parameter.
  It is not also attached through `Modifier.overscroll`, which would apply it twice to containers
  such as `LazyColumn`.

Gesture modifiers expose accessibility actions for operations that would otherwise require a drag
or swipe. Disablement and reduced motion are handled in their modifier and state paths.

## Verification boundaries

- JVM tests verify spring formulas, haptic mapping, state transitions, semantics and component
  rendering. They cannot verify physical haptic output or phone-specific actuator characteristics.
- Preview clips are captured from Compose tests at 60 fps. They show motion states, not haptic feel.
- The demo APK and source are built in CI. Physical-device behaviour is tracked separately in
  [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md) and
  [DEVICE_RESULTS.md](DEVICE_RESULTS.md).
