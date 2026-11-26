package com.example.notesapp

import android.app.Application
import com.example.notesapp.data.NotesRepository
import com.example.notesapp.data.database.NoteDatabase

class MyApp : Application() {
    val database by lazy { NoteDatabase.getDatabase(this) }
    val repository by lazy { NotesRepository(database.noteDao()) }
    
    override fun onCreate() {
        super.onCreate()
    }
}
