# Device test checklist

No item below is verified yet. Run it on a physical Android device and record the results in
`docs/DEVICE_RESULTS.md`. Emulator and Robolectric results cannot establish how a haptic feels.

## Record the device

- Manufacturer and model:
- Android version:
- API level:
- Build number:
- Haptic actuator, if known (LRA / ERM / unknown):
- System touch feedback: on / off
- Animator duration scale: 1x / 0x
- Date tested:

## Haptic events

Run each event from the demo's Haptics bench at least three times. Record whether feedback was felt,
whether the event was distinct from the others, and whether the capability panel reports a fallback.

- [ ] Selection
- [ ] Tick
- [ ] ImpactLight
- [ ] ImpactMedium
- [ ] ImpactHeavy
- [ ] Success
- [ ] Warning
- [ ] Error
- [ ] Disable haptics in the bench. Confirm that no event is felt.
- [ ] Turn off Android touch feedback. Confirm that the View path respects the system setting.
- [ ] Enable the no-vibrator preview. Confirm that the UI explains the absence of hardware feedback.

## Motion and interaction

- [ ] Press a tactileClickable element repeatedly. Confirm the scale settles and the click fires once.
- [ ] Press and drag away before release. Confirm no click fires and the scale returns.
- [ ] Drag across every anchor. Confirm one Tick per crossed anchor and correct settling.
- [ ] Swipe past the dismissal threshold. Confirm dismissal and the accessibility action.
- [ ] Pull a scroll container past its edge and release. Confirm rubber-band return.
- [ ] Enable Android's Remove animations setting. With TactileRoot present, confirm spring motion becomes a snap.
- [ ] Set the animator duration scale back to 1x. Confirm spring motion returns.
- [ ] Repeat press, drag and dismiss using TalkBack actions where available.
- [ ] Repeat the interactions with touch feedback disabled. Visual and semantic outcomes must remain clear.

## Report

For each event and interaction, write the observed result, whether it differed from another device,
and any issue that can be reproduced. Do not generalise a result from one model to Android as a whole.
