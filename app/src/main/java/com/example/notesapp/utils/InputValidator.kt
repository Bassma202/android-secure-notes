package com.example.notesapp.utils

object InputValidator {
    fun isValidTitle(title: String?): Boolean {
        return !title.isNullOrBlank() && title.trim().isNotEmpty()
    }
    
    fun trimTitle(title: String?): String {
        return title?.trim() ?: ""
    }
    
    fun isValidNote(title: String?, content: String?): Boolean {
        return isValidTitle(title)
    }
}
