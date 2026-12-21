# Module Tactile

Apple-calibrated springs, semantic haptics and tactile gesture modifiers for Jetpack Compose.

Start with `TactileSpring` for motion, `HapticPattern` for what a haptic event plays, and
`TactileRoot` for the app-level wiring that applies the system motion setting and your haptics
policy everywhere.

# Package com.eyadmkv.tactile

Springs and the interaction modifiers: press scale, click, drag, swipe to dismiss and overscroll.

# Package com.eyadmkv.tactile.haptics

The haptic vocabulary, the sink interface, the pattern that describes what an event plays, and the
composition locals that provide them.

# Package com.eyadmkv.tactile.motion

The reduce-motion resolution that the spring modifiers and `TactileRoot` share.
