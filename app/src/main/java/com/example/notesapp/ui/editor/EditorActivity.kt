package com.example.notesapp.ui.editor

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.notesapp.MyApp
import com.example.notesapp.R
import com.example.notesapp.utils.InputValidator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class EditorActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_NOTE_ID = "note_id"
    }

    private lateinit var titleEditText: EditText
    private lateinit var contentEditText: EditText
    private lateinit var lastEditedTextView: TextView
    private lateinit var saveButton: Button
    
    private val app: MyApp by lazy { application as MyApp }
    private val repository by lazy { app.repository }
    private var noteId: Long? = null
    private var isEditing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_editor)
        
        setupSecurity()
        noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L)
        isEditing = noteId != null && noteId!! > 0
        setupViews()
        loadNote()
    }

    private fun setupSecurity() {
        // Disable screenshots and hide content in recent apps
        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )
    }

    private fun setupViews() {
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = if (isEditing) "Edit Note" else "New Note"
        
        titleEditText = findViewById(R.id.titleEditText)
        contentEditText = findViewById(R.id.contentEditText)
        lastEditedTextView = findViewById(R.id.lastEditedTextView)
        saveButton = findViewById(R.id.saveButton)
        
        saveButton.setOnClickListener {
            saveNote()
        }
    }

    private fun loadNote() {
        if (isEditing && noteId != null) {
            lifecycleScope.launch {
                val note = repository.getNoteById(noteId!!)
                note?.let {
                    titleEditText.setText(it.title)
                    contentEditText.setText(it.content)
                    updateLastEditedText(it.lastEdited)
                }
            }
        } else {
            lastEditedTextView.visibility = android.view.View.GONE
        }
    }

    private fun updateLastEditedText(timestamp: Long) {
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
        lastEditedTextView.text = "Last edited: ${dateFormat.format(Date(timestamp))}"
        lastEditedTextView.visibility = android.view.View.VISIBLE
    }

    private fun saveNote() {
        val title = titleEditText.text.toString()
        val content = contentEditText.text.toString()
        
        if (!InputValidator.isValidTitle(title)) {
            titleEditText.error = "Title cannot be empty"
            Toast.makeText(this, "Please enter a title", Toast.LENGTH_SHORT).show()
            return
        }
        
        val trimmedTitle = InputValidator.trimTitle(title)
        
        lifecycleScope.launch {
            val note = if (isEditing && noteId != null) {
                val existingNote = repository.getNoteById(noteId!!)
                existingNote?.copy(
                    title = trimmedTitle,
                    content = content,
                    lastEdited = System.currentTimeMillis()
                ) ?: return@launch
            } else {
                com.example.notesapp.data.database.Note(
                    title = trimmedTitle,
                    content = content,
                    lastEdited = System.currentTimeMillis()
                )
            }
            
            if (isEditing) {
                repository.updateNote(note)
                Toast.makeText(this@EditorActivity, "Note updated", Toast.LENGTH_SHORT).show()
            } else {
                repository.insertNote(note)
                Toast.makeText(this@EditorActivity, "Note saved", Toast.LENGTH_SHORT).show()
            }
            
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
