# Build Configuration Fix

Ensure `app/build.gradle.kts` includes:
```kotlin
dependencies {
    implementation("androidx.compose.ui:ui-text-google-fonts")
}
```
And place `app/src/main/res/values/font_certs.xml` into your `res/values/` folder (or use the zero-dependency fallback in `Type.kt` if you prefer not to configure downloadable font certs).
