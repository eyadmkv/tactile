# Verification

Every line below was run on this machine. Nothing here is inferred.

| Command | Result |
| --- | --- |
| `./gradlew :assembleDebug` | BUILD SUCCESSFUL, 23 tasks |
| `./gradlew :testDebugUnitTest` | BUILD SUCCESSFUL, 25 tests, 0 failures |
| `git push` to `eyadmkv/tactile` main | accepted |

Test classes: `TactileSpringTest` (14), `HapticMappingTest` (6), `TactileHapticsTest` (5).

## Not verified

- Anything on a device or an emulator. No KVM on this machine, so no emulator ran.
- Haptics feel. Never claimable from here; needs Eyad's phone.
- The demo app, the clips and the site do not exist yet, so nothing about them is verified.
- GitHub Actions: the workflows are not written yet, and no run has happened.
