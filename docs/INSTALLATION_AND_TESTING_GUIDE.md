# Naruto: Shinobi Legacy — Installation, Acceptance Testing & Developer Guide

## 1. Installing the Compiled APK on Android

**Minimum Requirement:** Android 8.0 Oreo (API 26) or newer. 100% offline—no internet permission or account required.

### Option A: Install via ADB (USB Debugging)
1. Enable **Developer Options -> USB Debugging** on your Android phone and connect via USB.
2. Run in PowerShell:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r "C:\Users\patri\.gemini\antigravity\scratch\naruto-shinobi-legacy\app\build\outputs\apk\debug\app-debug.apk"
   ```

### Option B: Direct APK Sideload
1. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Android device's `Downloads` folder.
2. Open it in your file manager and allow installation from unknown sources when prompted.

### Building from Source
```powershell
cd C:\Users\patri\.gemini\antigravity\scratch\naruto-shinobi-legacy
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```
Or open the folder directly in **Android Studio** (Gradle 8.11.1, AGP 8.8.2, JDK 17).

---

## 2. 20-Point Playthrough Acceptance Checklist (Part 16 #68)

1. **Create Original Ninja:** Main Menu -> *New Shinobi* -> complete all 4 steps (Identity, Village & Clan, Background & Family, Review).
2. **Clan & Background Diversity:** Create separate slots for an Established Clan (e.g., Uchiha with Dormant Sharingan), a Clanless shinobi, and an Original Custom Clan.
3. **Begin Journey:** Confirm opening Chronicle entry reflects your exact clan, village, and background.
4. **Develop Skills:** Open *Stats & Rank* -> spend earned Attribute Points via `+` buttons and verify derived Health/Chakra/Stamina update.
5. **Train:** Open *Training* -> test multiple disciplines, observe calendar days advancing, Fatigue rising, consecutive diminishing returns (`85%`/`70%`), and *Rest & Recover*.
6. **Learn Jutsu:** Open *Jutsu* -> verify high-rank/bloodline techniques are gated -> learn an eligible D/C-rank technique.
7. **Complete Missions:** Open *Missions* -> run authored Story (*The Shattered Accord*), Village Desk, and procedural *Sandbox* contracts with branching moral choices.
8. **Explore the World:** Open *World Map* -> tap territories on the interactive map, travel under dynamic weather, and *Explore (1d)* to discover secret ruins/hideouts.
9. **Interact with NPCs:** Open *Bonds & Team* -> tap an NPC -> talk, spar, declare rivalry, or provoke -> verify memory-aware dialogue and the *Structured Memory Ledger*.
10. **Form Relationships:** Build Friendship, Trust, Respect, Rivalry, and Romance across multiple interactions.
11. **Join Teams:** Open *Bonds & Team -> Ninja Team* -> recruit up to 2 teammates + 1 Jonin Sensei and run *Team Synergy Drill*.
12. **Tactical Combat:** Open *Combat* -> test Attack, Taijutsu, Ninjutsu, Genjutsu, Defend, Dodge, Counter, Substitute, real inventory Items, and Escape.
13. **Advance in Rank:** Meet Academy Graduation requirements -> pass the *Academy Graduation Exam* to become Genin, then work toward Chunin/Special Jonin/Jonin/Elite Jonin/Kage.
14. **Independent World Events:** Open *World & Factions* -> *Advance 7 Days & Receive World Dispatch* -> verify village geopolitics shift independently.
15. **Consequential Decisions:** Take a bribe or disobey orders on a mission, or defect as a *Rogue Ninja* on the World Map -> verify reputation/bounty/village hostility updates.
16. **Develop Reputation & Factions:** Join eligible divisions (Medical, Intelligence, Hunter-nin, ANBU, Akatsuki, Ash-Vow).
17. **Travel Between Villages:** Travel across Great Nations and minor lands; use friendly Village Clinics (`60 Ryō`).
18. **Injuries & Recovery:** Trigger a training or sparring Minor Injury -> cure via *Rest & Recover*, Village Clinic, or *Restorative Herbal Salve*.
19. **Permanent Death:** Enter a lethal encounter (e.g., *Veteran Jonin*) and lose -> verify slot is permanently sealed (`DECEASED`), recorded in *Hall of Legacy*, and blocked from backup resurrection.
20. **Continue Legacy:** Marry & raise a child in *Family* before death -> from *Hall of Legacy*, tap *Continue Legacy* to continue in the same living world as your Biological Child, Clan Relative, or New Shinobi (`Generation +1`).

---

## 3. Instructions for Future Development

- **Adding New Content (Zero Code Required):** Add entries to the structured JSON catalogs in `app/src/main/assets/content/` (`clans.json`, `bloodlines.json`, `backgrounds.json`, `mentors.json`, `jutsu.json`, `world_map.json`, `missions.json`, `npcs.json`, `organizations.json`, `world_events.json`, `items.json`, `recipes.json`). `ContentDatabaseIntegrityTest` automatically validates schema & cross-reference integrity!
- **Extending Room Schema:** Always increment `ShinobiDatabase.SCHEMA_VERSION` and register an explicit `Migration(old, new)` to preserve existing player saves and death records.
