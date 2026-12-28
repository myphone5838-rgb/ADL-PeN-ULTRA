# ADL-PeN ULTRA (v2.0)

Android game-performance utility based on the original FpsTool project.

## UI & Theme
- Dark navy/black interface (`#050812` / `#0D1527`) with cyan, electric-blue, and purple neon accents.
- Animated multicolor lightning strokes in the hero banner.
- Grouped cards for game selection, performance tuning, smart tool toggles, action console, and live system console.
- Matching neon floating FPS overlay with color-coded FPS indicator (green / amber / red) and tap-to-toggle compact mode.

## What's New in v2.0
- **Live Shizuku status card**: Displays `AKTİF`, `İZİN GEREK`, or `KAPALI` in real time; tap to check or request permission.
- **Device telemetry strip**: Shows free RAM, battery percentage/temperature, and screen refresh rate (Hz) without requiring Shizuku. Tap to refresh.
- **Expanded game support**: Added Free Fire, Free Fire MAX, Standoff 2, Wild Rift, and Mobile Legends alongside PUBG Mobile variants, BGMI, and CoD Mobile.
- **Upgraded FPS overlay**: Neon dark pill design, battery % readout, color-coded FPS, safer touch handling, and tap to switch between full and compact (`⚡ 90 FPS`) mode.
- **Persistent tool preferences**: Remembers overlay, Do Not Disturb, and auto-brightness checkbox states.
- **Safety & UX fixes**: Added confirmation dialog before clearing game cache, guarded preset spinner against overwriting saved game profiles on launch, added timestamped console logs with a clear button, fixed `dp()` spacing in `gap()`, and ensured proper Shizuku listener and shell process cleanup.

## Safety / behavior note
The previous `am kill-all` command remains removed to avoid terminating unrelated applications.

## Build
Open the `FpsTool` folder in Android Studio, or run `gradle assembleDebug` with Android SDK configured. The GitHub Actions workflow also builds a debug APK on push or manual dispatch.

Requires Android 12+ (`minSdk 31`) and Shizuku for privileged operations. FPS/overlay behavior and game-setting support depend on the device, Android version, and game.
