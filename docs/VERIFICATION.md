# Verification

Everything below was run in this repository, and the result is what it printed. Run links point at
the workflow run that produced them. Where something has not been run, it says so.

## Build

| Command | Result |
| --- | --- |
| `./gradlew :assembleDebug` | BUILD SUCCESSFUL, 23 tasks |
| `./gradlew -p demo :compileDebugKotlin` | BUILD SUCCESSFUL |
| `./gradlew -p demo :assembleDebug` | BUILD SUCCESSFUL, 13 MB debug APK. Built before the gesture components were reworked; since then the demo is verified by compiling against the current API and by its own workflow. |

## API surface

| Command | Result |
| --- | --- |
| `./gradlew :apiDump` | Wrote `api/tactile.api`, 38 types |
| `./gradlew :apiCheck` | The artifact's API matches `api/tactile.api` |

`api/tactile.api` is the binary surface of the release artifact: every type and member a caller can
compile against, one line each. `apiCheck` runs in CI after the artifact is built, so a signature
that changes without the baseline changing fails the build.

That the check actually fails was tested rather than assumed. Removing `TactileHaptics.warning()`
made it print `-  public final boolean warning();` and exit non-zero. Changing `tick()` to
`tick(strength: Float = 1f)` printed the removed line, the new one, and the compiler's
`tick$default` bridge, and exited non-zero. Both were reverted and the check is green again.

The dump is deterministic: two consecutive `apiDump` runs produce byte-identical files, and a fresh
build of the unmodified tree reproduces the committed baseline exactly. `scripts/api-baseline.sh`
refuses to run under any `javap` other than the JDK 17 the build already requires, because a
different javap can reword a line and turn a no-op into a diff.

Not binary-compatibility-validator, which is the usual tool: it does not recognise the Kotlin that
AGP 9 builds in, and applying it to this project produces no tasks at all. `scripts/api-baseline.sh`
reads the AAR's classes with `javap` instead and writes the same kind of file. It covers public and
internal types alike, because Kotlin compiles an internal object to public bytecode; an internal
rename shows up as a diff and is regenerated with `apiDump` after review, which is a fair price for
no signature changing silently.

## Static analysis

| Command | Result |
| --- | --- |
| `./gradlew :detekt` | BUILD SUCCESSFUL, no issues |

Detekt 2.0.0-alpha.8 with `detekt-rules-ktlint-wrapper`, so one run covers the detekt rules and the
ktlint formatting rules. `config/detekt/detekt.yml` builds on the default config and records every
change from it with the reason, including the two rules that are off: the ktlint property naming rule,
which duplicates detekt's own and is configured there instead, and `SwallowedException`, because
every one of those catches answers a platform call with a fallback and the exception carries nothing
the caller can use.

The first run found 101 issues. Most were formatting, which `detekt --auto-correct` fixed. The rest
were real and are fixed in the code rather than suppressed: a condition with four clauses is now two
named booleans, and three escaped JSON strings in the fixture test are raw strings.

## Tests

| Command | Result |
| --- | --- |
| `./gradlew :testDebugUnitTest` | BUILD SUCCESSFUL, 125 tests, 0 failures |

The 125 are: `TactileSpringTest` 14, `SpringFixtureTest` 1, `HapticMappingTest` 7,
`HapticPatternTest` 11, `HapticSinksApi24Test` 2, `TactileHapticsTest` 5, `TactileRootTest` 5,
`InteractionTest` 8, `TactileDraggableTest` 13, `TactileSwipeToDismissTest` 13,
`TactileOverscrollComposeTest` 4, `TactileOverscrollEffectTest` 5, `TactileRubberBandTest` 5,
`ComponentRenderTest` 32. `HapticSinksApi24Test` runs at `@Config(sdk = [24])`, which is the point
of it: the amplitude-control guard is the code under test.

What the suite pins:

- The spring table in the README: stiffness and damping ratio for all six presets, and Apple's
  worked example (`Spring(duration: 0.5, bounce: 0.3)` = stiffness 157.91, damping 17.59).
- The haptic fallback chain for every event, and that `Warning` is always a fallback.
- Composition counts: a press, a drag and a spring offset move content without recomposing it.
  Releasing a drag updates the current anchor once.
- Reduce motion: the system animator duration scale reaches the tree through `TactileRoot`, and a
  spring becomes a snap when it does.
- The swipe dismiss label defaults to "Dismiss" and a caller's label replaces it; the drag exposes
  next and previous actions; a disabled swipe exposes none.
- Haptics resolve without a provider, for `tactileClickable`, for a swipe and for a drag.

These tests caught two defects that reading the code had not:

- The test double for haptics kept one shared event log, so events leaked between tests. It now keeps
  a log per instance.
- `TactileDragState` only learned about reduce motion from a finger gesture, so a programmatic
  `animateToAnchor` overshot a Bouncy spring to 103.6 px for a 100 px target. The state now takes
  reduce motion from the composition, and the overshoot is gone.

## Renders

| Command | Result |
| --- | --- |
| `./gradlew :testDebugUnitTest --tests '*ComponentRenderTest*'` | BUILD SUCCESSFUL, 22 stills in `build/renders/stills`, 870 frames across 10 clips in `build/renders/frames` |
| `bash scripts/render-previews.sh` | the same, then 10 MP4 and 10 GIF in `build/renders/clips`, copied to `docs/assets/previews` |

The frames come from Roborazzi running Robolectric on the JVM at 411x891 dp, xhdpi. Press states are
driven through the interaction source; drag, swipe and overscroll through real touch input. Every
clip is 60 fps from the test clock: press is 60 frames, the other nine are 90 each.

The stills were opened and checked by eye: press scale resting and held down, springOffset for Bouncy
140 ms into the flight, tactileDraggable past the 100 dp anchor, tactileSwipeToDismiss past the
threshold, the overscroll effect pulled past the top. In each one the caption matches the state the
picture shows, the component is centred, and the resting and pressed stills differ. The Bouncy spring
clip was checked frame by frame: it leaves the start anchor, overshoots, and settles.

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
compilable Kotlin, including `TactileRoot`. If the README names a parameter, a default or a function
the library does not have, that file stops compiling.

`python3 scripts/check-docs-links.py` passes: every relative link and image in the README and the
docs points at a file that exists. The `build` workflow runs it.

## Site

| Command | Result |
| --- | --- |
| `curl -o /dev/null -w "%{http_code}" https://eyadmkv.github.io/tactile/` | 200 |
| `google-chrome --headless=new --screenshot` over the assembled site | rendered at 1280 wide; the top, the previews, the components and the tables were inspected |

The site is published by the `pages` workflow. Two things the render showed and that were fixed: the
cream monochrome mark was invisible on the cream page, so the header uses the coral one, and the
phone-sized stills left most of each panel empty, so they are cropped to the band the component sits
in.

## Continuous integration

All five workflows on the head at the time of writing:

| Workflow | Commit | Result |
| --- | --- | --- |
| build | `744b821` | success, https://github.com/eyadmkv/tactile/actions/runs/50689438080 |
| jitpack-check | `744b821` | success, https://github.com/eyadmkv/tactile/actions/runs/50689438128 |
| previews | `744b821` | success, https://github.com/eyadmkv/tactile/actions/runs/50689438065 |
| demo | `05cd091` | success, https://github.com/eyadmkv/tactile/actions/runs/50689744404 |
| pages | `05cd091` | success, https://github.com/eyadmkv/tactile/actions/runs/50689744402 |

Earlier runs that failed, and what fixed them:

- `previews` died twice early on. First while resolving Roborazzi, when Maven Central answered 429:
  fixed with a dependency cache and Gradle's repository retries. Then on `ffmpeg: command not found`,
  and after that on a missing frame directory because Gradle had restored the test task from its
  build cache: fixed by installing ffmpeg in the job and running the render pass with
  `--no-build-cache --rerun-tasks`.

## Not verified

- Anything on a device or an emulator. The build machine has no KVM, so no emulator ran and no APK
  was installed anywhere.
- How the haptics feel, or whether they fire at all on real hardware. A JVM cannot produce haptics,
  and Robolectric reports capability, not feeling. `docs/DEVICE_RESULTS.md` is empty.
- How the motion looks at 120 Hz on a phone. The clips are 60 fps from a test clock, and GIF timing
  tops out near 50 fps, which is why the MP4s are the honest ones.
- The demo app's behaviour on a device. It compiles and its screens are rendered, but no one has
  clicked through it on a phone.
- The JitPack coordinate `com.github.eyadmkv:tactile:v0.1.0`. No tag exists, so nothing has been
  served by JitPack yet.
- The API reference. Dokka is not set up, so there is nothing generated to verify.
