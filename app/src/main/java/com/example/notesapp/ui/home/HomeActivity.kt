package com.example.notesapp.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.SearchView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notesapp.MyApp
import com.example.notesapp.R
import com.example.notesapp.data.database.Note
import com.example.notesapp.ui.adapters.NotesAdapter
import com.example.notesapp.ui.editor.EditorActivity
import com.example.notesapp.ui.lock.LockActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: NotesAdapter
    private lateinit var emptyStateTextView: TextView
    private lateinit var fab: FloatingActionButton
    private lateinit var searchView: SearchView

    private val app: MyApp by lazy { application as MyApp }
    private val repository by lazy { app.repository }

    private var isSearching = false
    private var currentSearchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        setupSecurity()
        setupToolbar()
        setupViews()
        setupRecyclerView()
        setupFab()
        observeNotes()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = getString(R.string.app_name)
    }

    private fun setupSecurity() {
        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )
    }

    private fun setupViews() {
        recyclerView = findViewById(R.id.recyclerView)
        emptyStateTextView = findViewById(R.id.emptyStateTextView)
        fab = findViewById(R.id.fab)
    }

    private fun setupRecyclerView() {
        adapter = NotesAdapter(
            notes = emptyList(),
            onNoteClick = { note ->
                val i = Intent(this, com.example.notesapp.ui.lock.LockActivity::class.java).apply {
                    putExtra(com.example.notesapp.ui.lock.LockActivity.EXTRA_MODE,
                        com.example.notesapp.ui.lock.LockActivity.MODE_NOTE
                    )
                    putExtra(com.example.notesapp.ui.lock.LockActivity.EXTRA_TARGET_NOTE_ID, note.id)
                }
                startActivity(i)
            },
            onNoteLongClick = { note ->
                showDeleteDialog(note)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }


    private fun setupFab() {
        fab.setOnClickListener {
            openEditor(null)
        }
    }

    private fun observeNotes() {
        lifecycleScope.launch {
            if (isSearching && currentSearchQuery.isNotEmpty()) {
                repository.searchNotes(currentSearchQuery).collect { notes ->
                    updateUI(notes)
                }
            } else {
                repository.allNotes.collect { notes ->
                    updateUI(notes)
                }
            }
        }
    }

    private fun updateUI(notes: List<Note>) {
        adapter.updateNotes(notes)

        if (notes.isEmpty()) {
            emptyStateTextView.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyStateTextView.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun openEditor(noteId: Long?) {
        val intent = Intent(this, EditorActivity::class.java).apply {
            if (noteId != null) {
                putExtra(EditorActivity.EXTRA_NOTE_ID, noteId)
            }
        }
        startActivity(intent)
    }

    private fun showDeleteDialog(note: Note) {
        AlertDialog.Builder(this)
            .setTitle("Delete Note")
            .setMessage("Are you sure you want to delete '${note.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    repository.deleteNote(note)
                    Toast.makeText(this@HomeActivity, "Note deleted", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_home, menu)
        val searchItem = menu.findItem(R.id.action_search)
        searchView = searchItem.actionView as SearchView

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false

            override fun onQueryTextChange(newText: String?): Boolean {
                currentSearchQuery = newText ?: ""
                isSearching = currentSearchQuery.isNotEmpty()
                observeNotes()
                return true
            }
        })

        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_search -> true
            else -> super.onOptionsItemSelected(item)
        }
    }
}
