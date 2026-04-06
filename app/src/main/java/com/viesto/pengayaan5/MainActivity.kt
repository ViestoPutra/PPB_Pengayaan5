package com.viesto.pengayaan5

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.viesto.pengayaan5.ui.theme.Pengayaan5Theme
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

// --- 1. SETUP DATASTORE ---
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
val USER_NAME_KEY = stringPreferencesKey("user_name")

// --- 3.2, 3.3 & Bagian 4: SQLite Helper ---
class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    companion object {
        const val DATABASE_NAME = "universitas.db"
        const val DATABASE_VERSION = 1
        const val TABLE_MAHASISWA = "mahasiswa"
        const val COL_ID = "id"
        const val COL_NAMA = "nama"
        const val COL_NIM = "nim"
        const val COL_PRODI = "prodi"
        const val COL_IPK = "ipk"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_MAHASISWA (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAMA TEXT NOT NULL,
                $COL_NIM TEXT UNIQUE NOT NULL,
                $COL_PRODI TEXT NOT NULL,
                $COL_IPK REAL DEFAULT 0.0
            )""".trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MAHASISWA")
        onCreate(db)
    }

    // CREATE
    fun insertMahasiswa(nama: String, nim: String, prodi: String, ipk: Float): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_NAMA, nama)
            put(COL_NIM, nim)
            put(COL_PRODI, prodi)
            put(COL_IPK, ipk)
        }
        return db.insert(TABLE_MAHASISWA, null, values).also { db.close() }
    }

    // READ ALL
    fun getAllMahasiswa(): List<Mahasiswa> {
        val list = mutableListOf<Mahasiswa>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_MAHASISWA ORDER BY $COL_NAMA ASC", null)
        cursor.use { cur ->
            while (cur.moveToNext()) {
                list.add(Mahasiswa(
                    id = cur.getInt(cur.getColumnIndexOrThrow(COL_ID)),
                    nama = cur.getString(cur.getColumnIndexOrThrow(COL_NAMA)),
                    nim = cur.getString(cur.getColumnIndexOrThrow(COL_NIM)),
                    prodi = cur.getString(cur.getColumnIndexOrThrow(COL_PRODI)),
                    ipk = cur.getFloat(cur.getColumnIndexOrThrow(COL_IPK)),
                ))
            }
        }
        db.close()
        return list
    }

    fun deleteMahasiswa(id: Int): Int {
        val db = writableDatabase
        return db.delete(TABLE_MAHASISWA, "$COL_ID = ?", arrayOf(id.toString())).also { db.close() }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Pengayaan5Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        DataStoreExampleScreen()
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        SharedPreferencesExampleScreen()
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        InternalStorageExampleScreen()
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        ExternalStorageExampleScreen()
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        SQLiteExampleScreen()
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                        ContentProviderConsumerScreen() // Baru: 5.5
                    }
                }
            }
        }
    }
}

// ... Layar sebelumnya tetap ada (DataStore, SharedPreferences, dll) ...

@Composable
fun DataStoreExampleScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userNameFlow = remember { context.dataStore.data.map { it[USER_NAME_KEY] ?: "Tamu" } }
    val savedName by userNameFlow.collectAsState(initial = "Loading...")
    var inputName by remember { mutableStateOf("") }
    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("1. Modern: DataStore", style = MaterialTheme.typography.titleLarge)
        Text("Halo, $savedName!")
        OutlinedTextField(value = inputName, onValueChange = { inputName = it }, label = { Text("Nama (DataStore)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { scope.launch { context.dataStore.edit { it[USER_NAME_KEY] = inputName }; inputName = "" } }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Simpan ke DataStore") }
    }
}

@Composable
fun SharedPreferencesExampleScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE) }
    var username by remember { mutableStateOf(prefs.getString("username", "Belum ada") ?: "Belum ada") }
    Column(modifier = Modifier.padding(16.dp)) {
        Text("2.1 Tradisional: SharedPreferences", style = MaterialTheme.typography.titleLarge)
        Text("Username: $username")
        Button(onClick = { 
            val editor = prefs.edit(); editor.putString("username", "mahasiswa123"); editor.apply()
            username = "mahasiswa123"
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Set Username: mahasiswa123") }
    }
}

@Composable
fun InternalStorageExampleScreen() {
    val context = LocalContext.current
    var fileContent by remember { mutableStateOf("Belum ada data") }
    var input by remember { mutableStateOf("") }
    Column(modifier = Modifier.padding(16.dp)) {
        Text("2.2 Internal Storage (Privat)", style = MaterialTheme.typography.titleLarge)
        Text("Isi: $fileContent")
        OutlinedTextField(value = input, onValueChange = { input = it }, label = { Text("Tulis ke Internal") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { context.openFileOutput("data.txt", Context.MODE_PRIVATE).use { it.write(input.toByteArray()) }; input = "" }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Tulis File") }
        Button(onClick = { try { fileContent = context.openFileInput("data.txt").bufferedReader().use { it.readText() } } catch(e:Exception){ fileContent = "Kosong" } }, modifier = Modifier.fillMaxWidth()) { Text("Baca File") }
    }
}

@Composable
fun ExternalStorageExampleScreen() {
    val context = LocalContext.current
    var pathInfo by remember { mutableStateOf("Klik tombol untuk simpan file") }
    Column(modifier = Modifier.padding(16.dp)) {
        Text("2.3 External Storage (Scoped)", style = MaterialTheme.typography.titleLarge)
        Text(pathInfo, style = MaterialTheme.typography.bodySmall)
        Button(onClick = {
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "external_data.txt")
            file.writeText("Data disimpan di External Storage")
            pathInfo = "File tersimpan di:\n${file.absolutePath}"
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Simpan File ke External") }
    }
}

@Composable
fun SQLiteExampleScreen() {
    val context = LocalContext.current
    val dbHelper = remember { DatabaseHelper(context) }
    var mhsList by remember { mutableStateOf(listOf<Mahasiswa>()) }
    var nama by remember { mutableStateOf("") }
    var nim by remember { mutableStateOf("") }
    var prodi by remember { mutableStateOf("") }
    var ipk by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(16.dp)) {
        Text("3. & 4. SQLite & Cursor", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nim, onValueChange = { nim = it }, label = { Text("NIM") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = prodi, onValueChange = { prodi = it }, label = { Text("Prodi") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ipk, onValueChange = { ipk = it }, label = { Text("IPK") }, modifier = Modifier.fillMaxWidth())
        
        Button(onClick = {
            if (nama.isNotBlank() && nim.isNotBlank()) {
                dbHelper.insertMahasiswa(nama, nim, prodi, ipk.toFloatOrNull() ?: 0f)
                nama = ""; nim = ""; prodi = ""; ipk = ""
                mhsList = dbHelper.getAllMahasiswa()
            }
        }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Simpan via SQLite") }

        Button(onClick = { mhsList = dbHelper.getAllMahasiswa() }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Tampilkan Semua") }
        
        mhsList.forEach { mhs ->
            Text("- ${mhs.nama} (${mhs.nim})", style = MaterialTheme.typography.bodySmall)
        }
    }
}

// --- Bagian 5.5: Mengkonsumsi Content Provider ---
@Composable
fun ContentProviderConsumerScreen() {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val MAHASISWA_URI = Uri.parse("content://com.viesto.pengayaan5.provider/mahasiswa")
    
    var providerData by remember { mutableStateOf(listOf<String>()) }

    Column(modifier = Modifier.padding(16.dp)) {
        Text("5. Content Provider Consumer", style = MaterialTheme.typography.titleLarge)
        Text("Mengakses data melalui ContentResolver (URI)", style = MaterialTheme.typography.bodySmall)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Button(
            onClick = {
                val values = ContentValues().apply {
                    put("nama", "Siti Rahayu")
                    put("nim", "202310001")
                    put("prodi", "Ilmu Komputer")
                    put("ipk", 3.8f)
                }
                val newUri = resolver.insert(MAHASISWA_URI, values)
                Log.d("Provider", "Inserted: $newUri")
                Toast.makeText(context, "Insert via Provider Berhasil!", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Insert via Provider (Siti Rahayu)")
        }
        
        Button(
            onClick = {
                val list = mutableListOf<String>()
                // 5.5 Query menggunakan ContentResolver
                resolver.query(
                    MAHASISWA_URI,
                    null, // columns
                    null, // selection
                    null, // selection args
                    "nama ASC" // sort order
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val nama = cursor.getString(cursor.getColumnIndexOrThrow("nama"))
                        val nim = cursor.getString(cursor.getColumnIndexOrThrow("nim"))
                        list.add("$nama ($nim)")
                    }
                }
                providerData = list
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
        ) {
            Text("Load via Provider (Query)")
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        providerData.forEach { data ->
            Text("• $data", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
