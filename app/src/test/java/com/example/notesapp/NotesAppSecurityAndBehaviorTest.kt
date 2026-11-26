package com.example.notesapp

import android.content.Intent
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.notesapp.data.NotesRepository
import com.example.notesapp.data.database.Note
import com.example.notesapp.data.database.NoteDatabase
import com.example.notesapp.ui.adapters.NotesAdapter
import com.example.notesapp.ui.editor.EditorActivity
import com.example.notesapp.ui.home.HomeActivity
import com.example.notesapp.ui.lock.LockActivity
import com.example.notesapp.ui.lock.LockPrefs
import com.example.notesapp.ui.lock.PinStore
import com.example.notesapp.utils.InputValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesAppSecurityAndBehaviorTest {

    private lateinit var app: MyApp

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        LockPrefs.setUnlocked(app, false)
        PinStore.setPin(app, "1234")
    }

    @Test
    fun inputValidator_rejectsBlankTitlesAndTrimsValidTitles() {
        assertFalse(InputValidator.isValidTitle(null))
        assertFalse(InputValidator.isValidTitle(""))
        assertFalse(InputValidator.isValidTitle("   "))
        assertTrue(InputValidator.isValidTitle("  Meeting Notes  "))
        assertEquals("Meeting Notes", InputValidator.trimTitle("  Meeting Notes  "))
    }

    @Test
    fun pinStore_defaultsAndPersistsInSharedPreferences() {
        val prefs = app.getSharedPreferences("pin_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        assertEquals("1234", PinStore.getPin(app))

        PinStore.setPin(app, "5678")
        assertEquals("5678", PinStore.getPin(app))
        // PIN is stored directly in SharedPreferences
        assertEquals("5678", prefs.getString("pin", null))
    }

    @Test
    fun lockActivity_wrongPin_rejectsAndClearsInput() {
        val controller = Robolectric.buildActivity(LockActivity::class.java).setup()
        val activity = controller.get()

        val pinEditText = activity.findViewById<EditText>(R.id.pinEditText)
        val unlockButton = activity.findViewById<Button>(R.id.unlockButton)

        pinEditText.setText("0000")
        unlockButton.performClick()

        assertFalse(LockPrefs.isUnlocked(app))
        assertFalse(activity.isFinishing)
        assertEquals("", pinEditText.text.toString())
        assertNull(shadowOf(activity).nextStartedActivity)
    }

    @Test
    fun lockActivity_correctPin_modeApp_navigatesToHomeActivity() {
        val controller = Robolectric.buildActivity(LockActivity::class.java).setup()
        val activity = controller.get()

        val pinEditText = activity.findViewById<EditText>(R.id.pinEditText)
        val unlockButton = activity.findViewById<Button>(R.id.unlockButton)

        pinEditText.setText("1234")
        unlockButton.performClick()

        assertTrue(LockPrefs.isUnlocked(app))
        assertTrue(activity.isFinishing)
        val nextIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(nextIntent)
        assertEquals(HomeActivity::class.java.name, nextIntent.component?.className)
    }

    @Test
    fun lockActivity_correctPin_modeNote_navigatesToEditorWithNoteId() {
        val intent = Intent(app, LockActivity::class.java).apply {
            putExtra(LockActivity.EXTRA_MODE, LockActivity.MODE_NOTE)
            putExtra(LockActivity.EXTRA_TARGET_NOTE_ID, 42L)
        }
        val controller = Robolectric.buildActivity(LockActivity::class.java, intent).setup()
        val activity = controller.get()

        activity.findViewById<EditText>(R.id.pinEditText).setText("1234")
        activity.findViewById<Button>(R.id.unlockButton).performClick()

        val nextIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(nextIntent)
        assertEquals(EditorActivity::class.java.name, nextIntent.component?.className)
        assertEquals(42L, nextIntent.getLongExtra(EditorActivity.EXTRA_NOTE_ID, -1L))
    }

    @Test
    fun flagSecure_enabledOnHomeAndEditor_notSetOnLockActivity() {
        val lockActivity = Robolectric.buildActivity(LockActivity::class.java).setup().get()
        val homeActivity = Robolectric.buildActivity(HomeActivity::class.java).setup().get()
        val editorActivity = Robolectric.buildActivity(EditorActivity::class.java).setup().get()

        val secureFlag = WindowManager.LayoutParams.FLAG_SECURE
        assertEquals(0, lockActivity.window.attributes.flags and secureFlag)
        assertTrue((homeActivity.window.attributes.flags and secureFlag) != 0)
        assertTrue((editorActivity.window.attributes.flags and secureFlag) != 0)
    }

    @Test
    fun homeActivity_backgroundAndResume_doesNotRelockSession() {
        val controller = Robolectric.buildActivity(HomeActivity::class.java).setup()
        controller.pause().stop().restart().start().resume()
        val homeActivity = controller.get()

        // HomeActivity remains active across pause/resume without re-launching LockActivity
        assertNull(shadowOf(homeActivity).nextStartedActivity)
    }

    @Test
    fun notesAdapter_masksNoteContentAsLocked() {
        val homeActivity = Robolectric.buildActivity(HomeActivity::class.java).setup().get()
        val sampleNote = Note(id = 1L, title = "Secret Key", content = "Sensitive body text")
        val adapter = NotesAdapter(listOf(sampleNote), {}, {})
        val holder = adapter.onCreateViewHolder(FrameLayout(homeActivity), 0)
        adapter.onBindViewHolder(holder, 0)

        assertEquals("Secret Key", holder.titleTextView.text.toString())
        assertEquals("locked", holder.contentTextView.text.toString())
    }

    @Test
    fun roomRepository_crudAndSearchOperationsWork() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, NoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = NotesRepository(db.noteDao())

            val id = repo.insertNote(Note(title = "UEMF Exam", content = "Study Android security"))
            val fetched = repo.getNoteById(id)
            assertNotNull(fetched)
            assertEquals("UEMF Exam", fetched!!.title)

            repo.updateNote(fetched.copy(content = "Updated study plan"))
            val updated = repo.getNoteById(id)
            assertEquals("Updated study plan", updated!!.content)

            val searchResults = repo.searchNotes("Updated").first()
            assertEquals(1, searchResults.size)
            assertEquals(id, searchResults[0].id)

            repo.deleteNote(updated)
            assertNull(repo.getNoteById(id))
            assertTrue(repo.allNotes.first().isEmpty())
        } finally {
            db.close()
        }
    }
}
