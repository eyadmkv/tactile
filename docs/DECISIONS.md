# Decisions

## Package name

`com.eyadmkv.tactile`, not `dev.eyadmkv.tactile` from the execution plan. Every other app in this
account uses `com.eyadmkv.*` and the Maven group is `com.github.eyadmkv`, so a third namespace would
be the odd one out. Confirmed with Eyad.

## Repository name

The repo was created as `Tactile` and renamed to `tactile`. JitPack names the artifact after the repo
verbatim, so `com.github.eyadmkv:tactile` is only correct with a lowercase name.

## Toolchain

AGP 9.5.0, Gradle 9.9.4, Kotlin 2.5.0, Compose BOM 2026.12.00, compileSdk 37 with minor 1, minSdk 24,
Robolectric 4.18.1. AGP 9 means built-in Kotlin, so no `org.jetbrains.kotlin.android` plugin.

Earlier combinations were tried and rejected: AGP 8.13.2 cannot compile against the Compose 1.13
artifacts, which require compileSdk 37.1 and AGP 9.1 or newer.

## Spring preset names

The plan lists `Smooth, Snappy, Bouncy, Interactive` plus `Soft, Elastic`. An earlier draft of mine
called the no-overshoot preset `Gentle`. `Smooth` is Apple's own name for it, so that is the one that
shipped, and `Gentle` does not exist.

## Implementation of the modifiers

`pressScale`, `tactileClickable`, `springOffset` and `tactileSwipeToDismiss` are built with
`Modifier.composed` and write their animated values inside `graphicsLayer` blocks, so a press or a
drag does not recompose the content. The plan asked for `Modifier.Node` elements with
`inspectableProperties`. That port is not done: `composed` was the smaller correct step on a 1 vCPU
box, and the observable behaviour is the same. It is the first thing to change if this library grows.

## Deferred

- `TactileSheet`: v0.2 by the plan's default. Not started.
- `tactileDraggable` with anchors and threshold ticks: not started.
- `tactileOverscroll`: not started. It has to be a real `OverscrollEffect`; that is more than a
  modifier.
- Demo app, preview clips, site, Dokka, binary-compatibility baseline, detekt/ktlint: not started.
