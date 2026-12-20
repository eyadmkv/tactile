# Security policy

Tactile is a Jetpack Compose library for springs, haptics and interaction modifiers. It makes no
network requests, stores nothing, and its manifest declares no permissions and no components, so most
of what a security policy usually covers does not apply here. What does apply is worth reporting:
a crash reachable from the public API, a haptic that plays when the user or the app turned haptics
off, a gesture that leaves TalkBack with no way through, or a dependency that should not be in the
published artifact.

## Supported versions

The project is pre-1.0 and the API changes between minor versions. One line is supported: the newest
release.

| Version | Supported |
| --- | --- |
| 0.x, newest release | Yes |
| Any earlier 0.x release | No |
| `main` | Development branch, not a release |

There is no 1.x line yet. A fix goes into the next release from `main`; earlier versions are not
patched, because one person maintains this and the API is still moving. Pin the newest version, and
read CHANGELOG.md before upgrading: a breaking change between 0.x versions is allowed, and it is
recorded there.

## Reporting a vulnerability

Report privately through GitHub. Open the repository's **Security** tab and choose **Report a
vulnerability**. That opens a private advisory draft only the maintainer can see, and the
conversation stays there until an advisory is published.

Please do not open a public issue, and do not describe the problem in a pull request, a commit
message or a discussion before it is fixed. A public issue tells everyone where to look while there
is still nothing to upgrade to.

A useful report has:

- the version or commit, the Compose version, and the Android version and device;
- the smallest snippet that shows the problem, and what you expected instead;
- what an attacker or a careless caller can actually do with it, and on which Android versions;
- whether you want to be named in the advisory and the release notes.

## What to expect

This is one person's project, maintained in spare time, so these are targets rather than a service
level:

- an acknowledgement within 5 working days;
- an assessment within 10 working days: whether it is a vulnerability, how serious it is, and what
  the fix looks like;
- the fix in the next release, with the advisory published at the same time;
- credit in the advisory and the release notes, unless you ask not to be named.

Disclosure is coordinated: 90 days from the report, or sooner if a fix ships first. If the fix is
going to take longer than that, you will hear why before the deadline rather than after it. If the
problem turns out to be in Compose, Android or another dependency rather than in Tactile, the reply
will say so and point at where it belongs, so you do not have to file it twice.

## Out of scope

- **How a haptic feels on a particular phone.** ERM motors, LRA actuators and phones with neither
  produce different feedback, and Tactile promises a defined fallback chain, not identical feel.
  Results from real devices are collected in docs/DEVICE_RESULTS.md.
- **Motion that does not match iOS exactly.** Tactile matches Apple's spring parameters, not their
  solver. docs/MOTION.md says why.
- **Missing features.** No Material components, no Cupertino widgets, no page transitions, no Compose
  Multiplatform. The non-goals in the README are the scope of the library, not a defect in it.
- **A missing `VIBRATE` permission with `useCustomEffects = true`.** That path needs the permission
  and API 30 or later, and the library falls back to a platform constant instead of crashing.
  docs/HAPTICS.md has the chain.
- **Extreme spring parameters chosen by the caller.** A stiffness of a million, or zero damping, is a
  programming error in the app that passed it, not a vulnerability in the library.
- **Bugs in an app that uses Tactile**, including accessibility regressions in that app's own
  screens. Those belong to the app.
- **Problems in Compose, Android or the platform itself.** Those go to Google. Say so if Tactile's
  use of them makes the problem worse, and it will be treated as in scope.
- **Conduct.** That is CODE_OF_CONDUCT.md, not this file.
