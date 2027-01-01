package com.mzboard

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class Sound(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val audio: String,
    val image: String?,
    val category: String,
    val favorite: Boolean,
    val start: Long,
    val end: Long
)

object Store {
    fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(c: Context): List<Sound> = try {
        val a = JSONArray(File(c.filesDir, "sounds.json").readText())
        List(a.length()) { i ->
            val o = a.getJSONObject(i)
            Sound(
                o.getString("id"), o.getString("name"), o.getString("audio"),
                o.optString("image").ifEmpty { null }, o.getString("category"),
                o.getBoolean("favorite"), o.getLong("start"), o.getLong("end")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun save(c: Context, list: List<Sound>) {
        val a = JSONArray()
        list.forEach {
            a.put(
                JSONObject().put("id", it.id).put("name", it.name).put("audio", it.audio)
                    .put("image", it.image ?: "").put("category", it.category)
                    .put("favorite", it.favorite).put("start", it.start).put("end", it.end)
            )
        }
        try {
            val tmp = File(c.filesDir, "sounds.tmp")
            tmp.writeText(a.toString())
            tmp.renameTo(File(c.filesDir, "sounds.json"))
        } catch (_: Exception) {
        }
    }

    fun newFile(c: Context, ext: String): File {
        val dir = File(c.filesDir, "media").apply { mkdirs() }
        return File(dir, "${UUID.randomUUID()}.$ext")
    }

    fun copy(c: Context, uri: Uri): String? {
        val file = newFile(c, "dat")
        return try {
            c.contentResolver.openInputStream(uri)!!.use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            file.absolutePath
        } catch (_: Exception) {
            file.delete()
            null
        }
    }

    fun delete(path: String?) {
        if (path != null) File(path).delete()
    }
}
