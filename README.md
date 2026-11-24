# ReelShield 🛡️ - Anti-Doomscroll Blocker for Android

**ReelShield** is a specialized Android application designed to break your doomscrolling habit. It monitors your short-form video consumption (YouTube Shorts, Instagram Reels, Facebook Reels, and TikTok) and enforces a strict daily quota (e.g., **5 swipes/day** or **5 minutes/day**).

Once your daily allowance is exhausted, ReelShield immediately **ejects you back to your home screen** and displays an intervention alert to help you regain focus.

---

## ✨ Features

- 🛑 **Targeted Detection**: Only blocks vertical short-form video feeds (**YouTube Shorts**, **Instagram Reels**, **Facebook Reels**, **TikTok**). Regular YouTube long-form videos, Instagram Direct Messages, and feeds remain fully usable!
- 🎚️ **Customizable Quota Modes**:
  - **Swipe Limit Mode**: Set a strict daily scroll count (e.g. 5 swipes). Every vertical scroll in a Reels/Shorts feed consumes 1 credit.
  - **Time Limit Mode**: Set a daily time budget (e.g. 5 minutes/day).
  - **Zero Tolerance Mode**: Instantly blocks and kicks you out the second a Reel or Short opens.
- ⚡ **Auto-Ejection Engine**: Executes accessibility actions (`GLOBAL_ACTION_BACK` & `GLOBAL_ACTION_HOME`) along with tactile haptic feedback to break dopamine loops.
- 🧘 **Intervention Screen**: When your limit is reached, a clean alert reminds you to step back to reality.
- ⏱️ **Emergency Snooze**: A 5-minute cooldown button if you genuinely need to view something urgent.
- 📊 **Daily Statistics & Midnight Reset**: Tracks today's swipes, time spent, and number of doomscroll traps avoided. Automatically resets at midnight.

---

## 📱 Project Structure

```
BLOCK SHORTS/
├── app/
│   ├── src/main/
│   │   ├── java/com/reelshield/app/
│   │   │   ├── ReelShieldApp.kt               # Application entry point
│   │   │   ├── data/
│   │   │   │   └── PreferenceManager.kt       # Persistent quota & daily usage tracking
│   │   │   ├── service/
│   │   │   │   ├── DetectorEngine.kt          # Deep UI view tree inspection for Shorts/Reels
│   │   │   │   └── ShortsBlockerAccessibilityService.kt # Accessibility event listener & auto-ejector
│   │   │   ├── ui/
│   │   │   │   ├── MainActivity.kt            # Control panel & quota sliders
│   │   │   │   └── InterventionActivity.kt    # Breakout modal when limit exceeded
│   │   │   └── receiver/
│   │   │       └── BootReceiver.kt            # Daily reset verification on reboot
│   │   ├── res/
│   │   │   ├── layout/                        # Clean Material 3 UI layouts
│   │   │   ├── values/                        # Dark theme colors, strings, styles
│   │   │   └── xml/accessibility_service_config.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/
├── build.gradle.kts
└── settings.gradle.kts
```

---

## 🚀 How to Build & Install on Your Phone

### Option 1: Open in Android Studio (Recommended)
1. Install [Android Studio](https://developer.android.com/studio) if not already installed.
2. Open Android Studio, click **File > Open**, and select this folder: `c:\Games\BLOCK SHORTS`.
3. Connect your Android phone via USB with **USB Debugging** enabled in Developer Options.
4. Click the green **Run (▶)** button at the top toolbar.
   - Alternatively: Click **Build > Build Bundle(s) / APK(s) > Build APK(s)**. Once generated, locate the `.apk` in `app/build/outputs/apk/debug/` and transfer it to your phone.

### Option 2: Build from Terminal
If you have the Android SDK command-line tools configured:
```powershell
.\gradlew assembleDebug
```
The compiled APK will be at:
`app\build\outputs\apk\debug\app-debug.apk`

---

## ⚙️ Essential Phone Setup (First Launch)

Because Android protects user privacy, accessibility services require one-time manual activation:

1. **Enable Accessibility Service**:
   - Open **ReelShield** on your phone.
   - Tap **"Enable in Settings"** (or go to your phone's **Settings > Accessibility > Downloaded Apps / Installed Services**).
   - Tap **ReelShield** and toggle the switch to **ON**.
   - Tap **Allow**.

2. **Allow "Display over other apps" (Appear on top)**:
   - Needed for the Intervention screen to pop up instantly when you hit your limit.
   - Go to **Settings > Apps > ReelShield > Display over other apps > Allow**.

3. **Battery Optimization Exemption (Samsung, Xiaomi, OnePlus, Vivo, Oppo)**:
   - Chinese manufacturer skins (MIUI, ColorOS, OxygenOS, OneUI) aggressively kill background accessibility services to save battery.
   - In your phone's **Settings > Apps > ReelShield > Battery**: set to **"Unrestricted"** or turn off **"Battery Saver"**.
   - For Xiaomi/MIUI: Enable **Autostart** for ReelShield.

---

## 🔒 Privacy & Safety
- **Zero Internet Access**: ReelShield does not request the `INTERNET` permission in its Android Manifest. Your data, screen contents, and statistics **never leave your device**.
- **No Keystroke Logging**: The accessibility service only inspects view container IDs (e.g. `reel_player_overlay`, `clips_viewer`) to recognize short-form video layouts.
