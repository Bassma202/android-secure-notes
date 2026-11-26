# Security Model & Known Limitations

## 1. Implemented Security Controls

| Control | Location | Implementation |
| :--- | :--- | :--- |
| **Screen Privacy (`FLAG_SECURE`)** | `HomeActivity.kt`, `EditorActivity.kt` | Calls `window.setFlags(FLAG_SECURE, FLAG_SECURE)` in `onCreate()`, blocking screenshots and blanking Recent Apps thumbnails for note list and editor screens. |
| **Component Hardening** | `AndroidManifest.xml` | `HomeActivity` and `EditorActivity` declare `android:exported="false"`, restricting external app entry to `LockActivity` (`MAIN`/`LAUNCHER`). |
| **PIN Access Gate** | `LockActivity.kt` | Requires PIN verification on app launch (`MODE_APP`) and before opening an existing note (`MODE_NOTE`). Incorrect PIN entries display a toast and clear the field. |
| **List Preview Masking** | `NotesAdapter.kt` | Note list items display only the title and last-edited timestamp; note body text is replaced with `"locked"`. |
| **Explicit Intents** | `LockActivity.kt`, `HomeActivity.kt` | Internal navigation uses explicit component `Intent(this, TargetActivity::class.java)`. |
| **Input Validation** | `InputValidator.kt`, `EditorActivity.kt` | Rejects blank titles and trims leading/trailing whitespace before writing to Room. |

---

## 2. Known Limitations & Hardening Roadmap

1. **Unencrypted Local Room SQLite Database (`NoteDatabase.kt`):**
   - Notes are stored in a standard Room SQLite database (`notes_database`) without SQLCipher or application-layer encryption.
   - *Next step:* Encrypt the database with SQLCipher using a key stored in Android Keystore.
2. **Plaintext PIN Storage & Default PIN (`PinStore.kt`):**
   - Although `androidx.security:security-crypto:1.1.0-alpha06` is included in `app/build.gradle.kts`, `PinStore.kt` and `Lockprefs.kt` use standard `SharedPreferences` with a default PIN of `"1234"`, no hashing/salting, no PIN change screen, and no lockout throttling.
   - *Next step:* Store a salted PBKDF2/Argon2 hash inside `EncryptedSharedPreferences` backed by `MasterKey` and add a PIN setup/change flow.
3. **Session Persistence Across Background/Resume (`HomeActivity.kt`):**
   - `LockActivity` gates cold launches and opening existing notes (`MODE_NOTE`), while `HomeActivity` does not re-check `LockPrefs` in `onResume()` after backgrounding, and the `+` FAB opens `EditorActivity` directly for new notes.
   - *Next step:* Track background timestamps via `ProcessLifecycleOwner` and require re-authentication on resume.
4. **`FLAG_SECURE` on `LockActivity.kt`:**
   - `FLAG_SECURE` is configured on `HomeActivity` and `EditorActivity`, not on `LockActivity`.
5. **Android Backup Flag (`AndroidManifest.xml`):**
   - `android:allowBackup="true"` is enabled; production builds for sensitive notes should set `android:allowBackup="false"`.
6. **Legacy Helper (`PinDialog.kt`):**
   - `PinDialog.kt` is an unused dialog helper superseded by `LockActivity`.
