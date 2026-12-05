package com.muskop.android.session

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import com.muskop.session.SessionDocument
import com.muskop.session.SessionFactory
import com.muskop.session.SessionFileStore
import com.muskop.session.SessionImporter
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidSessionRepository(context: Context) {
    private val appContext = context.applicationContext
    private val activeSessionFile = File(appContext.filesDir, "sessions/active-session.muskop.json")

    suspend fun loadActive(): SessionDocument? = withContext(Dispatchers.IO) {
        if (!activeSessionFile.exists()) return@withContext null
        SessionFileStore.read(activeSessionFile)
    }

    suspend fun create(username: String): SessionDocument = withContext(Dispatchers.IO) {
        val session = SessionFactory.create(username)
        save(session)
        session
    }

    suspend fun importFrom(uri: Uri): SessionDocument = withContext(Dispatchers.IO) {
        val text = appContext.contentResolver.readText(uri)
        val session = SessionImporter.fromJson(text)
        save(session)
        session
    }

    suspend fun save(session: SessionDocument) = withContext(Dispatchers.IO) {
        SessionFileStore.writeAtomically(activeSessionFile, session)
    }

    suspend fun exportTo(uri: Uri, session: SessionDocument) = withContext(Dispatchers.IO) {
        appContext.contentResolver.openOutputStream(uri, "wt")
            ?.use { stream -> session.writeJson(stream) }
            ?: throw IllegalStateException("The export destination could not be opened")
    }

    private fun ContentResolver.readText(uri: Uri): String = openInputStream(uri)
        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        ?: throw IllegalArgumentException("The selected file could not be opened")
}
