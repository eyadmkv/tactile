# Release checklist

Nothing here happens without Eyad saying go. The repository is public and the code is pushed, but
there is no tag and no release yet, and the JitPack badge on the README is red until there is one.
That is expected, not a fault.

## Before tagging

1. `./gradlew :assembleDebug :testDebugUnitTest` is green, and `./gradlew -p demo :compileDebugKotlin` is green.
2. `bash scripts/render-previews.sh` has been run since the last component change, and the stills and clips in `docs/assets/previews` match the components.
3. `src/test/kotlin/com/eyadmkv/tactile/ReadmeSnippets.kt` compiles. Every code block in the README is written out there, so a parameter or a default the README names has to exist in the library.
4. `docs/VERIFICATION.md` lists the commands that were run for this release and their results, and says plainly what was not verified.
5. `docs/DEVICE_RESULTS.md` has no result that has been quietly generalised. A device that was not tested is not claimed.
6. `VERSION_NAME` in `gradle.properties` is the version being released.
7. The `build` and `previews` workflows are green on `main`, and the `jitpack-check` workflow is green on the commit being tagged.

## Tagging

```bash
git tag -a v0.1.0 -m "0.1.0"
git push origin v0.1.0
```

JitPack builds a tag on demand. The first request can take a few minutes, and until it finishes the
version endpoint answers 404, which is what makes the badge red.

## After tagging

1. Confirm the artifact resolves: `com.github.eyadmkv:tactile:v0.1.0`. The `jitpack-check` workflow does this on every push, and the tag run repeats it.
2. Write release notes from the commits since the last tag. Say what is new, what changed in the API, and what is still not verified.
3. Update the README badge line if the coordinate or the version in the install snippet changed.

## What a release must not claim

- That haptics were verified on a device unless they were, on that device, with the result recorded.
- That motion matches Apple's exactly. The parameters match; the solver does not, and `docs/MOTION.md` says why.
- That the library works on Compose Multiplatform or iOS. It does not target them.
