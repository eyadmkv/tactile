# Contributing

Thanks for looking. A few things make a contribution easy to take.

## Before you start

- Bug reports: a minimal reproduction, the Compose version, the Android version, and the device if
  the problem is haptic.
- Haptic reports: use the device haptics report template. A row in docs/DEVICE_RESULTS.md is worth
  more than a paragraph.
- Spring tuning: say which preset, what you changed, and what it felt like on which phone.
- Security: not an issue and not a pull request. SECURITY.md has the private route.
- Conduct: CODE_OF_CONDUCT.md.

## Building

```bash
git clone https://github.com/eyadmkv/tactile.git
cd tactile
./gradlew :assembleDebug :testDebugUnitTest
```

JDK 17, and an Android SDK with the compile SDK named in `build.gradle.kts`. Those two Gradle
commands are the build and test half of the `build` workflow, so a change that passes them locally
passes that half there.

The library is the root Gradle project. The demo app is a separate build in `demo/` and consumes the
library through a composite build:

```bash
./gradlew -p demo :compileDebugKotlin
```

## Tests

Unit tests run on the JVM through Robolectric, so there is no emulator in the loop:

```bash
./gradlew :testDebugUnitTest
```

- A behaviour change comes with a test that would fail without it.
- A change to how a component looks means running `bash scripts/render-previews.sh` and committing
  what it writes to `docs/assets/previews`. The `previews` workflow renders the same set on every
  push to `main`, so a pull request that changes a component and not its stills is half a change.
- A change to a code block in the README has to keep the snippet test compiling:
  `./gradlew :compileDebugUnitTestKotlin`. That test,
  `src/test/kotlin/com/eyadmkv/tactile/ReadmeSnippets.kt`, writes out every block in the README, so a
  parameter or a default the README names has to exist in the library.

## What a pull request needs

- One concern per pull request, on a branch off `main`.
- The pull request template filled in, which is where the verification, device testing and release
  impact of the change are recorded.
- Green on the `build` workflow, which runs on every pull request: the docs links, the commit
  authorship, the build, the unit tests and Android lint.
- KDoc on every public declaration. The module runs in explicit API mode, so the compiler enforces
  the visibility part; the prose is yours.
- A sentence on what changed in behaviour, and what you checked by hand. A screenshot or a clip for
  anything visible.

## Style

- Conventional commits: `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `ci:`, `chore:`. The site in
  `site/` is committed with a `Site:` prefix, which is the one exception in the history.
- No new dependency in the library module. Compose foundation, ui and animation only, no Material.
  `jitpack-check` fails when the published POM gains a dependency, so this one is enforced rather
  than asked for.

## Accessibility

Anything that adds motion must respect `LocalTactileMotion`, and anything that adds a gesture must
expose an accessibility action so TalkBack users are not locked out of it. Pull requests that skip
either will be sent back.

## Commits

Commits on `main` are authored and committed by the maintainer: his name and his GitHub address, on
both the author and the committer line, with no co-author trailer. That is the record this
repository keeps of how it was written.

Your pull request commits are yours. Use your own name and your own address. The `build` workflow
checks a pull request's own commits for automated identities only, so a bot account, the
`github-actions` and `dependabot` forms, a bare `noreply@github.com` author, or an author naming an
assistant or an agent fails, and a person does not.

One rule holds on both: no co-author trailer, in a pull request or on `main`. A trailer naming an
assistant is exactly the trace that would otherwise land on the default branch and stay in the
history. Merge commits are skipped in both cases, since a merge commit is created by GitHub rather
than by a person.

Set the template once so the reminder is in front of you:

```bash
git config commit.template .gitmessage
```

Messages are Conventional Commits in the imperative: `feat: add spring presets`, not `Added springs`.
Say why the change is needed in the body, and what it costs if it is subtle.
