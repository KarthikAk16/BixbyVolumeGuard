# Bixby Volume Guard (Galaxy S/Note 8,9,10)

An Android utility built for Samsung Galaxy S/Note 8,9,10 devices with a **broken physical Volume button module** (where the Bixby button still works). No root required.

## What It Solves

1. **Replaces the broken Volume buttons with the Bixby button**
   - Pressing the Bixby button pops up the Samsung floating **Sound Bar** (or toggles Media Mute/Unmute).
   - Includes **Bixby Direct Mode** so pressing Bixby opens *only* the Sound Bar without showing the settings menu.
2. **Stops Phantom Presses & Sudden Volume Spikes**
   - **Key Blocker (`AccessibilityService`)**: Intercepts and blocks broken physical `Volume Up`, `Volume Down`, and `Mute` hardware key events.
   - **Background Spike Guard (`ForegroundService`)**: Protects against sudden volume jumps even when the screen is off, with configurable **Max Safe Caps** and optional **Strict Lock**.

## Setup on Galaxy Note 9

1. Install the APK (or build & run in Android Studio).
2. Open **Bixby Volume Guard** → tap **Accessibility Settings** → **Installed services** → enable **Bixby Volume Guard (Key Blocker)**.
3. Open **Phone Settings → Advanced features → Bixby key → Single press to open app** → select **Bixby Volume Guard**.
4. *(Recommended)* Turn on **Bixby Direct Mode** inside the app so pressing the Bixby button opens only the Sound Bar.
   - To reopen the settings menu later, tap the **Volume Guard Active** notification or long-press the app icon → **Open Settings**.

## Credits

Created by Karthik with AI assistance from Antigravity.
