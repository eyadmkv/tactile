# Tactile

Native-feeling motion for Jetpack Compose: springs calibrated to Apple's numbers, haptics that map onto what Android can actually do, and the four interactions I kept rewriting in my own apps.

I build Android apps and I kept hand-rolling the same thing: a spring that feels like iOS, a haptic that does not buzz, a press that springs back, a sheet that drags properly. Compose gives you `spring(dampingRatio, stiffness)` and stops there. The numbers in it are Material's, not Apple's, and the gesture work is on you every time.

Tactile is that work, done once.

```kotlin
implementation("com.github.eyadmkv:tactile:0.1.0")
```

More soon.
