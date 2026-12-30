<p align="center">
  <img src="assets/glasscalc-logo.svg" width="128" height="128" alt="GlassCalc Logo" />
</p>

<h1 align="center">GlassCalc</h1>

<p align="center">
  <strong>GlassCalc</strong> is a modern, visually stunning Android calculator built entirely with Jetpack Compose. It features a unique <strong>Liquid Glass</strong> design language, offering a premium, fluid, and highly customizable user experience.
</p>

> ⚠️ **Note:** This project is currently in an experimental phase. The core code was generated with the assistance of AI (Google AI Studio) and has been iteratively curated, tested, and refined by the developer.

## 🚀 Features & Changelog

Here is a comprehensive overview of all features included in GlassCalc, categorized by the version in which they were introduced.

### 📱 Core & Design (Since v1.0.0)
*   **Liquid Glass UI:** Beautifully blurred, semi-transparent buttons and panels for a modern aesthetic.
*   **Material You (Dynamic Colors):** Fully supports Android 12+ dynamic theming, adapting the app's colors to your device's wallpaper.
*   **Multiple Themes:** Includes Automatic (System), White Mode, Dark Mode, and a true **AMOLED Dark Mode** (pure black for battery saving).
*   **Adaptive Layout:** Optimized for both smartphones and tablets, in portrait and landscape orientations.
*   **Scientific Mode (SCI):** Toggleable scientific keypad including trigonometry, inverse functions, logarithms, roots, powers, and physical constants.
*   **Interactive Graphing:** Plot mathematical functions dynamically with a responsive coordinate system.

### 🔄 Intermediate Updates (v1.2.0 - v1.4.3)
*   **Developer Options (v1.2.0):** Built-in debug menu for testing API levels, layout sizes, and cache management.
*   **Unit Conversion (v1.2.0):** Seamlessly convert between Metric and US/Imperial units.
*   **Information & Licensing Hub (v1.2.0):** View the GitHub repository, app license, and third-party licenses.
*   **Smart Haptics (v1.2.2):** Intelligent hardware detection (LRA vs. ERM) with a safety fallback for devices without vibration motors or old APIs.
*   **Enhanced DEL Button (v1.2.2):** Long-pressing the DEL key now continuously deletes characters one by one.
*   **Standard Dark Theme (v1.2.2):** Added a new manually selectable theme matching the system's dark mode colors.
*   **Cursor Navigation (v1.2.6):** Blinking cursor in the display field for precise value insertion. (Replaces the "tap to copy" behavior, which is now handled via the dedicated Copy button).
*   **Fluid Value Transitions (v1.2.6):** Smooth fade/transition animations when numbers change in the display.
*   **Haptic Intensity Slider (v1.2.7):** 10-step intensity slider in the Developer Options (Default: Level 5). LRA motors adjust amplitude; ERM motors adjust duration.
*   **3-Button Navigation Support (v1.2.7):** Fixed UI bugs where the bottom row of keys was covered by classic 3-button navigation bars.
*   **Global Localization (v1.2.8):** Full support for 10 languages (including Klingon) with intelligent English fallback.
*   **Three New Search Bars (v1.2.8):** Added search functionality in Hamburger Menu (formulas), Settings, and Unit Converter with automatic tab synchronization.
*   **New SCI Keys & Integral Fix (v1.2.8):** Added `10^x`, `2^x`, `log_n`, `Ans`, `EXP`, and fixed the numerical integration for `∫`.
*   **Extended Unit Conversion (v1.2.8):** Added "Data" (Byte to TB) and "Time" (ms to Days) categories.
*   **Advanced Haptics Integration (v1.2.8):** Complex haptic logic fully integrated into search bars, avoiding double vibrations during typing.
*   **System Keyboard Support (v1.2.9):** Added a new button in the main display to open the standard Android keyboard for direct formula entry, with smart filtering (`KeyboardType.Ascii` + Whitelist) to prevent crashes from foreign characters.
*   **UI & Design Consistency (v1.2.9):** Liquid Glass close buttons (X) in all dialogs, dynamic cursor matching the search bars, and smoother animations.
*   **Layout & Focus Fixes (v1.2.9):** Narrower dialogs, fixed keyboard overlap (IME Insets) in Settings/Unit Converter, and corrected focus management when opening the Hamburger menu.
*   **Search Improvements (v1.2.9):** Better keyword matching and relevance sorting in all three search bars.
*   **Graph System Overhaul (v1.3.0):** Completely rewrote the screen-to-math coordinate transformation for accurate point placement (P1/P2) and strict domain enforcement.
*   **Keyboard Toggle & Landscape Fix (v1.3.0):** The keyboard button now opens and closes the keyboard. Fixed landscape layout where the keyboard covered the display.
*   **UI Polish (v1.3.0):** Applied Liquid Glass pill styling to the graph's P1/P2 info panel, GitHub logo, and Apache License card.
*   **State Preservation (v1.3.1):** All dialogs (Settings, Graph, Unit Converter, History) and the Hamburger menu now remain open when the device is rotated.
*   **History Panel Redesign (v1.3.1):** The history panel is now a floating Liquid Glass pill with an X-button and can be closed by tapping outside.
*   **Performance Boost (v1.3.1):** Integrated Baseline Profiles, optimized Compose recomposition, and moved heavy calculations to background threads for smoother performance on all devices.
*   **Theme Logic & Consistency (v1.3.2):** Renamed "Deep Black" to "AMOLED", removed the redundant theme, and unified all border strokes and card shapes (pill design) across the app.
*   **Battery Saver Integration (v1.3.2):** The "Automatic" theme now automatically switches to the AMOLED theme when the device's battery saver is active (does not affect Material You).
*   **UI Hotfix & Polish (v1.3.3):** Fixed pill shapes in settings, clipped rectangular ripples, styled Hamburger menu search suggestions as Liquid Glass pills, and expanded the touch targets for calculator keys.
*   **Graph Control Pill (v1.3.4):** Wrapped the graph navigation and zoom buttons into a unified Liquid Glass pill container.
*   **Expanded Unit Categories (v1.3.5):** Massively expanded the Unit Converter with new electrical (Voltage, Current, Power, Charge), extended volume (ml, cl, m³, tsp, fl oz, etc.), and additional units for length (cm, mm, nm), mass (metric ton), and temperature (Kelvin). All units are fully localized across all 10 languages.
*   **Advanced Units, App Icons & Accordions (v1.3.6):** Added even more unit categories (Angle, Speed, Resistance, Frequency, Data Rate, Energy, Pressure). Introduced multiple selectable App Icons (including Material You support with API check) via `activity-alias` without restarting the app. Implemented collapsible accordion menus for all settings tabs and the Unit Converter.
*   **Custom Accent Colors & Consistency (v1.3.7):** Introduced custom accent color selection via color palette and Hex code (exclusive to non-Material You themes). Fixed hardcoded text colors in number buttons and headers. Improved input performance (no more dropped keys during fast typing) and restored the cursor. Refined accordion layouts in the Info tab and updated all interactive icons (X, keyboard, copy, etc.) to respect the dynamic accent color.
*   **Currency Converter, Widgets & Adaptive Layout (v1.3.8):** Added a live Currency Converter (Frankfurter API v2) with offline caching. Integrated a Quick Settings Tile (in Developer Options) to launch the app from the status bar. Introduced intelligent accent color contrast (auto-adjusts text color based on color luminance for readability). Overhauled the landscape/tablet layout (vertically centered display, side-by-side SCI keypad, and keyboard overlay instead of resizing). Fixed remaining hardcoded white text and border inconsistencies across the app.
*   **Inverted UI, Widgets & Final Polish (v1.3.9):** Introduced a new inverted button color scheme for function/operator keys (full accent background, contrasting text). Fixed and fully implemented the Jetpack Glance home screen widgets. Moved the Quick Settings Tile option to the Design tab. Unified all primary action buttons (Import, Use in Calculator, Add Tile). Removed the last hardcoded white texts and localized all button labels in all 10 languages.
*   **Security Hardening & Widget Fixes (v1.4.0):** Closed critical vulnerabilities from a security audit (Graph DoS protection, operator hardening, exported MainActivity fix, safe signing check). Completely rewrote the Glance widget for proportional scaling. Upgraded to Gradle 9.9.3 and ensured the display result respects the custom accent color.
*   **Personalization & Performance (v1.4.1):** Added automatic Performance Profiles (LOW/MID/HIGH) interacting with the simulated API level, custom font import (TTF/OTF), SQLCipher-encrypted Room history database, APK integrity check, warm-start optimization, currency widget with configurable live updates, Google Assistant voice support, Copy-on-Equals developer option, TalkBack optimization, parallax/micro-animations, "Legal Notices" accordion, additional app icon color variants, and final security audit fixes (MD5→SHA-256, ProGuard cleanup, Frankfurter API v2).
*   **Visual Polish, Kurdish Language & Stability (v1.4.2):** Refined the looping display shimmer animation to eliminate glitches, added 8 new app icon color variants (Indigo, Teal, Lime, Coral, Magenta, Lavender, Bronze, Slate; 18 total), added Kurdish (ku) as the 11th language with fully localized settings search keywords across all 11 languages, hardened Frankfurter API caching and background currency widget syncing, fixed German Assistant voice queries containing "ist", improved math evaluator and graph calculus handling (declared root variables, integral timeout tokens, nested integrals in derivatives), and resolved rotation, layout, font import (.ttc), storage URI, and widget state bugs with accompanying regression tests.
*   **Context Memory, SQLCipher Transparency & Stability (v1.4.3) (Latest):** Normalized application contexts across GlassCalcPreferences, dynamic shortcuts, and widget configurations to eliminate potential activity context leaks, deferred local background/font change triggers until successful file validation to guarantee reliable cold-start restoration, added SQLCipher open-source license attribution in the settings info screen, and verified stability with robust Robolectric regression tests.

## 🌍 Localization / Sprache

**Supported Languages:** German, English, Spanish, French, Japanese, Chinese, Russian, Portuguese, Hindi, Kurdish, and Klingon.
Since **Version 1.2.8** (with Kurdish added in **v1.4.2**), GlassCalc supports all 11 languages. The app automatically follows your device's system language by default (with an English fallback). You can manually switch languages at runtime via the "Language" tab in the Settings.

## 🛠️ Tech Stack & App Information

*   **Package Name / Application ID:** `com.limonatalp4.glasscalcproject`
*   **Language:** Kotlin
*   **UI Framework:** Jetpack Compose (Material 3)
*   **Architecture:** MVVM (Model-View-ViewModel)
*   **Local Storage:** DataStore (Preferences)
*   **Minimum SDK:** Android 8.0 (API 26)
*   **Target SDK:** Android 17 (API 37)
*   **Compile SDK:** Android 17 (API 37)
*   **ABI Support:** `arm64-v8a` and `armeabi-v7a`
*   **Optimization:** R8 Minification (ProGuard) and Baseline Profiles enabled for release builds.

## ⚠️ Experimental Disclaimer

Please be aware that this app is an **experimental project**. Because it is actively being developed and relies on AI-assisted code generation, you may encounter unexpected bugs, visual glitches, or crashes. 

The app is provided **"as is"**, without warranty of any kind. Use it at your own risk. Bug reports and feedback are always welcome!

## 📦 Installation

Since this app is not currently on the Google Play Store, you can install it manually:
1. Download the latest `.apk` file from the **Releases** section (or build it yourself in Android Studio).
2. Transfer the APK to your Android device.
3. Enable "Install from unknown sources" in your device settings.
4. Install and enjoy!

### 🔐 Release Build & Signature Verification
Release builds require a dedicated release keystore (`my-upload-key.jks` at the project root or `KEYSTORE_PATH`). Before distributing any release APK, verify its signing certificate (to ensure it was **not** signed with a debug key) using:
```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```
To fail the Gradle build automatically if `my-upload-key.jks` is missing during a release build, pass `-PstrictReleaseSigning=true` (or set `STRICT_RELEASE_SIGNING=true`).

## 🤝 Contributing

This project was primarily built for learning and experimentation. If you have ideas for improvements or find a bug, feel free to open an issue or submit a pull request!

## 📄 License & Third-Party Notices

This project is licensed under the **Apache License 2.0**. See the [LICENSE](LICENSE) file for more details.

**Copyright 2026 limonatalp4**

### Third-Party Libraries

This app utilizes the following open-source libraries. We thank the authors for their contributions:

*   **[Liquid Glass](https://github.com/nadeemiqbal/liquid-glass):** Licensed under the Apache License 2.0. (Used for UI blur and glass effects).
*   **[MathParser.org-mXparser](https://mathparser.org/):** Licensed under the **mXparser Dual License (Non-Commercial)**. (Used for parsing and evaluating mathematical expressions and formulas). The non-commercial use has been confirmed within the app's source code as required by the license.
*   **Google Play Services (OSS Licenses):** Licensed under the Apache License 2.0. (Used to automatically generate the third-party license menu within the app).
*   **[Frankfurter API v2](https://frankfurter.dev/):** Open Source (MIT License) / Free to use. (Used for fetching live currency exchange rates based on official reference rates via the Frankfurter API v2).
*   **[SQLCipher](https://www.zetetic.net/sqlcipher/) (`net.zetetic:android-database-sqlcipher:4.5.4`):** Licensed under the **BSD 3-Clause License** (`Copyright (c) 2008-2023, ZETETIC LLC`). (Used for SQLCipher-encrypted Room calculation history storage). See the [NOTICE](NOTICE) file for the full license text and disclaimer.
*   **[OpenSSL 1.1.1](https://www.openssl.org/) (bundled with SQLCipher 4.5.4):** Licensed under the **OpenSSL / SSLeay License**. This product includes software developed by the OpenSSL Project for use in the OpenSSL Toolkit, cryptographic software written by Eric Young (`eay@cryptsoft.com`), and software written by Tim Hudson (`tjh@cryptsoft.com`).
*   **[SQLite](https://www.sqlite.org/) (bundled with SQLCipher):** Public Domain.
