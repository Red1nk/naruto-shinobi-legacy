# Naruto: Shinobi Legacy — Architecture & Database Documentation

## 1. Architectural Overview

**Naruto: Shinobi Legacy** is a 100% offline native Android RPG built with:
- **Language:** Kotlin 2.1.10
- **UI:** Jetpack Compose (Material 3) with Navigation Compose
- **Persistence:** Room SQLite Database (`shinobi_legacy.db`) with exported JSON schemas (`app/schemas/`) for forward-compatible migrations
- **Async:** Kotlin Coroutines & `Flow` / `StateFlow`
- **Pattern:** MVVM + Repository Pattern + Manual Dependency Injection (`AppContainer`)
- **Offline Guarantee:** `AndroidManifest.xml` declares zero network permissions (`INTERNET` is intentionally omitted). All authored content lives in `app/src/main/assets/content/` as structured JSON separate from engine code.

## 2. Package Structure

- `com.shinobilegacy.rpg.di` — `AppContainer` manual DI wiring
- `com.shinobilegacy.rpg.data.local` — `ShinobiDatabase`, `Converters`, Room `@Entity` tables, and `@Dao` interfaces
- `com.shinobilegacy.rpg.data.content` — `ContentAssetLoader` for offline JSON game data
- `com.shinobilegacy.rpg.data.backup` — `SaveBackupManager` for SHA-256 signed local JSON backups and corruption detection
- `com.shinobilegacy.rpg.domain.model` — Pure Kotlin domain models & serializable backup payloads
- `com.shinobilegacy.rpg.domain.repository` — `SaveRepository`, `SettingsRepository`
- `com.shinobilegacy.rpg.ui.theme` — Shinobi dark scroll theme + configurable text scaling
- `com.shinobilegacy.rpg.ui.navigation` — `NavRoutes` & `ShinobiNavHost`
- `com.shinobilegacy.rpg.ui.screen.*` — Feature screens (`mainmenu`, `saveslots`, `dashboard`, `legacy`, `settings`) with dedicated `ViewModel`s

## 3. Room Database Schema (v10 — `MIGRATION_1_2` through `MIGRATION_9_10` registered)

| Table | Primary Key | Purpose |
|---|---|---|
| `world_states` | `worldStateId` | Unique world-state identifier, world seed, timeline name, in-game calendar (`year`, `month`, `day`, `season`), and generation counter. |
| `characters` | `characterId` | Character identity, gender, appearance, personality, birthplace, clan/custom-clan lineage, background, family history, bloodline ID & status (`NONE`/`DORMANT`/`LATENT`/`AWAKENED`/`MASTERED`), village affiliation & reputation, current location ID & name, Rogue Ninja state (`isRogue`, `bountyRyo`, `wantedLevel`), age, rank, level, experience, vitals (Health/Chakra/Stamina), Ryō, alive state, and activity. |
| `character_progression` | `characterId` | 7 core attributes, 8 specialized proficiencies, unspent attribute points, fatigue (`0..100`), injury severity & recovery days, primary/secondary elemental affinities, active mentor & relationship bond, training history & diminishing-return tracker, mission count, and graduation status. |
| `known_jutsu` | `(characterId, jutsuId)` | Learned techniques per character with mastery level and timestamp. |
| `discovered_locations` | `(worldStateId, locationId)` | Progressively discovered territories on the Shinobi World Map per world state. |
| `mission_records` | `recordId` | Persistent ledger of Completed, Failed, and Abandoned missions with exact branching decisions and story-arc progress. |
| `npc_states` | `(worldStateId, npcId)` | Per-world NPC age, rank, alive status, 6 relationship axes (`friendship`, `trust`, `respect`, `rivalry`, `romance`, `hostility`), squad assignment, and `teamSynergy`. |
| `npc_memories` | `memoryId` | Structured memory records of player interactions per NPC referenced dynamically in dialogue. |
| `village_states` | `(worldStateId, villageId)` | Per-world village geopolitical tension, military strength, resources, security, and alliance status. |
| `world_event_records` | `recordId` | Independent historical world events recorded chronologically per world state. |
| `character_organizations` | `(characterId, organizationId)` | Active organizational memberships (ANBU, Medical/Intelligence Divisions, Hunter-nin, Akatsuki, Ash-Vow). |
| `family_members` | `memberId` | Optional spouses, biological children, relatives, and honored ancestors supporting generational continuation in the same persistent world. |
| `inventory_items` | `(characterId, itemId)` | Owned item stacks and equipped status across Weapon, Armor, and Accessory slots. |
| `save_slots` | `slotId` | Multiple character save slots referencing `worldStateId` and `characterId`, slot status (`ACTIVE`, `DECEASED`, `RETIRED`), auto-save timestamps, and `deathSealed` flag. |
| `death_records` | `recordId` | Permanent memorial & anti-save-scum ledger (`characterId` unique index). Preserved even if active save slots are deleted. |
| `journal_entries` | `entryId` | Character & world chronicle entries categorized by `CHRONICLE`, `MISSION`, `RELATIONSHIP`, `DISCOVERY`, `WORLD_EVENT`, and `LEGACY`. |

### Offline Authored Content (`app/src/main/assets/content/`)
- `world_manifest.json` — Alternate timeline metadata and starting Hidden Villages
- `clans.json` — 15 established Naruto clans + Clanless path
- `bloodlines.json` — Bloodline definitions, dormancy defaults, awakening gates, and advanced evolution prerequisites
- `backgrounds.json` — 8 childhood backgrounds with reputation, Ryō, vital, relationship, and narrative modifiers
- `mentors.json` — Village mentors across all 5 Great Nations with specializations, requirements, bonuses, and signature arts
- `jutsu.json` — 18 techniques across all 10 shinobi categories with ranks, costs, cooldowns, prerequisites, and limitations
- `world_map.json` — 16 interconnected locations spanning 9 Naruto nations, 7 Hidden Villages, ruins, wilderness, and secret hideouts
- `missions.json` — Authored D/C/B/A-rank missions, Rogue contracts, and the 3-chapter original *Shattered Accord* story arc with branching decisions
- `npcs.json` — 8 authored NPCs with personalities, backgrounds, goals, fears, squad eligibility, and memory-aware dialogue trees
- `organizations.json` — 6 shinobi organizations with strict eligibility rules, perks, and consequences
- `world_events.json` — 10 world-event templates covering all geopolitical, disaster, war, alliance, and organization categories

## 4. Save Integrity & Anti-Save-Scum Design

1. **Atomic Writes:** Manual backups are written to a `.tmp` file first and renamed atomically to `.shinobi.json`.
2. **SHA-256 Integrity Check:** Every backup wraps the JSON payload in `SignedSaveBackup(checksumSha256, payloadJson)`. Any manual tampering or file corruption fails verification before touching Room.
3. **Permanent Death Enforcement:** Before restoring a verified backup, `SaveRepository.restoreBackup` queries `death_records` for the backup's `characterId`. If that shinobi has already died permanently, restoring them as `ACTIVE` is rejected.
