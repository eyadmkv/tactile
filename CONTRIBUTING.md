# Contributing

Thanks for looking. A few things make a contribution easy to take.

## Before you start

- Bug reports: a minimal reproduction, the Compose version, the Android version, and the device if
  the problem is haptic.
- Haptic reports: use the device haptics report template. A row in docs/DEVICE_RESULTS.md is worth
  more than a paragraph.
- Spring tuning: say which preset, what you changed, and what it felt like on which phone.

## Building

```bash
git clone https://github.com/eyadmkv/tactile.git
cd tactile
./gradlew build test
```

The library is the root Gradle project. The demo app is a separate build in `demo/` and consumes the
library through a composite build.

## Style

- Conventional commits (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`).
- Every public declaration has KDoc. The module runs in explicit API mode, so the compiler enforces
  the visibility part.
- No new dependency in the library module. Compose foundation, ui and animation only. No Material.
- A behaviour change comes with a test that would fail without it.

## Accessibility

Anything that adds motion must respect `LocalTactileMotion`, and anything that adds a gesture must
expose an accessibility action so TalkBack users are not locked out of it. Pull requests that skip
either will be sent back.

## Commits

Every commit is authored and committed by you: your own name and your GitHub address, on both the
author and the committer line, with no co-author trailer.

The `build` workflow checks the commits a push or a pull request adds, skipping merge commits, since
a merge commit is created by GitHub rather than by a person. It accepts the address both as GitHub
writes it in your profile and in the numeric-prefixed form GitHub uses for some commits.

Set the template once so the reminder is in front of you:

```bash
git config commit.template .gitmessage
```

Messages are Conventional Commits in the imperative: `feat: add spring presets`, not `Added springs`.
Say why the change is needed in the body, and what it costs if it is subtle.
