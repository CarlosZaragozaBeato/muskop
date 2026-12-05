package com.muskop.session

import java.io.File
import java.io.FileOutputStream

object SessionFileStore {
    fun read(file: File): SessionDocument = SessionImporter.fromJson(
        file.readText(Charsets.UTF_8),
    )

    fun writeAtomically(file: File, session: SessionDocument) {
        val parent = file.absoluteFile.parentFile
            ?: throw IllegalArgumentException("The session must have a destination directory")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IllegalStateException("The session directory could not be created")
        }
        val temporary = File.createTempFile(".${file.name}.", ".tmp", parent)

        try {
            FileOutputStream(temporary).use { output ->
                session.writeJson(output, prettyPrint = false)
                output.fd.sync()
            }
            if (!temporary.renameTo(file)) {
                throw java.io.IOException("The active session could not be replaced")
            }
        } finally {
            temporary.delete()
        }
    }
}

