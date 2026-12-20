# Decisions

## Package name

`com.eyadmkv.tactile`, not `dev.eyadmkv.tactile`. Every other app in this account uses
`com.eyadmkv.*` and the Maven group is `com.github.eyadmkv`, so a third namespace would be the odd
one out.

## Repository name

The repo was created as `Tactile` and renamed to `tactile`. JitPack names the artifact after the repo
verbatim, so `com.github.eyadmkv:tactile` is only correct with a lowercase name.

## Toolchain

AGP 9.5.0, Gradle 9.9.4, Kotlin 2.5.0, Compose BOM 2026.12.00, compileSdk 37 with minor 1, minSdk 24,
Robolectric 4.18.1. AGP 9 means built-in Kotlin, so no `org.jetbrains.kotlin.android` plugin.

Earlier combinations were tried and rejected: AGP 8.13.2 cannot compile against the Compose 1.13
artifacts, which require compileSdk 37.1 and AGP 9.1 or newer.

## Spring preset names

The presets are `Smooth`, `Snappy`, `Bouncy`, `Interactive`, `Soft` and `Elastic`. An earlier draft
called the no-overshoot preset `Gentle`; `Smooth` is Apple's own name for it, so that is the one that
shipped, and `Gentle` does not exist.

## Modifiers on Modifier.Node

Every modifier is a `Modifier.Node` with a `ModifierNodeElement`: `pressScale`, `springOffset`,
`tactileDraggable`, `tactileSwipeToDismiss`. Animated values are written inside `graphicsLayer` and
draw blocks, so a press or a drag does not recompose the content, and the elements implement
`equals`, `hashCode` and `inspectableProperties` so the layout inspector shows them and Compose can
skip rebuilding them.

`tactileClickable` delegates to the platform `clickable`, which is already a node, and adds the
press scale and the haptic on top.

## Gesture semantics

- **Swipe to dismiss** is horizontal, dismisses towards the end only, and fires on travel past
  `threshold` or on a release faster than 700 dp/s. It plays a Tick when the threshold is crossed
  and the caller's `haptic` on dismiss. The accessibility action label is a parameter that defaults
  to "Dismiss".
- **Draggable** takes anchors that must be strictly ascending, starts on anchor 0, projects the
  release velocity onto the anchors to pick one, and plays a Tick for each anchor the finger crosses.
  Ticks fire during the finger drag only, never during the settle animation.
- **Overscroll** is a real `OverscrollEffect` built on `LocalOverscrollFactory`. It ships as
  `rememberTactileOverscrollEffect()` for a single container and `ProvideTactileOverscroll { }` for
  everything inside a screen. `Modifier.tactileOverscroll` was dropped: the effect is handed to the
  container through its `overscrollEffect` parameter, and passing it through `Modifier.overscroll` as
  well would attach it twice.

## Reduce motion

Resolution lives in the motion layer, not in `TactileSpring.spec()`, which is not composable and
cannot read a composition local. `motionAwareFloatSpec(spring, reduceMotion)` returns a short tween
with no overshoot when reduce motion is on, and the states read `LocalTactileMotion` so a programmatic
animation respects the setting as well as a gesture. A test caught this: a programmatic
`animateToAnchor` used to overshoot a Bouncy spring to 103.6 px for a 100 px target.

## Haptics are on by default

`LocalTactileHaptics` used to default to a disabled instance, so `tactileClickable` was silent until an
app provided `rememberTactileHaptics()`. For a library whose point is haptics, that meant adding the
dependency and getting nothing, with no clue why. The local now holds a marker until something
provides it, and a component that finds the marker builds haptics on its own view. The system haptics
setting still applies underneath, because the View path honours it, and `TactileHaptics.Disabled`
stays available for an app that wants silence.

## Test doubles

`TactileHaptics` is an open class with an open `perform`, so a test can record what a component asked
to play without a device. The first version of the test double shared one event log between
instances, which let events leak between tests and made a passing suite lie. It now keeps a log per
instance.

## Previews

Rendering runs on the JVM: Robolectric in native graphics mode with Roborazzi capturing the frames,
no emulator involved. Roborazzi is a plain test dependency, not the Gradle plugin, because the plugin
has to match the Android plugin version and this project is on AGP 9.5.

Each still is one test with a fixed caption, so the words on the picture cannot drift from what the
picture shows. Press states are driven through the interaction source rather than a finger, which
makes them repeatable frame for frame; drag, swipe and overscroll use real touch input.

## Continuous integration

GitHub Actions on a public repository, free tier only. The previews job caches the Gradle dependency
cache keyed on the build files, retries a repository request before failing, and uploads artifacts
only when the render step succeeds, because Maven Central answers a cold runner with 429 and a failed
job used to look half-populated.

## Contributor identity checks

Commits on `main` carry the maintainer's identity, on the author and the committer line, with no
co-author trailer. That is a promise the repository makes about how it was written, and the build
workflow checks it on every commit a push adds.

Pull request commits are judged differently, and the difference is the point. Requiring the
maintainer's address of a contributor would fail CI on a check they cannot satisfy, while
CONTRIBUTING asks them to use their own name, which is the opposite of a repository that invites
contributions. So a pull request's own commits are checked for automated identities only: bot
accounts, the `github-actions` and `dependabot` forms, a bare `noreply@github.com` author, and any
author naming an assistant or an agent. A person passes; a machine does not.

The co-author trailer rule applies to both scopes, unlike the identity rule. It costs an honest
contributor nothing, and a trailer naming an assistant is the trace that would otherwise land on the
default branch through a pull request and stay in the history for good.

The first version of the check was strict everywhere and also rejected normal pull requests for a
second reason: it judged the synthetic merge commit GitHub creates for a pull request, and it
accepted only one of the two forms of the noreply address. Merge commits are skipped now, both
forms are accepted, and the range is the commits a push adds or the pull request's own commits.
`build.yml` is the only gate; the duplicate that used to run in `demo.yml` is gone.

## Documentation site

The documentation site is a static set of pages in `site/`, deployed by GitHub Pages. It includes a
client-side search index, sitemap, robots file, spring explorer, Lighthouse reporting and a
hand-written API reference. The API reference is not generated by Dokka yet.

## Deferred

- `TactileSheet`: planned for v0.2. Not started.
- Dokka API generation, binary-compatibility baseline, detekt and ktlint: not started.
