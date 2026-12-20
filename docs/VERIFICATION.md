# Verification

Every line below was run on this machine, in this repository. Nothing here is inferred, and
nothing is copied from a plan. Where something has not been run, it says so.

## Build

| Command | Result |
| --- | --- |
| `./gradlew :assembleDebug` | BUILD SUCCESSFUL, 23 tasks |
| `./gradlew -p demo :compileDebugKotlin` | BUILD SUCCESSFUL |
| `./gradlew -p demo :assembleDebug` | BUILD SUCCESSFUL, 13 MB debug APK (run before the gesture components were reworked; the demo compiles against the current API, see below) |

## Tests

| Command | Result |
| --- | --- |
| `./gradlew :testDebugUnitTest` | BUILD SUCCESSFUL, 92 tests, 0 failures |

The 92 are: `TactileSpringTest` 13, `HapticMappingTest` 7, `TactileHapticsTest` 5,
`InteractionTest` 5, `TactileDraggableTest` 12, `TactileSwipeToDismissTest` 10,
`TactileOverscrollComposeTest` 4, `TactileOverscrollEffectTest` 5, `TactileRubberBandTest` 5,
`ComponentRenderTest` 26. The render tests assert what they render:
that each file was written, that a clip wrote every frame it was asked for, and that a press
produces one click.

Two defects were found by these tests and fixed, not by reading the code:

- The test double for haptics kept one shared event log, so events leaked between tests. It now
  keeps a log per instance.
- `TactileDragState` only learned about reduce motion from a finger gesture, so a programmatic
  `animateToAnchor` overshot a Bouncy spring to 103.6 px for a 100 px target. The state now takes
  reduce motion from the composition, and the overshoot is gone.

## Renders

| Command | Result |
| --- | --- |
| `./gradlew :testDebugUnitTest --tests '*ComponentRenderTest*'` | BUILD SUCCESSFUL, 22 stills in `build/renders/stills`, 330 frames in `build/renders/frames` |
| `bash scripts/render-previews.sh` | same, then 4 MP4 and 4 GIF in `build/renders/clips`, copied to `docs/assets/previews` |

The frames come from Roborazzi running Robolectric on the JVM at 411x891 dp, xhdpi. Press states
are driven through the interaction source, drag, swipe and overscroll through real touch input.
Clips are 60 fps from the test clock: press 60 frames, drag, swipe and overscroll 90 each.

I opened these stills and checked them by eye: press scale resting and held down, springOffset for
Bouncy 140 ms into the flight, tactileDraggable past the 100 dp anchor, tactileSwipeToDismiss past
the threshold, the overscroll effect pulled past the top. In each one the caption matches the state
the picture shows, the component is centred, and the resting and pressed stills differ.

## README contract

| Command | Result |
| --- | --- |
| `./gradlew :compileDebugUnitTestKotlin` | BUILD SUCCESSFUL |

`src/test/kotlin/com/eyadmkv/tactile/ReadmeSnippets.kt` writes out every code block in the README as
compilable Kotlin. If the README names a parameter, a default or a function the library does not
have, that file stops compiling. It compiles.

## Site

| Command | Result |
| --- | --- |
| `google-chrome --headless=new --screenshot` over `site/index.html` with `docs/assets` copied to `assets` | rendered at 1280 wide, inspected at the top, the previews, the components and the tables |

I looked at the render and fixed two things it showed: the cream monochrome mark was invisible on the
cream page, so the header uses the coral one, and the phone-sized stills left most of each panel
empty, so they are cropped to the band the component sits in.

GitHub Pages is off for this repository and the token used here cannot turn it on, so the site is not
published. The `pages` workflow is ready and runs on demand until Pages is enabled.

## Continuous integration

| Run | Result |
| --- | --- |
| `build` on `c2e6a57` | success |
| `jitpack-check` on `c2e6a57` | success, asserts the AAR, the POM and the artifact id |

## Not verified

- Anything on a device or an emulator. This machine has no KVM, so no emulator ran and no APK was
  installed anywhere.
- How the haptics feel, or whether they fire at all on real hardware. A JVM cannot produce haptics
  and Robolectric reports capability, not feeling.
- How the motion looks at 120 Hz on a phone. The clips are 60 fps from a test clock, and GIF timing
  tops out near 50 fps, which is why the MP4s are the honest ones.
- The demo app's behaviour on a device. It compiles and its screens were rendered, but nothing
  clicked it by hand.
- The previews from `docs/assets/screens` were rendered before the gesture components were
  reworked, so they lag the current components.
