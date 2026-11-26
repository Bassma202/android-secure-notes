package com.example.notesapp.ui.lock

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.notesapp.R
import com.example.notesapp.ui.editor.EditorActivity
import com.example.notesapp.ui.home.HomeActivity

class LockActivity : AppCompatActivity() {

    companion object {
        // Who asked for the lock screen
        const val EXTRA_MODE = "EXTRA_MODE"
        const val MODE_APP = "MODE_APP"      // unlock app -> go to HomeActivity
        const val MODE_NOTE = "MODE_NOTE"    // unlock note -> go to EditorActivity

        // If MODE_NOTE, we must know which note to open
        const val EXTRA_TARGET_NOTE_ID = "EXTRA_TARGET_NOTE_ID"

        // Optional: if you ever want "create new note" after unlocking
        const val EXTRA_CREATE_NEW = "EXTRA_CREATE_NEW"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lock)

        val pinEditText = findViewById<EditText>(R.id.pinEditText)
        val unlockButton = findViewById<Button>(R.id.unlockButton)

        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_APP
        val targetNoteId = intent.getLongExtra(EXTRA_TARGET_NOTE_ID, -1L)
        val createNew = intent.getBooleanExtra(EXTRA_CREATE_NEW, false)

        unlockButton.setOnClickListener {
            val entered = pinEditText.text.toString().trim()
            val savedPin = PinStore.getPin(this)

            if (entered == savedPin) {
                LockPrefs.setUnlocked(this, true)

                when (mode) {
                    MODE_NOTE -> {
                        if (targetNoteId <= 0L && !createNew) {
                            // Something was wrong: no note id provided
                            Toast.makeText(this, "Missing note id", Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }

                        val intent = Intent(this, EditorActivity::class.java).apply {
                            if (!createNew) {
                                putExtra(EditorActivity.EXTRA_NOTE_ID, targetNoteId)
                            }
                        }
                        startActivity(intent)
                        finish()
                    }

                    else -> {
                        // MODE_APP
                        val intent = Intent(this, HomeActivity::class.java).apply {
                            // important: don’t create a second “copy” of Home on the back stack
                            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(intent)
                        finish()
                    }
                }
            } else {
                Toast.makeText(this, "Wrong PIN", Toast.LENGTH_SHORT).show()
                pinEditText.text?.clear()
            }
        }
    }
}
