# NARUTO: SHINOBI LEGACY

An offline native Android text-based ninja life simulator RPG built with **Kotlin**, **Jetpack Compose**, **Room**, and **Material 3**.

Create an original shinobi in an alternate Naruto timeline—choose from 15 established clans, Clanless, or a Custom Clan, train across 10 disciplines, master 26 jutsu, fight tactical turn-based battles, explore 9 nations on an interactive map, undertake branching missions & the original *Shattered Accord* storyline, form 3-person ninja teams, defect as a Rogue Ninja, raise a family, face permanent death, and continue your legacy across generations.

---

## Download the Android APK

Go to the **[Releases](https://github.com/Red1nk/naruto-shinobi-legacy/releases/latest)** page and download **`NarutoShinobiLegacy-v1.0.0.apk`** directly onto your Android phone (Android 8.0 / API 26+).

- **100% Offline:** Declares zero network permissions (`INTERNET` is not requested).
- **Local Saves & Backups:** Multi-slot Room SQLite persistence with SHA-256 verified manual backups and anti-save-scum permanent death records.

---

## Building from Source

1. Requires **JDK 17** and **Android SDK (API 35)**.
2. Clone the repository and build with Gradle Wrapper:
   ```bash
   git clone https://github.com/Red1nk/naruto-shinobi-legacy.git
   cd naruto-shinobi-legacy
   ./gradlew testDebugUnitTest assembleDebug
   ```
   (On Windows PowerShell, use `.\gradlew.bat testDebugUnitTest assembleDebug`.)

---

## Documentation

- [Project Status & Audit Report](PROJECT_STATUS.md)
- [Architecture & Room Database Schema (v10)](docs/ARCHITECTURE.md)
- [Game Systems Reference](docs/GAME_SYSTEMS_GUIDE.md)
- [Installation & 20-Point Acceptance Testing Guide](docs/INSTALLATION_AND_TESTING_GUIDE.md)
