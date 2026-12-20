# Motion: what is the same as Apple and what is not

Apple describes a spring by a response in seconds and a damping ratio. Compose takes a damping ratio
and a stiffness. With unit mass they are the same system:

```
stiffness = (2 * PI / response) ^ 2
damping   = 4 * PI * dampingRatio / response
```

Apple documents the conversion by example: `Spring(duration: 0.5, bounce: 0.3)` is stiffness 157.9,
damping 17.6. `TactileSpring` reproduces both figures, and the unit tests assert them.

What differs:

- Compose stops an animation when the remaining distance falls under a visibility threshold (0.01 by
  default) instead of integrating a settling model, so it can end marginally earlier.
- Apple's `blendDuration` has no equivalent. Compose keeps velocity across a retarget, which is the
  part that matters for gestures.
- iOS 17's `bounce` is the damping ratio inverted: `1 - bounce` for bounce 0 or greater, and
  `1 / (1 + bounce)` below 0. `TactileSpring.from(duration, bounce)` uses that mapping.
