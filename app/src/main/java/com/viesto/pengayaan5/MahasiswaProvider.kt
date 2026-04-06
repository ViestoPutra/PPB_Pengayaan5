package com.viesto.pengayaan5

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.net.Uri
import com.viesto.pengayaan5.DatabaseHelper.Companion.COL_ID
import com.viesto.pengayaan5.DatabaseHelper.Companion.TABLE_MAHASISWA

class MahasiswaProvider : ContentProvider() {
    companion object {
        const val AUTHORITY = "com.viesto.pengayaan5.provider"
        val BASE_URI: Uri = Uri.parse("content://$AUTHORITY")
        val MAHASISWA_URI: Uri = Uri.withAppendedPath(BASE_URI, "mahasiswa")
        
        // UriMatcher untuk mengenali tipe URI
        private const val MAHASISWA_DIR = 1 // Semua baris
        private const val MAHASISWA_ITEM = 2 // Satu baris
        
        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "mahasiswa", MAHASISWA_DIR)
            addURI(AUTHORITY, "mahasiswa/#", MAHASISWA_ITEM)
        }
    }

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(): Boolean {
        dbHelper = DatabaseHelper(context!!)
        return true
    }

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?,
        selectionArgs: Array<String>?, sortOrder: String?
    ): Cursor? {
        val db = dbHelper.readableDatabase
        return when (uriMatcher.match(uri)) {
            MAHASISWA_DIR -> db.query(
                TABLE_MAHASISWA, projection,
                selection, selectionArgs, null, null, sortOrder
            )
            MAHASISWA_ITEM -> {
                val id = uri.lastPathSegment
                db.query(
                    TABLE_MAHASISWA, projection, "$COL_ID = ?",
                    arrayOf(id), null, null, null
                )
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val db = dbHelper.writableDatabase
        val id = db.insert(TABLE_MAHASISWA, null, values)
        context?.contentResolver?.notifyChange(uri, null)
        return Uri.withAppendedPath(MAHASISWA_URI, id.toString())
    }

    override fun update(
        uri: Uri, values: ContentValues?, selection: String?,
        selectionArgs: Array<String>?
    ): Int {
        val db = dbHelper.writableDatabase
        val count = db.update(TABLE_MAHASISWA, values, selection, selectionArgs)
        context?.contentResolver?.notifyChange(uri, null)
        return count
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        val db = dbHelper.writableDatabase
        val count = db.delete(TABLE_MAHASISWA, selection, selectionArgs)
        context?.contentResolver?.notifyChange(uri, null)
        return count
    }

    override fun getType(uri: Uri): String = when (uriMatcher.match(uri)) {
        MAHASISWA_DIR -> "vnd.android.cursor.dir/vnd.com.viesto.mahasiswa"
        MAHASISWA_ITEM -> "vnd.android.cursor.item/vnd.com.viesto.mahasiswa"
        else -> throw IllegalArgumentException("Unknown URI: $uri")
    }
}
