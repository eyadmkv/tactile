# Haptics

Tactile plays every event through `View.performHapticFeedback` with a `HapticFeedbackConstants`
value. That path needs no `VIBRATE` permission, honours the system touch-feedback setting, and lets
the platform substitute a fallback when the device lacks the requested effect.

## Fallback chains

Each event has an ordered chain. The first entry is used when the API level allows it.

| Event | Preferred | Below that | Notes |
| --- | --- | --- | --- |
| Selection | `SEGMENT_TICK` (34) | `CLOCK_TICK` (21) | Both are deliberately subtle; they repeat. |
| Tick | `SEGMENT_FREQUENT_TICK` (34) | `CLOCK_TICK` (21) | Same. |
| ImpactLight | `VIRTUAL_KEY` (5) | none | Android has no impact vocabulary; a key click is the lightest constant. |
| ImpactMedium | `CONTEXT_CLICK` (23) | `VIRTUAL_KEY` | |
| ImpactHeavy | `LONG_PRESS` (3) | none | The heaviest constant Android offers for a single action. |
| Success | `CONFIRM` (30) | `CLOCK_TICK` | |
| Error | `REJECT` (30) | `LONG_PRESS` | |
| Warning | `CONTEXT_CLICK` (23) | `LONG_PRESS` | Android has no warning effect at any level, so this is always a fallback. |

`HapticCapabilities.eventsUsingFallback` reports which of these are on a fallback on the device in
hand, so an app can explain itself rather than guess.

## Where Android has no equivalent

iOS has impact soft and rigid styles, a prepared state, and a Core Haptics engine with continuous
parameters. Android has none of those as constants. Tactile does not pretend otherwise: soft and
rigid are not offered, `prepare()` is dropped, and continuous haptics are out of scope.

## Opt-in composed effects

`TactileHapticsConfig(useCustomEffects = true)` composes Android's haptic primitives for Success,
Warning and Error where the device supports them. That path needs the `VIBRATE` permission and API
30 or later; without either it falls back to the constants above rather than failing. The composed
patterns are short on purpose: Android's guidance is that long vibrations read as buzzy.

## Testing haptics

They cannot be tested off-device. `docs/DEVICE_RESULTS.md` collects real results, and the device
haptics report issue template is the way to add one.
