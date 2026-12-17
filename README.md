# AirPods Pro Control (Android 17 or later / Unrooted Android 17+ Devices)

Clean-room Kotlin + Jetpack Compose Android app that simulates the iOS AirPods Pro experience on unrooted **Android 17** (and Pixel Android 16 QPR3+) using Apple's reverse-engineered **AACP over Classic Bluetooth L2CAP (PSM `0x1001`)** and **Apple Continuity BLE (`0x004C`)**.

## Features Included
- **Live 1% Battery Rings** for Left Pod, Right Pod, and Case (with charging indicator)
- **iOS-Style Noise Control Switcher**: Off, Transparency, Adaptive Audio, Noise Cancellation (ANC)
- **Conversation Awareness** toggle + **Adaptive Audio Noise Filtering** slider (0–100%)
- **Automatic Ear Detection**: pauses media when you remove an AirPod and resumes when placed back in ear
- **Stem Press-and-Hold Customization**: choose which listening modes cycle on long-press
- **iOS Case-Open Bottom Popup**: triggers via BLE `0x004C` proximity packets when you flip the lid open
- **Android 17 Quick Settings Tile**: cycle ANC / Transparency / Adaptive / Off right from your Quick Settings shade
- **Built-in Simulator Mode**: preview the full iOS UI and popup immediately without pairing

## How to Build the Installable APK

### Option 1: Build Automatically in the Cloud via GitHub Actions (No Android Studio Needed)
1. Create a new GitHub repository and upload/push this folder.
2. Open the **Actions** tab -> click **Build AirPodsProControl APK** -> **Run workflow**.
3. Wait ~2 minutes for the build and protocol unit tests to pass.
4. Download **AirPodsProControl-debug-apk** from Artifacts, unzip `app-debug.apk`, transfer to your Pixel 11 Pro, and install.

### Option 2: Build Locally in Android Studio or CLI
1. Open the `AirPodsProControl` folder in **Android Studio** (JDK 17+).
2. Click **Build -> Build Bundle(s) / APK(s) -> Build APK(s)** (or run `gradle assembleDebug` if Gradle 8.11+ is installed).
3. Install the generated APK at `app/build/outputs/apk/debug/app-debug.apk` via ADB:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## Protocol Notes
- Classic BR/EDR L2CAP socket uses `HiddenApiBypass` (`org.lsposed.hiddenapibypass:hiddenapibypass:6.2`) to invoke `BluetoothDevice.createL2capSocket(0x1001)`.
- Android 17 fixes the AOSP L2CAP stack bug that previously required root/Xposed on older Android versions.
- Pair your AirPods Pro in Android Bluetooth Settings first so A2DP is active, then tap **Connect AirPods Pro** in the app.
