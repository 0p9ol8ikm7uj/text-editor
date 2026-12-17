# LiquidText — Offline Liquid Glass Text Editor (Android)

A lightweight, 100% offline Android text editor built with **Kotlin + Jetpack Compose** featuring a modern **Liquid Glass** UI.

## Features
- **Liquid Glass Design**: Animated fluid mesh backdrop, frosted translucent surfaces, specular sheen, refractive borders, and real Android 12+ Gaussian background blur behind dialogs.
- **Two Save Modes**:
  - **Rewrite Original File**: Overwrites the opened file directly in place (`wt` truncate mode).
  - **Save as New File**: Keeps the original file untouched and saves a copy anywhere you choose.
- **100% Offline**: Zero `INTERNET` permission in `AndroidManifest.xml`.
- **Dark & Light Modes**: Instant toggle, remembered locally.
- **Simple & Practical**: Undo/Redo stack, live word/line/character counter, font size adjustment, Monospace/Sans toggle, RTL/LTR text support, and Android "Open With" integration.

## How to Build the APK

### Method 1: GitHub Actions (No Android Studio needed)
1. Create a new repository on GitHub (public or private) and upload all files from this folder.
2. Go to the **Actions** tab and run **Build LiquidText APK** (or it starts automatically on push).
3. Download **LiquidText-Release-APK** from the Artifacts section and install `app-release.apk` on your Android phone.

### Method 2: Android Studio (Local Build)
1. Open this folder in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. Go to **Build > Build Bundle(s) / APK(s) > Build APK(s)** (or run directly on your phone via USB/ADB).
