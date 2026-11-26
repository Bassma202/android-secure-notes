# Secure Notes — Android (`NotesApp`)

Native Kotlin Android note-taking application with **PIN-based access gating**, **Room local persistence**, **Kotlin Coroutines/Flow**, **Material Design UI**, and **`FLAG_SECURE` screen privacy controls**.

Developed as an Android security coursework project at the **Euro-Mediterranean University of Fes (UEMF — EIDIA)** by **Bassma Alaoui**.

---

## Architecture & Navigation Flow

```mermaid
flowchart LR
    LAUNCH["App Launch<br/>(MAIN / LAUNCHER)"] --> LOCK1["LockActivity<br/>(MODE_APP — PIN Gate)"]
    LOCK1 -->|Valid PIN| HOME["HomeActivity<br/>(FLAG_SECURE, exported=false)<br/>RecyclerView + Search + FAB"]
    HOME -->|Tap Existing Note| LOCK2["LockActivity<br/>(MODE_NOTE — PIN Gate)"]
    LOCK2 -->|Valid PIN| EDIT["EditorActivity<br/>(FLAG_SECURE, exported=false)<br/>Create / Edit Note"]
    HOME -->|Tap FAB +| EDIT
    HOME --> REPO["NotesRepository<br/>(Coroutines + Flow)"]
    EDIT --> REPO
    REPO --> ROOM["Room SQLite DB<br/>(NoteDatabase / NoteDao)"]
    LOCK1 -.-> PREFS["SharedPreferences<br/>(PinStore / LockPrefs)"]
```

---

## Features

- **PIN Gate (`LockActivity`):** Protects app launch (`MODE_APP`) and opening existing notes (`MODE_NOTE`). Rejects invalid PINs with a toast message and resets the input field (default PIN: `1234`).
- **Note List & Content Masking (`HomeActivity` + `NotesAdapter`):** Displays notes ordered by `lastEdited DESC`, supports live toolbar search by title or content, long-press deletion with confirmation dialog, and masks note content in the list view as `"locked"`.
- **Note Editor (`EditorActivity`):** Validates non-empty titles via `InputValidator`, updates timestamps automatically, and persists notes to Room.
- **Screen Privacy (`FLAG_SECURE`):** Applied on `HomeActivity` and `EditorActivity` to block screenshots and hide app previews in Android Recent Apps.
- **Manifest Component Hardening (`AndroidManifest.xml`):** Only `LockActivity` is exported (`LAUNCHER`); `HomeActivity` and `EditorActivity` set `android:exported="false"`.

> **Security Scope:** This is an academic Android security project focused on UI privacy (`FLAG_SECURE`), component hardening, and PIN-gated navigation. Room SQLite storage is unencrypted and `PinStore` uses standard `SharedPreferences` (default PIN `"1234"`). See [docs/SECURITY_ANALYSIS.md](docs/SECURITY_ANALYSIS.md) for full details and planned hardening steps.

---

## Build & Testing

Verified with **JDK 17**, **Gradle 8.13**, **Android Gradle Plugin 8.13.2**, **Kotlin 2.0.21**, and **Android SDK Platform 36** (`compileSdk = 36`, `minSdk = 24`, `targetSdk = 36`).

### Build Debug APK

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

### Run Unit & Behavioral Tests (JUnit + Robolectric)

```bash
./gradlew testDebugUnitTest
```

`NotesAppSecurityAndBehaviorTest` (`9/9` passing, XML report in `evidence/TEST-NotesAppSecurityAndBehaviorTest.xml`) covers:
1. `InputValidator` blank-title rejection and whitespace trimming
2. `PinStore` default `"1234"` and `SharedPreferences` persistence
3. `LockActivity` wrong PIN rejection and input reset
4. `LockActivity` (`MODE_APP`) correct PIN → `HomeActivity` navigation
5. `LockActivity` (`MODE_NOTE`) correct PIN → `EditorActivity` with `EXTRA_NOTE_ID`
6. `FLAG_SECURE` verification on `HomeActivity` and `EditorActivity` (and absence on `LockActivity`)
7. `HomeActivity` pause/resume lifecycle behavior
8. `NotesAdapter` `"locked"` preview masking
9. Room `NoteDatabase` + `NotesRepository` Create, Read, Update, Search, and Delete operations

---

## Repository Structure

```text
android-secure-notes/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/notesapp/
│       │   │   ├── MyApp.kt
│       │   │   ├── data/
│       │   │   │   ├── NotesRepository.kt
│       │   │   │   └── database/{Note,NoteDao,NoteDatabase}.kt
│       │   │   ├── ui/
│       │   │   │   ├── adapters/NotesAdapter.kt
│       │   │   │   ├── editor/EditorActivity.kt
│       │   │   │   ├── home/HomeActivity.kt
│       │   │   │   └── lock/{LockActivity,Lockprefs,PinDialog,PinStore}.kt
│       │   │   └── utils/InputValidator.kt
│       │   └── res/layout/{activity_lock,activity_home,activity_editor,item_note}.xml
│       └── test/java/com/example/notesapp/
│           ├── ExampleUnitTest.kt
│           └── NotesAppSecurityAndBehaviorTest.kt
├── docs/
│   ├── SECURITY_ANALYSIS.md                # Security controls and known limitations
│   ├── Secure_Notes_Project_Report.docx    # Course project report
│   └── Secure_Notes_Presentation.pptx      # Course presentation slides
├── evidence/
│   └── TEST-NotesAppSecurityAndBehaviorTest.xml
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```
