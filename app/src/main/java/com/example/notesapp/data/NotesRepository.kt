package com.example.notesapp.data

import com.example.notesapp.data.database.Note
import com.example.notesapp.data.database.NoteDao
import kotlinx.coroutines.flow.Flow

class NotesRepository(private val noteDao: NoteDao) {
    val allNotes: Flow<List<Note>> = noteDao.getAllNotes()
    
    fun searchNotes(query: String): Flow<List<Note>> {
        val searchQuery = "%$query%"
        return noteDao.searchNotes(searchQuery)
    }
    
    suspend fun getNoteById(id: Long): Note? {
        return noteDao.getNoteById(id)
    }
    
    suspend fun insertNote(note: Note): Long {
        return noteDao.insertNote(note)
    }
    
    suspend fun updateNote(note: Note) {
        noteDao.updateNote(note)
    }
    
    suspend fun deleteNote(note: Note) {
        noteDao.deleteNote(note)
    }
}
