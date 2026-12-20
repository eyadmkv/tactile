# Environment

Measured on the machine this was built on, 2026-12-20.

| Fact | Value |
| --- | --- |
| CPU | 1 vCPU |
| Memory | 1.9 GB total, no swap |
| Disk | 504 GB, 497 GB free |
| JDK | Temurin 17.0.21.1 |
| Android SDK | platforms 34, 36, 37.0, 37.1; build-tools 34.0.0 to 37.0.0 |
| KVM | absent, so no emulator |

Strategy that follows from it: build and unit-test locally, keep Gradle at `-Xmx700m` with no daemon
and the Kotlin compiler in process, and treat GitHub Actions as the authority for anything that needs
an emulator or a clean machine. A Gradle daemon with a 1 GB heap was killed mid-test on this box, so
the heap is deliberately small.

Preview clips are rendered on the JVM through Robolectric rather than an emulator. That is recorded
in docs/VERIFICATION.md, with what it can and cannot show.
