# Verification

Every command below was run in this repository, and the result is what it printed. Nothing here is
inferred. Where something has not been run, it says so.

## Build

| Command | Result |
| --- | --- |
| `./gradlew :assembleDebug` | BUILD SUCCESSFUL, 23 tasks |
| `./gradlew -p demo :compileDebugKotlin` | BUILD SUCCESSFUL |
| `./gradlew -p demo :assembleDebug` | BUILD SUCCESSFUL, 13 MB debug APK. Built before the gesture components were reworked; since then the demo is verified by compiling against the current API. |

## Tests

| Command | Result |
| --- | --- |
| `./gradlew :testDebugUnitTest` | BUILD SUCCESSFUL, 106 tests, 0 failures |

The 106 are: `TactileSpringTest` 14, `HapticMappingTest` 7, `TactileHapticsTest` 5,
`InteractionTest` 8, `TactileDraggableTest` 13, `TactileSwipeToDismissTest` 13,
`TactileOverscrollComposeTest` 4, `TactileOverscrollEffectTest` 5, `TactileRubberBandTest` 5,
`ComponentRenderTest` 32. The render tests assert what they render: that each file was written, that
a clip wrote every frame it was asked for, and that a press produces one click.

The composition tests count how often the content of a modifier recomposes. A press, a drag and a
spring offset all move content without recomposing it; releasing a drag updates the current anchor
once, which is the only composition a gesture costs.

These tests caught two defects that reading the code had not:

- The test double for haptics kept one shared event log, so events leaked between tests. It now keeps
  a log per instance.
- `TactileDragState` only learned about reduce motion from a finger gesture, so a programmatic
  `animateToAnchor` overshot a Bouncy spring to 103.6 px for a 100 px target. The state now takes
  reduce motion from the composition, and the overshoot is gone.

## Renders

| Command | Result |
| --- | --- |
| `./gradlew :testDebugUnitTest --tests '*ComponentRenderTest*'` | BUILD SUCCESSFUL, 22 stills in `build/renders/stills`, 330 frames in `build/renders/frames` |
| `bash scripts/render-previews.sh` | the same, then 4 MP4 and 4 GIF in `build/renders/clips`, copied to `docs/assets/previews` |

The frames come from Roborazzi running Robolectric on the JVM at 411x891 dp, xhdpi. Press states are
driven through the interaction source; drag, swipe and overscroll through real touch input. Clips are
60 fps from the test clock: press 60 frames, drag, swipe and overscroll 90 each.

The stills were opened and checked by eye: press scale resting and held down, springOffset for Bouncy
140 ms into the flight, tactileDraggable past the 100 dp anchor, tactileSwipeToDismiss past the
threshold, the overscroll effect pulled past the top. In each one the caption matches the state the
picture shows, the component is centred, and the resting and pressed stills differ.

## Published artifact

| Command | Result |
| --- | --- |
| `./gradlew publishToMavenLocal -x test` | BUILD SUCCESSFUL |
| `python3 scripts/check-published-pom.py ~/.m2/repository/com/github/eyadmkv/tactile/0.1.0/tactile-0.1.0.pom` | only Compose ui, foundation, animation and the Kotlin runtime are declared |

The `jitpack-check` workflow runs both after it publishes, so the README's dependency claim fails the
build if a dependency is ever added to it.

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
| `google-chrome --headless=new --screenshot` over `site/index.html`, with `docs/assets` copied to `assets` | rendered at 1280 wide; the top, the previews, the components and the tables were inspected |\n| `python3 site/check.py` on the Pages workflow for `a388a4d3` | passed; local links, sidebar coverage and text checks |

Two things the render showed and that were fixed: the cream monochrome mark was invisible on the
cream page, so the header uses the coral one, and the phone-sized stills left most of each panel
empty, so they are cropped to the band the component sits in.

GitHub Pages is enabled and the site is published at https://eyadmkv.github.io/tactile/. The deployment on commit a388a4d3 completed successfully: https://github.com/eyadmkv/tactile/actions/runs/50689249882. A later deployment for commit 05cd091b was still running at the time of this verification snapshot.

## Current CI snapshot\n\nThe latest main commit checked was `05cd091b`. Its build, demo, preview and JitPack workflows were still in progress when inspected. The Pages deployment for that commit was also in progress. No result is claimed for those runs here.\n\n## Continuous integration\n
| Run | Result |
| --- | --- |
| `build` on `5cada70` | success |
| `jitpack-check` on `5cada70` | success, asserts the AAR, the POM and the artifact id |
| `previews` on `2ba6be0` | failure: Maven Central answered 429 while resolving Roborazzi. Fixed by the dependency cache and the retry in `scripts/render-previews.sh`. |

## Not verified

- Anything on a device or an emulator. The build machine has no KVM, so no emulator ran and no APK
  was installed anywhere.
- How the haptics feel, or whether they fire at all on real hardware. A JVM cannot produce haptics,
  and Robolectric reports capability, not feeling.
- How the motion looks at 120 Hz on a phone. The clips are 60 fps from a test clock, and GIF timing
  tops out near 50 fps, which is why the MP4s are the honest ones.
- The demo app's behaviour on a device. It compiles and its screens are rendered, but no one has
  clicked through it on a phone.
