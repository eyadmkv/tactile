# How Tactile compares

A snapshot of the seven Compose motion and haptics projects Tactile is most often measured against,
taken on **21 December 2026**. Every claim below is linked to the page I read that day, unless it is
marked **unverified**. Nothing here comes from memory of these projects: several of the seven turned
out to be in a different state than a plan written from general knowledge would assume.

Two limits on this document:

- I did not build, run, or read the source of any of the seven. Claims about behaviour are claims
  about what the documentation states, not about what the code does at runtime.
- Maven Central and JitPack do not expose per-artifact download counts to me, so traction is judged
  from GitHub stars, release cadence, and whether a real artifact exists.

## 1. The seven at a glance

| Library | What it actually is | Distribution and latest version | Licence | Traction | Docs and demo |
| --- | --- | --- | --- | --- | --- |
| [compose-cupertino](https://github.com/alexzhirkevich/compose-cupertino) | iOS-look **widget and theme library** for Compose Multiplatform (buttons, switch, slider, date picker, nav bar, dialog, icons) | Maven Central `io.github.alexzhirkevich:cupertino` **0.1.0-alpha04**, published 2024-04-07 ([metadata](https://repo1.maven.org/maven2/io/github/alexzhirkevich/cupertino/maven-metadata.xml)) | Apache-2.0 (icons are Apple SF Symbols, separately licensed) | ~1,678 stars, 49 open issues, last push 2025-10-05 ([API](https://api.github.com/repos/alexzhirkevich/compose-cupertino)) | README video, per-component markdown pages with screenshots, no docs site |
| [Jindong](https://github.com/compose-jindong/jindong) | **Declarative haptics DSL** for Compose Multiplatform, keyed on Compose state | Maven Central `io.github.compose-jindong:jindong-compose` and `jindong-core` **1.1.0**, 2026-01-28 ([metadata](https://repo1.maven.org/maven2/io/github/compose-jindong/jindong-compose/maven-metadata.xml)) | Apache-2.0 | 168 stars, active (last push 2026-11-05), 4 open issues | Full docs site with guides and API reference: [compose-jindong.github.io/jindong](https://compose-jindong.github.io/jindong/) |
| [Pulsar (Software Mansion)](https://github.com/software-mansion/pulsar) | **Haptic SDK** with a large preset catalogue, a pattern composer and a realtime composer, across six platforms | Maven Central `com.swmansion:pulsar` **1.3.0**, 2026-08-10; `com.swmansion:pulsar-kmp` 0.1.0 ([metadata](https://repo1.maven.org/maven2/com/swmansion/pulsar/maven-metadata.xml)) | MIT | 480 stars, very active (last push 2026-12-17), companion app on both stores | Docs site with per-platform SDK guides, presets browsable with audio previews, [Pulsar Studio](https://docs.swmansion.com/pulsar/) |
| [notCupertinoSpring](https://github.com/nxoim/notCupertinoSpring) | **Spring constructors in SwiftUI vocabulary**, plus a tweaked overscroll effect. A sample, not a library | **No artifact.** JitPack's build API returns an empty set for the repo, so nothing was ever built there ([check](https://jitpack.io/api/builds/com.github.nxoim/notCupertinoSpring)) | Apache-2.0 | 7 stars, **archived**, last push 2025-07-31 | wasm playground at [nxoim.github.io/notCupertinoSpring](https://nxoim.github.io/notCupertinoSpring/); README says "FOR EDUCATIONAL PURPOSES ONLY" |
| [Compose-Symphony](https://github.com/jay3-yy/Compose-Symphony) | **Copy-paste motion samples**: bouncy click, damped drag, particle dissolve, celebration | **No artifact.** README says Maven Central publication is pending and tells you to clone it and `include(":compose-symphony")` | MIT | 8 stars, created 2026-01-24, last push 2026-01-25, single release 1.0.0 on 2026-01-25 | Chinese README (an English one exists), no docs site, no clips |
| [Velvet-Compose](https://github.com/sonms/Velvet-Compose) | **Two components**: a 3D wheel picker and a rating bar with spring animation and haptics | Maven Central `io.github.sonms:wheelpicker` and `io.github.sonms:ratingbar` **0.0.2**, 2026-08-07 ([metadata](https://repo1.maven.org/maven2/io/github/sonms/ratingbar/maven-metadata.xml)) | Apache-2.0 (per [POM](https://repo1.maven.org/maven2/io/github/sonms/ratingbar/0.0.2/ratingbar-0.0.2.pom)) | Last indexed at 6 stars; **the GitHub repo now 404s** (see below) | README with preview images and usage code; no docs site |
| [ExpressiveLab](https://github.com/mohdamaan1/JustForPixel-ExpressiveLab) | **Material 3 Expressive component set**: push button row, morphing icon button, floating nav bar, wavy and arc sliders, shape-morph loader, EQ icon, squircle card | Claims JitPack `com.github.ermohdamaan:expressivelab:1.0.0`; the coordinate did not resolve for me (**unverified**) | README claims MIT with a mandatory attribution clause; **no LICENSE file in the repo** (GitHub reports no licence) | 102 stars, created 2026-09-08, last push 2026-09-11 | README with a screenshot set; a demo APK attached to the release |

---

## 2. Capability matrix

"Documented" means the README, docs site or published API reference states it. A blank cell means the pages I read do not mention it; it is not proof that the code lacks it.

| Library | Spring spec API | Haptic API | Compose gesture / modifier primitives | Apple vocabulary | Previews or clips | Health signal |
| --- | --- | --- | --- | --- | --- | --- |
| compose-cupertino | Not documented as a public API (docs list themes and widgets only) | Not documented | No motion modifiers; ships a swipe-back transition module (`cupertino-decompose`) | No | Component screenshots and one README video | Last release 20 months ago, 49 open issues, third-party fork exists to support newer Compose Multiplatform |
| Jindong | No | Yes: `Haptic(duration, intensity)`, `Delay`, `Repeat`, `RepeatWithIndex`, four intensity steps plus `Custom` | Composable `Jindong(key) { ... }`, `JindongProvider` | No | Docs site with copyable snippets; no recorded clips | Active; 1.x already renamed its artifacts once |
| Pulsar | No | Yes, the deepest in the field: preset catalogue, discrete events with amplitude/frequency, continuous envelopes, realtime amplitude/frequency control for gestures, preloading and caching | No Compose API: `Pulsar(context)` plus imperative objects | Uses Core Haptics concepts (transient/continuous) but its own names | Audio previews of every preset on the docs site, companion app, Studio editor | Very active, corporate-backed, six platforms |
| notCupertinoSpring | Yes: `spring()`, `smooth(extraBounce)`, `spring(duration, bounce)`, `PhysicsBasedSpring.spring(response, dampingRatio)`, all returning `SpringSpec<T>` | No | Edited overscroll effect for a more iOS-like rubber band | Yes, SwiftUI names | wasm playground | Archived, no artifact, self-described educational code |
| Compose-Symphony | Implicit: `bouncyClickable(scaleDown)` with built-in specs described as "Apple Music / App Store" parameters | Not documented | `bouncyClickable`, `DampedDrag` with exponential resistance, `DissolveEffect`, `Celebration` | Claims Apple-tuned numbers, no vocabulary | No clips, no docs site | One day of commits, no artifact |
| Velvet-Compose | Internal to the rating bar's spring animation | Internal to the rating bar ("haptic feedback" in the component description) | Two widgets, no modifiers | No | Preview images | Repo unreachable today; artifacts still served by Maven Central |
| ExpressiveLab | Internal: a `TactileMotionTokens` theme file | Mentioned as a settings toggle in the demo app, not documented as a public API | Components only, no reusable modifiers | No (Material 3 Expressive) | Screenshot set and a demo APK | Single contributor, no licence file, version and tag disagree |

---

## 3. Profiles

### 3.1 compose-cupertino

The most visible name on the list, and the least relevant to Tactile's motion and haptics core. It is a Cupertino-flavoured **widget set**: `CupertinoTheme` plus buttons, switch, slider, date picker, dialog, navigation bar, activity indicator, scaffold and top app bar ([component docs](https://github.com/alexzhirkevich/compose-cupertino/blob/master/docs/Cupertino.md)). It also ships `cupertino-native` (UIKit wrappers), `cupertino-adaptive` (Cupertino or Material 3 depending on platform), `cupertino-icons-extended` (over 800 SF Symbols, with an explicit warning that the symbols are Apple-copyrighted) and `cupertino-decompose` (swipe-back page transitions).

API shape: `CupertinoTheme { ... }` at the root, then composables. Nothing in the documented surface is a spring spec or a haptic event, so it does not compete with Tactile directly, and it is not a source of motion parameters either.

Pain points: the last published release is **0.1.0-alpha04 from April 2024**, the repo's last push was October 2025, and there are 49 open issues. A third-party fork ([slanos/compose-cupertino](https://github.com/schott12521/compose-cupertino), 174 stars, its own docs site) exists specifically to keep it working with Compose Multiplatform 1.7+ and names the upstream bugs it fixes by issue number, which tells you the upstream lags the framework. Adopting it means adopting a whole theme and widget vocabulary, not one dependency.

### 3.2 Jindong

The closest thing on the list to Tactile's haptics design, and the one worth studying closely. Jindong turns haptic patterns into a Compose DSL keyed on state:

```kotlin
Jindong(count, playOnInitialComposition = false) {
    Haptic(100.ms)
    Delay(50.ms)
    Haptic(50.ms, HapticIntensity.STRONG)
}
```

Key changes cancel and restart playback, exactly like `LaunchedEffect` ([quick start](https://compose-jindong.github.io/jindong/docs/guide/quick-start)). It is split into `jindong-compose` and `jindong-core`, the latter usable without Compose ([getting started](https://compose-jindong.github.io/jindong/docs/guide/getting-started)). Intensities are `LIGHT`, `MEDIUM`, `STRONG`, `HIGH` and `Custom`, and `Repeat` / `RepeatWithIndex` handle patterns.

Pain points for an app author: it is **haptics only** (no motion at all), it requires the `VIBRATE` permission, and it sets a floor of Android API 26 / iOS 15 and Kotlin 2.3 or 2.4. It also renamed its artifacts between 1.0 and 1.1 (`jindong` became `jindong-compose` plus `jindong-core`), which every early adopter had to absorb. The repo now targets a 2.0 line with a migration guide while Maven Central still serves **1.1.0** as the newest artifact even though the repo carries a **1.1.1** tag from 2026-06-28 ([releases](https://api.github.com/repos/compose-jindong/jindong/releases), [metadata](https://repo1.maven.org/maven2/io/github/compose-jindong/jindong-compose/maven-metadata.xml)). That gap between tag and artifact is the kind of detail Tactile's release process should not reproduce.

### 3.3 Pulsar

The serious competitor, and not in the way the plan assumes. Pulsar is a haptics **SDK**, MIT licensed, from Software Mansion, at 480 stars and shipping several times a year across iOS, Android, React Native, Kotlin Multiplatform, Flutter and Web ([repo](https://github.com/software-mansion/pulsar), [version table](https://docs.swmansion.com/pulsar/sdk/overview/)).

What it does: a large catalogue of named presets (`hammer`, `dogBark`, `buzz`, `pulse`, `afterglow`, `coinDrop`, and on and on, the Android docs list well over a hundred), a `PatternComposer` for custom sequences built from discrete events with amplitude and frequency plus continuous amplitude/frequency envelopes, and a `RealtimeComposer` for gesture-driven feedback ([Android SDK](https://docs.swmansion.com/pulsar/sdk/android/)). It adds preloading and caching because first playback allocates a player and that latency is felt.

Two details are worth copying rather than competing with:

1. **Simulators have no haptics, so Pulsar synthesises audio from the pattern description and plays that instead**, on by default in debug builds. You can hear the shape of a haptic without a device ([testing on simulators](https://docs.swmansion.com/pulsar/sdk/overview/)).
2. It treats capability checks and fallbacks as first-class, and it ships a companion app on both stores plus a Studio editor so people can feel presets before choosing.

Pain points: it needs `VIBRATE`, it is not Compose-shaped (a `Context`-based `Pulsar` object with imperative calls, so nothing is a modifier), and its preset names are evocative rather than predictable, which is a discovery cost for someone who just wants "the system confirmation tick". For Tactile's purposes it is also very large: hundreds of presets against a need for six semantic events.

### 3.4 notCupertinoSpring

Seven stars, archived, and the most direct prior art for the "exact Apple spring parameters" idea. It exposes SwiftUI-shaped constructors that all return a Compose `SpringSpec<T>`:

```kotlin
spring()                                  // 500ms, 0 bounce
smooth(extraBounce = 0.3f)
spring(duration = 200.milliseconds, bounce = 0.3f)
PhysicsBasedSpring.spring(response = 0.2, dampingRatio = 0.6f)
```

It also edited the overscroll effect implementation "to feel more accurate" ([README](https://github.com/nxoim/notCupertinoSpring)). It is archived, has no published artifact, no tests claimed, and says of itself: "NOT (or perhaps yes) PRODUCTION READY CODE. FOR EDUCATIONAL PURPOSES ONLY."

That is the honest state of the field: the parameter mapping Tactile plans to make its differentiator has been published once, by one person, for fun, and then abandoned.

### 3.5 Compose-Symphony

A Chinese-language Compose library extracted from a Bilibili client, created and pushed within two days in January 2026, with one 1.0.0 release and no artifact. It offers `bouncyClickable(scaleDown = 0.92f)`, `DampedDrag` with "exponential resistance" for an iOS scroll feel, an OpenGL particle dissolve, and a celebration effect, and it claims "Apple Music / App Store" spring parameters baked in, exposed as named specs such as `iOSSpringSpecs.ButtonPress` ([Chinese README](https://github.com/jay3-yy/Compose-Symphony), [English README](https://github.com/jay3-yy/Compose-Symphony/blob/main/README_EN.md)).

It is a sample repo, not a competitor: 8 stars, no publication, no docs site, no tests mentioned, and its scope mixes motion with particle effects, which is a different product. The useful signal is the claim about Apple-tuned defaults: another project already markets that phrase, so Tactile needs the numbers and the verification behind it, not the phrase.

### 3.6 Velvet-Compose

Two components: an iOS-style 3D wheel picker with infinite scroll, and a rating bar with spring animation and haptic feedback. Published properly to Maven Central as `io.github.sonms:wheelpicker` and `io.github.sonms:ratingbar`, version 0.0.2, with a complete POM (SCM, developer, Apache-2.0, Compose BOM 2026.04.01, Kotlin 2.0.21, minSdk 24) ([POM](https://repo1.maven.org/maven2/io/github/sonms/ratingbar/0.0.2/ratingbar-0.0.2.pom)).

**The repository is not reachable today.** `https://github.com/sonms/Velvet-Compose` and the GitHub API both returned 404 to me on 21 December 2026, twice, while Maven Central still serves 0.0.2 from 2026-08-07 and the POM still points at that URL. A mirror of the README and GitHub's topic pages still index it (last seen at 6 stars, updated October 2026). I could not establish whether the repo was deleted, renamed or made private, so treat its status as **unverified beyond "the documented URL is dead"**.

Lesson for Tactile: a published artifact without a live source repository is a dead end for anyone who hits a bug. Maven Central keeps serving it; nobody can fix it.

### 3.7 ExpressiveLab

The newest and the loudest. A Material 3 Expressive component set with a polished README, a demo APK, and 102 stars in three months. Components include `ExpressivePushButtonRow` (neighbour-push physics), `MorphingIconButton`, `ExpressiveFloatingBottomBar`, `ExpressiveWavySlider`, `ExpressiveArcSlider`, `ExpressiveShapeMorphLoadingIndicator`, `PlayingEqIcon` and `ExpressiveCard`, plus `TactileMotionTokens` and an `AbsoluteSmoothCornerShape` ([README](https://github.com/mohdamaan1/JustForPixel-ExpressiveLab)).

Its packaging is a cautionary tale, and it is worth reading closely because it is the most likely shape of a competitor Eyad would be compared to:

- There is **no LICENSE file** in the repository (GitHub's API reports no licence), while the README claims MIT and adds a "Mandatory Attribution Policy" requiring credit in every consumer's README.
- `expressivelab/build.gradle.kts` hardcodes `groupId = "com.github.ermohdamaan"`, `artifactId = "expressivelab"`, `version = "1.0.0"`, while the repo owner is `mohdamaan1` and tags run to `v1.2.0` ([build file](https://raw.githubusercontent.com/mohdamaan1/JustForPixel-ExpressiveLab/master/expressivelab/build.gradle.kts), [tags](https://api.github.com/repos/mohdamaan1/JustForPixel-ExpressiveLab/tags)).
- The release page is titled v1.2.0 but points at tag v1.0.0 ([releases](https://github.com/mohdamaan1/JustForPixel-ExpressiveLab/releases)).
- The documented JitPack coordinate `com.github.ermohdamaan:expressivelab:1.0.0` did not return an artifact to my fetch (**unverified** whether it resolves for a real Gradle build).

None of that is about motion quality, which I did not test. It is about the trust surface: no licence, coordinates that do not match the repo, version numbers that disagree with tags. Tactile's plan already fixes all of this (Apache-2.0 with NOTICE, explicit API mode, binary compatibility baseline, version from the git tag, a JitPack check workflow). That discipline is a differentiator in a field where the loudest new entrant gets four of those five wrong.

---

## 4. What the plan gets wrong about the field

Three corrections, in order of importance.

**1. These seven are not one category.** Four of them are widget or component libraries with motion inside (compose-cupertino, Velvet, ExpressiveLab, partly Compose-Symphony), two are haptics-only (Jindong, Pulsar), and one is an archived spring experiment (notCupertinoSpring). **None of the seven ships springs and haptics together as a motion kit.** The closest combined offer in the wider field is a one-day-old sample repo. That is the actual opportunity, and also the actual risk: nobody has demonstrated demand for the combined thing, so "springs plus haptics plus modifiers in one dependency" has to earn its audience rather than take one from a competitor.

**2. "Exact Apple spring parameters" is not a differentiator by itself.** notCupertinoSpring already published the mapping in SwiftUI vocabulary, and Compose-Symphony already markets "Apple Music / App Store spring specs". What neither has is verification: a formula in the docs, a test asserting 157.9 and 17.6, a stated difference from Apple's solver. I recomputed the plan's numbers and they are right: response 0.5 s with bounce 0.3 means damping ratio 0.7, stiffness `(2π/0.5)² = 157.91`, damping `4π(0.7)/0.5 = 17.59`. The differentiator is the evidence, not the claim.

**3. Pulsar is the competitor that sets the bar for haptics, and it is not beatable on breadth.** 480 stars, MIT, six platforms, a preset catalogue in the hundreds, a companion app, a Studio editor, audio simulation for simulators, and a corporate maintainer. Tactile should not try. Its opening is the opposite end: six semantic events, no permission, no catalogue, tiny.

---

## 5. What Tactile should deliberately do differently

**Do not ship a preset catalogue.** Pulsar owns that with six platforms and an editor. Tactile's six events (`Selection`, `Tick`, `Impact` light/medium/heavy, `Success`, `Warning`, `Error`) are a vocabulary, not a library of feelings. Say so in the README, and let people who want `dogBark` go to Pulsar.

**Do not require the `VIBRATE` permission.** Both serious haptics libraries on this list require it (Jindong and Pulsar both instruct you to declare it). Tactile's plan uses `View.performHapticFeedback`, which needs no permission and goes through the user's own touch-feedback setting: the API's own flags exist to opt out of the global and per-view settings, and since Android 13 `FLAG_IGNORE_GLOBAL_SETTING` is deprecated because only privileged apps may ignore user settings ([HapticFeedbackConstants](https://developer.android.com/reference/android/view/HapticFeedbackConstants)). That is a real, checkable difference: no permission, and the system setting is respected by default. It should be in the README's first screen, not in a footnote.

**Treat previews as the product, because nobody on this list has them.** compose-cupertino has a README video and component screenshots. Velvet has preview images. ExpressiveLab has a screenshot set. Compose-Symphony has nothing. Not one of the seven ships a recorded clip beside its code, and none has an interactive spring explorer on the web. The plan's clip renderer, code tabs and browser spring lab are the least contested part of the whole design and should be built before `TactileSheet` is even discussed.

**Make accessibility part of the motion API, not a docs page.** None of the seven documents TalkBack custom actions for gesture-driven components in the pages I read, and none documents reduce-motion handling. A swipe-to-dismiss that exposes a "Dismiss" accessibility action, and springs that collapse to `snap()` when animator duration scale is zero, are things this field currently does not do.

**Keep the size promise visible.** Every competitor's pain point on this list is scope: a whole theme and widget set (cupertino), a pattern engine plus caching plus preloading (Pulsar), a DSL plus two modules plus a migration guide (Jindong), particle effects inside a motion library (Compose-Symphony). "One Compose dependency, four modifiers, six events" is a claim the others cannot make, and it should be measured, not asserted: publish the AAR size and the dependency list.

---

## 6. What Tactile should copy, because the alternative is already right

**Jindong's state-keyed trigger.** `Jindong(count) { Haptic(100.ms) }` reads like intent, restarts when the key changes, and cancels like `LaunchedEffect`. Tactile's planned API is imperative (`TactileHaptic.ImpactLight`), which is right for a click handler but leaves the declarative case unserved. A small composable overload that fires on a key change, with the same `playOnInitialComposition` escape hatch, costs little and matches the closest prior art.

**Jindong's module split.** `jindong-core` without Compose, `jindong-compose` with it. Tactile's `HapticSink` injection is the same instinct; making it two artifacts rather than one makes it testable and honest about what depends on Compose.

**Pulsar's audio fallback for simulators.** This is the single most useful idea on the list for Tactile's stated problem: haptics cannot be verified without hardware, and every haptic claim stays "unverified on hardware" until I test it. Pulsar generates a tone from the pattern's amplitude, frequency and duration so a developer can hear the shape in a simulator or emulator ([overview](https://docs.swmansion.com/pulsar/sdk/overview/)). A debug-only "haptic bench with sound" in the demo app would let me, and anyone reading the docs site, evaluate the patterns before touching a phone. Credit Pulsar for the idea in the docs.

**Pulsar's capability honesty.** `Vibrator.hasVibrator()` and primitive support checks, graceful fallback when unsupported, and a warning instead of a crash when permission is missing. Tactile's `capabilities` readout already does this; copy the shape of it, including the "we skipped it and told you why" behaviour.

**notCupertinoSpring's vocabulary.** `spring(duration, bounce)`, `smooth(extraBounce)`, `PhysicsBasedSpring.spring(response, dampingRatio)`. These are the words SwiftUI developers search for, and the plan's `from(duration, bounce)` and `of(response, damping)` already match them. Do not invent new parameter names; invent better defaults and better docs.

**Velvet's publishing discipline, minus its fate.** Its POM is complete and correct (SCM, developer, licence, dependency versions pinned to a BOM), which is more than most of this list manages. Copy the POM. Do not copy the outcome of a repository that can vanish while its artifacts keep being downloaded: keep the source, the tag and the artifact pointing at each other, which the plan's `jitpack-check` workflow and tag-derived version already enforce.

---

## 7. Three libraries the plan's list missed

The plan named seven, and the seven are real, but the field moved since that list was written. These three matter more than at least three of the seven:

- **[Detent](https://github.com/TomAs-1226/Detent)** (MIT, created 2026-09-13): springs converted between SwiftUI, Compose, Material 3, Flutter, Motion and CSS, a preset catalogue of about 110 constants each with a source and a confidence level, an interactive lab, an MCP server and a Claude Code plugin. Zero stars, and its README begins with the word "test", so it is not a rival product. It is, however, exactly the reference Eyad would want when justifying spring numbers: sourced presets with confidence levels is the documentation standard Tactile's `docs/MOTION.md` should aim past.
- **[Hapture](https://github.com/Sha547/hapture)** (Apache-2.0, 4 stars, created 2026-09-25): an Android app for tuning springs by feel on a real phone, with fourteen touchable interactions, a settle-time and overshoot readout, self-fixing checks, and **export to Compose including the gesture handling**. This is Tactile's demo app, shipped by someone else first, as an app rather than a library. Worth reading before building the motion lab.
- **[multihaptic](https://github.com/xfqwdsj/multihaptic)** (MIT, 26 stars, created 2025-07-14): a Kotlin Multiplatform haptics wrapper split into `multihaptic-core`, `multihaptic-compose`, `multihaptic-android-dsl` and `multihaptic-apple-corehaptics-dsl`. Smaller and less documented than Jindong or Pulsar, but it is a third library in a space the plan treats as having two, and it has reached the same core-plus-Compose module split independently.

Not named by the plan and not a library: [vawe.dev/springs](https://vawe.dev/springs) publishes 25 spring presets as CSS `linear()` with stiffness and damping read from each library's own source, and [dev-hkm/apple-motion](https://github.com/dev-hkm/apple-motion/blob/HEAD/SKILL.md) carries a SwiftUI-to-Compose preset table. Both are useful cross-checks for `docs/MOTION.md`; neither is a dependency.

---

## 8. Unverified

Listed so the build agent does not treat any of it as established:

- **Download counts** for any artifact on this list. Neither Maven Central nor JitPack exposes them to me. Stars are the only traction number here, and they drift.
- **Velvet-Compose's current status.** The documented GitHub URL 404s as of 21 Dec 2026; whether the project was deleted, renamed or made private is unknown, and its star count is from an index, not from the repo.
- **ExpressiveLab's JitPack coordinate.** `com.github.ermohdamaan:expressivelab:1.0.0` returned no artifact to my fetch. A real Gradle resolution could still succeed or fail; I did not build a consumer project.
- **Pulsar's exact preset count.** The Android docs list well over a hundred presets; I did not count them, and the newsletter figure of "150+" comes from a third-party summary.
- **Reduce-motion and accessibility behaviour** for all seven. Absence from the pages I read is not evidence of absence in the code.
- **Runtime behaviour of any library.** I read documentation and metadata, not source, and built nothing.
- **Jindong 1.1.1 on Maven Central.** The tag exists (2026-06-28); Central's metadata still lists 1.1.0 as newest (2026-01-28).

---

## 9. Sources read

Repositories and metadata (GitHub API and pages, Maven Central metadata, POMs, JitPack):

- https://github.com/alexzhirkevich/compose-cupertino, https://github.com/alexzhirkevich/compose-cupertino/blob/master/docs/Cupertino.md, https://repo1.maven.org/maven2/io/github/alexzhirkevich/cupertino/maven-metadata.xml, https://api.github.com/repos/alexzhirkevich/compose-cupertino/releases
- https://github.com/compose-jindong/jindong, https://compose-jindong.github.io/jindong/docs/guide/getting-started, https://compose-jindong.github.io/jindong/docs/guide/quick-start, https://repo1.maven.org/maven2/io/github/compose-jindong/jindong-compose/maven-metadata.xml, https://api.github.com/repos/compose-jindong/jindong/releases
- https://github.com/software-mansion/pulsar, https://docs.swmansion.com/pulsar/, https://docs.swmansion.com/pulsar/sdk/overview/, https://docs.swmansion.com/pulsar/sdk/android/, https://repo1.maven.org/maven2/com/swmansion/pulsar/maven-metadata.xml, https://repo1.maven.org/maven2/com/swmansion/pulsar-kmp/maven-metadata.xml
- https://github.com/nxoim/notCupertinoSpring, https://jitpack.io/api/builds/com.github.nxoim/notCupertinoSpring, https://nxoim.github.io/notCupertinoSpring/
- https://github.com/jay3-yy/Compose-Symphony, https://api.github.com/repos/jay3-yy/Compose-Symphony/releases
- https://github.com/sonms/Velvet-Compose (404 on check), https://repo1.maven.org/maven2/io/github/sonms/ratingbar/maven-metadata.xml, https://repo1.maven.org/maven2/io/github/sonms/wheelpicker/maven-metadata.xml, https://repo1.maven.org/maven2/io/github/sonms/ratingbar/0.0.2/ratingbar-0.0.2.pom, README via mirror https://ithub.global.ssl.fastly.net/sonms/Velvet-Compose
- https://github.com/mohdamaan1/JustForPixel-ExpressiveLab, https://github.com/mohdamaan1/JustForPixel-ExpressiveLab/releases, https://raw.githubusercontent.com/mohdamaan1/JustForPixel-ExpressiveLab/master/README.md, https://raw.githubusercontent.com/mohdamaan1/JustForPixel-ExpressiveLab/master/expressivelab/build.gradle.kts, https://api.github.com/repos/mohdamaan1/JustForPixel-ExpressiveLab/tags

Adjacent work:

- https://github.com/TomAs-1226/Detent, https://github.com/Sha547/hapture, https://github.com/xfqwdsj/multihaptic, https://vawe.dev/springs, https://github.com/dev-hkm/apple-motion/blob/HEAD/SKILL.md

Platform reference:

- https://developer.android.com/reference/android/view/HapticFeedbackConstants (API levels: `CONFIRM` and `REJECT` 30, `SEGMENT_TICK`, `SEGMENT_FREQUENT_TICK`, `GESTURE_THRESHOLD_ACTIVATE` and `TOGGLE_ON` 34, `CLOCK_TICK` 21, `FLAG_IGNORE_GLOBAL_SETTING` deprecated in 33)
