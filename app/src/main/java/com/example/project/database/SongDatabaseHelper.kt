package com.example.project.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.project.model.Playlist
import com.example.project.model.Song
import java.io.File
import java.io.FileOutputStream
import com.example.project.model.Artist

class SongDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val TAG = "SongDatabaseHelper"
        private const val DATABASE_NAME = "music.db"
        private const val DATABASE_VERSION = 3

        private const val TABLE_RECENTLY_PLAYED = "recently_played"
        private const val COL_RECENT_ID = "recent_id"
        private const val COL_RECENT_SONG_ID = "song_id"
        private const val COL_RECENT_USER_ID = "user_id"
        private const val COL_RECENT_TIMESTAMP = "timestamp"

        // Songs table
        private const val TABLE_SONGS = "songs"
        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_ARTIST = "artist"
        private const val COL_COVER_PATH = "coverPath"
        private const val COL_AUDIO_PATH = "audioPath"
        private const val COL_LYRICS = "lyrics"
        private const val COL_IS_FAVORITE = "isFavorite"
        private const val COL_ALBUM = "album"
        private const val COL_DURATION = "duration"

        // Playlists table
        private const val TABLE_PLAYLISTS = "playlists"
        private const val COL_PLAYLIST_ID = "id"
        private const val COL_PLAYLIST_NAME = "name"
        private const val COL_PLAYLIST_COVER_PATH = "coverPath"
        private const val COL_PLAYLIST_CREATED_AT = "created_at"

        // Playlist_Songs junction table
        private const val TABLE_PLAYLIST_SONGS = "playlist_songs"
        private const val COL_PS_PLAYLIST_ID = "playlist_id"
        private const val COL_PS_SONG_ID = "song_id"
        private const val COL_PLAYLIST_IS_FAVORITE = "isFavorite"

        //Phân loại
        private const val COL_PLAYLIST_TYPE = "type"
        const val TYPE_USER = 0
        const val TYPE_SUGGESTED = 1
        private const val COL_PS_POSITION = "position"

        // Search History table
        private const val TABLE_SEARCH_HISTORY = "search_history"
        private const val COL_HISTORY_ID = "history_id"
        private const val COL_HISTORY_KEYWORD = "keyword"

        // Genres tables
        private const val TABLE_GENRES = "genres"
        private const val COL_GENRE_ID = "genre_id"
        private const val COL_GENRE_NAME = "genre_name"

        private const val TABLE_SONG_GENRES = "song_genres"
        private const val COL_SG_SONG_ID = "song_id"
        private const val COL_SG_GENRE_ID = "genre_id"

        //Artist table
        private const val TABLE_ALBUMS = "albums"
        private const val COL_ALBUM_ID = "id"
        private const val COL_ALBUM_NAME = "name"
        private const val COL_ALBUM_ARTIST_ID = "artist_user_id"
        private const val COL_ALBUM_COVER = "coverPath"
        private const val COL_IS_PUBLIC = "is_public"
    }

    private val appContext: Context = context.applicationContext

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    // ĐÂY CHÍNH LÀ HÀM BẠN BỊ THIẾU ĐỂ FIX LỖI "FOREIGN KEY"
    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        try {
            // Tạo một Album ảo có ID = -1 để hứng các bài hát lẻ không thuộc album nào
            db.execSQL("INSERT OR IGNORE INTO albums (id, name, artist_user_id, coverPath, is_public) VALUES (-1, 'Bài hát lẻ', -1, NULL, 0)")
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi tạo album mặc định", e)
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        try {
            val createSongs = """
                CREATE TABLE $TABLE_SONGS (
                    $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_TITLE TEXT NOT NULL,
                    $COL_ARTIST TEXT,
                    $COL_COVER_PATH TEXT,
                    $COL_AUDIO_PATH TEXT,
                    $COL_LYRICS TEXT,
                    $COL_IS_FAVORITE INTEGER DEFAULT 0,
                    $COL_ALBUM TEXT,
                    $COL_DURATION TEXT,
                    album_id INTEGER DEFAULT -1,
                    artist_id INTEGER DEFAULT -1,
                    $COL_IS_PUBLIC INTEGER DEFAULT 0,
                    FOREIGN KEY(album_id) REFERENCES $TABLE_ALBUMS($COL_ALBUM_ID) ON DELETE SET DEFAULT
                )
            """.trimIndent()
            db.execSQL(createSongs)

            val createPlaylists = """
                CREATE TABLE $TABLE_PLAYLISTS (
                    $COL_PLAYLIST_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_PLAYLIST_NAME TEXT NOT NULL,
                    $COL_PLAYLIST_COVER_PATH TEXT,
                    $COL_PLAYLIST_IS_FAVORITE INTEGER DEFAULT 0,
                    $COL_PLAYLIST_TYPE INTEGER DEFAULT 0,
                    $COL_PLAYLIST_CREATED_AT INTEGER,
                    user_id INTEGER
                )
            """.trimIndent()
            db.execSQL(createPlaylists)

            val createPlaylistSongs = """
                CREATE TABLE $TABLE_PLAYLIST_SONGS (
                    $COL_PS_PLAYLIST_ID INTEGER,
                    $COL_PS_SONG_ID INTEGER,
                    $COL_PS_POSITION INTEGER DEFAULT 0,
                    PRIMARY KEY($COL_PS_PLAYLIST_ID, $COL_PS_SONG_ID),
                    FOREIGN KEY($COL_PS_PLAYLIST_ID) REFERENCES $TABLE_PLAYLISTS($COL_PLAYLIST_ID) ON DELETE CASCADE,
                    FOREIGN KEY($COL_PS_SONG_ID) REFERENCES $TABLE_SONGS($COL_ID) ON DELETE CASCADE
                )
                """.trimIndent()
            db.execSQL(createPlaylistSongs)

            val createArtists = """
                CREATE TABLE artists (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    userId INTEGER,
                    name TEXT NOT NULL,
                    imagePath TEXT
                )
                """.trimIndent()
            db.execSQL(createArtists)

            val createSearchHistory = """
                CREATE TABLE search_history (
                    history_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    keyword TEXT UNIQUE,
                    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
                )
                """.trimIndent()
            db.execSQL(createSearchHistory)

            val createGenres = """
                CREATE TABLE $TABLE_GENRES (
                    $COL_GENRE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_GENRE_NAME TEXT UNIQUE NOT NULL
                )
            """.trimIndent()
            db.execSQL(createGenres)

            val createSongGenres = """
            CREATE TABLE $TABLE_SONG_GENRES (
                $COL_SG_SONG_ID INTEGER,
                $COL_SG_GENRE_ID INTEGER,
                PRIMARY KEY($COL_SG_SONG_ID, $COL_SG_GENRE_ID),
                FOREIGN KEY($COL_SG_SONG_ID) REFERENCES $TABLE_SONGS($COL_ID) ON DELETE CASCADE,
                FOREIGN KEY($COL_SG_GENRE_ID) REFERENCES $TABLE_GENRES($COL_GENRE_ID) ON DELETE CASCADE
            )
        """.trimIndent()
            db.execSQL(createSongGenres)

            db.execSQL("""
            CREATE TABLE $TABLE_RECENTLY_PLAYED (
                $COL_RECENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_RECENT_SONG_ID INTEGER,
                $COL_RECENT_USER_ID INTEGER,
                $COL_RECENT_TIMESTAMP DATETIME DEFAULT CURRENT_TIMESTAMP,
                UNIQUE($COL_RECENT_SONG_ID, $COL_RECENT_USER_ID) ON CONFLICT REPLACE
            )
        """.trimIndent())

            val createAlbums = """
            CREATE TABLE $TABLE_ALBUMS (
                $COL_ALBUM_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ALBUM_NAME TEXT NOT NULL,
                $COL_ALBUM_ARTIST_ID INTEGER,
                $COL_ALBUM_COVER TEXT,
                is_public INTEGER DEFAULT 0,
                is_favorite INTEGER DEFAULT 0
            )
        """.trimIndent()
            db.execSQL(createAlbums)

            val dummyArtist = """
            INSERT INTO artists (userId, name, imagePath) 
            VALUES (2, 'Artist', null) -- 2 là ID mặc định của tài khoản Artist bên UserDB
        """.trimIndent()
            db.execSQL(dummyArtist)

            Log.d(TAG, "Đã tạo tất cả các bảng thành công")

        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi tạo database", e)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 1) {
            try {
                db.execSQL("ALTER TABLE $TABLE_PLAYLISTS ADD COLUMN $COL_PLAYLIST_CREATED_AT INTEGER")
                db.execSQL("UPDATE $TABLE_PLAYLISTS SET $COL_PLAYLIST_CREATED_AT = ${System.currentTimeMillis()} WHERE $COL_PLAYLIST_CREATED_AT IS NULL")
                Log.i(TAG, "Nâng cấp v10 thành công: Đã thêm cột created_at cho playlists")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v1", e) }
        }
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE $TABLE_ALBUMS ADD COLUMN is_favorite INTEGER DEFAULT 0")
                Log.i(TAG, "Nâng cấp v11 thành công: Đã thêm cột is_favorite cho albums")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v2", e) }
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE albums ADD COLUMN is_favorite INTEGER DEFAULT 0")
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi cập nhật v3: Cột is_favorite có thể đã tồn tại")
            }
        }
    }

    // --- QUẢN LÝ THỂ LOẠI (GENRES) ---
    fun addGenreToSong(songId: Long, genreName: String) {
        val db = writableDatabase
        val cleanGenre = genreName.trim()
        if (cleanGenre.isEmpty()) return
        val genreId: Long
        val cursor = db.query(TABLE_GENRES, arrayOf(COL_GENRE_ID), "$COL_GENRE_NAME = ?", arrayOf(cleanGenre), null, null, null)
        if (cursor.moveToFirst()) {
            genreId = cursor.getLong(0)
        } else {
            val values = ContentValues().apply { put(COL_GENRE_NAME, cleanGenre) }
            genreId = db.insert(TABLE_GENRES, null, values)
        }
        cursor.close()
        if (genreId != -1L) {
            val sgValues = ContentValues().apply {
                put(COL_SG_SONG_ID, songId)
                put(COL_SG_GENRE_ID, genreId)
            }
            db.insertWithOnConflict(TABLE_SONG_GENRES, null, sgValues, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    fun removeGenreFromSong(songId: Long, genreName: String) {
        val db = writableDatabase
        val query = "DELETE FROM $TABLE_SONG_GENRES WHERE $COL_SG_SONG_ID = ? AND $COL_SG_GENRE_ID IN (SELECT $COL_GENRE_ID FROM $TABLE_GENRES WHERE $COL_GENRE_NAME = ?)"
        db.execSQL(query, arrayOf(songId.toString(), genreName))
    }

    fun getGenresForSong(songId: Long): List<String> {
        val list = mutableListOf<String>()
        val query = "SELECT g.$COL_GENRE_NAME FROM $TABLE_GENRES g JOIN $TABLE_SONG_GENRES sg ON g.$COL_GENRE_ID = sg.$COL_SG_GENRE_ID WHERE sg.$COL_SG_SONG_ID = ?"
        readableDatabase.rawQuery(query, arrayOf(songId.toString())).use { cursor ->
            while (cursor.moveToNext()) list.add(cursor.getString(0))
        }
        return list
    }

    fun getSongsByGenre(genreName: String): List<Song> {
        val list = mutableListOf<Song>()
        val query = "SELECT s.* FROM $TABLE_SONGS s JOIN $TABLE_SONG_GENRES sg ON s.$COL_ID = sg.$COL_SG_SONG_ID JOIN $TABLE_GENRES g ON g.$COL_GENRE_ID = sg.$COL_SG_GENRE_ID WHERE g.$COL_GENRE_NAME = ? COLLATE NOCASE"
        readableDatabase.rawQuery(query, arrayOf(genreName)).use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        return list
    }


    // --- QUẢN LÝ BÀI HÁT (SONGS) ---
    fun getAllSongs(): List<Song> {
        val songs = mutableListOf<Song>()
        readableDatabase.query(TABLE_SONGS, null, "$COL_IS_PUBLIC = 1", null, null, null, "$COL_ID DESC").use { cursor ->
            while (cursor.moveToNext()) songs.add(cursorToSong(cursor))
        }
        return songs
    }

    fun getAllSongsForAdmin(): List<Song> {
        val songs = mutableListOf<Song>()
        // Truy vấn không có điều kiện is_public = 1
        readableDatabase.query(TABLE_SONGS, null, null, null, null, null, "$COL_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                songs.add(cursorToSong(cursor))
            }
        }
        return songs
    }

    fun getFavoriteSongs(): List<Song> {
        val songs = mutableListOf<Song>()
        readableDatabase.query(TABLE_SONGS, null, "$COL_IS_FAVORITE = 1 AND $COL_IS_PUBLIC = 1", null, null, null, "$COL_ID DESC").use { cursor ->
            while (cursor.moveToNext()) songs.add(cursorToSong(cursor))
        }
        return songs
    }

    fun toggleFavorite(songId: Long, isFav: Boolean) {
        val values = ContentValues().apply { put(COL_IS_FAVORITE, if (isFav) 1 else 0) }
        writableDatabase.update(TABLE_SONGS, values, "$COL_ID = ?", arrayOf(songId.toString()))
    }

    fun isSongFavorite(songId: Long): Boolean {
        readableDatabase.rawQuery("SELECT $COL_IS_FAVORITE FROM $TABLE_SONGS WHERE $COL_ID = ?", arrayOf(songId.toString())).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) == 1 else false
        }
    }

    fun searchSongs(query: String): List<Song> {
        val list = mutableListOf<Song>()
        val selection = "($COL_TITLE LIKE ? OR $COL_ARTIST LIKE ?) AND $COL_IS_PUBLIC = 1"
        val args = arrayOf("%$query%", "%$query%")
        readableDatabase.query(TABLE_SONGS, null, selection, args, null, null, "$COL_TITLE ASC").use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        getSongsByGenre(query).forEach { song -> if (list.none { it.id == song.id }) list.add(song) }
        return list
    }

    fun insertSong(title: String, artist: String, album: String? = null, durationMs: String? = null, coverUri: Uri? = null, audioUri: Uri? = null, lyrics: String? = null, albumId: Long = -1L, artistId: Int = -1, isPublic: Int = 0): Long {
        var finalDuration = durationMs
        var coverPath: String? = null
        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val bitmap = BitmapFactory.decodeStream(input) ?: return@let
                    val dir = File(appContext.filesDir, "covers")
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, "cover_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    coverPath = file.absolutePath
                }
            } catch (e: Exception) { Log.e(TAG, "Error cover", e) }
        }
        var audioPath: String? = null
        audioUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val dir = File(appContext.filesDir, "audios")
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, "audio_${System.currentTimeMillis()}.mp3")
                    FileOutputStream(file).use { input.copyTo(it) }
                    audioPath = file.absolutePath
                    finalDuration = getAudioDurationMs(audioPath!!)
                }
            } catch (e: Exception) { Log.e(TAG, "Error audio", e) }
        }
        val values = ContentValues().apply {
            put(COL_TITLE, title); put(COL_ARTIST, artist); put(COL_ALBUM, album)
            put(COL_DURATION, finalDuration); put(COL_COVER_PATH, coverPath)
            put(COL_AUDIO_PATH, audioPath); put(COL_LYRICS, lyrics)

            // XỬ LÝ ID ĐỂ TRÁNH LỖI FOREIGN KEY
            if (albumId != -1L) put("album_id", albumId) else putNull("album_id")
            if (artistId != -1) put("artist_id", artistId) else putNull("artist_id")

            put("is_public", isPublic)
        }
        return writableDatabase.insert(TABLE_SONGS, null, values)
    }

    fun updateSong(id: Long, title: String? = null, artist: String? = null, album: String? = null, durationMs: String? = null, audioUri: Uri? = null, lyrics: String? = null, coverUri: Uri? = null, albumId: Long? = null, isPublic: Int? = null): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues()
            title?.let { values.put(COL_TITLE, it) }
            artist?.let { values.put(COL_ARTIST, it) }
            album?.let { values.put(COL_ALBUM, it) }
            durationMs?.let { values.put(COL_DURATION, it) }
            lyrics?.let { values.put(COL_LYRICS, it) }

            // Cập nhật album_id với null an toàn
            albumId?.let {
                if (it != -1L) values.put("album_id", it) else values.putNull("album_id")
            }

            isPublic?.let { values.put("is_public", it) }
            coverUri?.let { uri ->
                try {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        val bitmap = BitmapFactory.decodeStream(input) ?: return@use

                        val dir = File(appContext.filesDir, "covers")
                        if (!dir.exists()) dir.mkdirs()

                        val file = File(dir, "cover_${System.currentTimeMillis()}.jpg")
                        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                        values.put(COL_COVER_PATH, file.absolutePath)
                    }
                } catch (e: Exception) { Log.e(TAG, "Lỗi cập nhật ảnh bìa", e) }
            }

            audioUri?.let { uri ->
                try {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->

                        val dir = File(appContext.filesDir, "audios")
                        if (!dir.exists()) dir.mkdirs()

                        val file = File(dir, "audio_${System.currentTimeMillis()}.mp3")
                        FileOutputStream(file).use { input.copyTo(it) }
                        values.put(COL_AUDIO_PATH, file.absolutePath)
                        values.put(COL_DURATION, getAudioDurationMs(file.absolutePath))
                    }
                } catch (e: Exception) { Log.e(TAG, "Lỗi cập nhật file âm thanh", e) }
            }
            val rows = db.update(TABLE_SONGS, values, "$COL_ID = ?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
            return rows > 0
        } catch (e: Exception) { return false } finally { db.endTransaction() }
    }

    fun deleteSong(songId: Long): Boolean {
        return writableDatabase.delete(TABLE_SONGS, "$COL_ID = ?", arrayOf(songId.toString())) > 0
    }

    fun updateSongPublicStatus(songId: Long, isPublic: Boolean): Boolean {
        val values = ContentValues().apply { put(COL_IS_PUBLIC, if (isPublic) 1 else 0) }
        return writableDatabase.update(TABLE_SONGS, values, "$COL_ID = ?", arrayOf(songId.toString())) > 0
    }

    fun getSongById(songId: Long): Song? {
        readableDatabase.query(TABLE_SONGS, null, "$COL_ID = ?", arrayOf(songId.toString()), null, null, null).use { cursor ->
            return if (cursor.moveToFirst()) cursorToSong(cursor) else null
        }
    }

    fun getSongsByArtist(artistName: String): List<Song> {
        val list = mutableListOf<Song>()
        val selection = "$COL_ARTIST = ? AND $COL_IS_PUBLIC = 1"
        readableDatabase.query(TABLE_SONGS, null, selection, arrayOf(artistName), null, null, "$COL_TITLE ASC").use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        return list
    }

    fun getSongsByArtistId(artistId: Int): List<Song> {
        val songs = mutableListOf<Song>()
        readableDatabase.query(TABLE_SONGS, null, "artist_id = ?", arrayOf(artistId.toString()), null, null, "$COL_ID DESC").use { cursor ->
            while (cursor.moveToNext()) songs.add(cursorToSong(cursor))
        }
        return songs
    }

    // --- QUẢN LÝ PLAYLISTS ---

    fun getPlaylistById(playlistId: Long): Playlist? {
        val query = "SELECT * FROM $TABLE_PLAYLISTS WHERE $COL_PLAYLIST_ID = ?"
        readableDatabase.rawQuery(query, arrayOf(playlistId.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_IS_FAVORITE)) == 1
                val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_CREATED_AT))
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?", arrayOf(playlistId.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                return Playlist(playlistId, name, cover, count, isFav, type, createdAt)
            }
        }
        return null
    }

    fun getAllPlaylists(userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        val selection = "user_id = ? OR $COL_PLAYLIST_TYPE = ?"
        val args = arrayOf(userId.toString(), TYPE_SUGGESTED.toString())
        readableDatabase.query(TABLE_PLAYLISTS, null, selection, args, null, null, "$COL_PLAYLIST_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_IS_FAVORITE)) == 1
                val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_CREATED_AT))
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?", arrayOf(id.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                list.add(Playlist(id, name, cover, count, isFav, type, createdAt))
            }
        }
        return list
    }

    fun getUserPlaylists(userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        readableDatabase.query(TABLE_PLAYLISTS, null, "user_id = ? AND $COL_PLAYLIST_TYPE = ?", arrayOf(userId.toString(), TYPE_USER.toString()), null, null, "$COL_PLAYLIST_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_IS_FAVORITE)) == 1
                val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_CREATED_AT))
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?", arrayOf(id.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                list.add(Playlist(id, name, cover, count, isFav, TYPE_USER, createdAt))
            }
        }
        return list
    }

    fun getSuggestedPlaylists(userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        readableDatabase.query(TABLE_PLAYLISTS, null, "$COL_PLAYLIST_TYPE = ?", arrayOf(TYPE_SUGGESTED.toString()), null, null, "$COL_PLAYLIST_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_IS_FAVORITE)) == 1
                val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_CREATED_AT))
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?", arrayOf(id.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                list.add(Playlist(id, name, cover, count, isFav, type, createdAt))
            }
        }
        return list
    }

    fun insertPlaylist(name: String, userId: Int, coverUri: Uri? = null, type: Int = TYPE_USER): Long {
        var coverPath: String? = null
        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(File(appContext.filesDir, "playlist_covers"), "pc_${System.currentTimeMillis()}.jpg")
                    if (!file.parentFile.exists()) file.parentFile.mkdirs()
                    FileOutputStream(file).use { BitmapFactory.decodeStream(input).compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    coverPath = file.absolutePath
                }
            } catch (e: Exception) {}
        }
        val values = ContentValues().apply {
            put(COL_PLAYLIST_NAME, name); put(COL_PLAYLIST_COVER_PATH, coverPath)
            put(COL_PLAYLIST_TYPE, type); put("user_id", userId)
            put(COL_PLAYLIST_CREATED_AT, System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_PLAYLISTS, null, values)
    }

    fun deletePlaylist(playlistId: Long): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.delete(TABLE_PLAYLIST_SONGS, "$COL_PS_PLAYLIST_ID = ?", arrayOf(playlistId.toString()))
            val rows = db.delete(TABLE_PLAYLISTS, "$COL_PLAYLIST_ID = ?", arrayOf(playlistId.toString()))
            db.setTransactionSuccessful()
            rows > 0
        } catch (e: Exception) { false } finally { db.endTransaction() }
    }

    fun updatePlaylist(id: Long, name: String, coverUri: Uri? = null): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply { put(COL_PLAYLIST_NAME, name) }
        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(File(appContext.filesDir, "playlist_covers"), "pc_${System.currentTimeMillis()}.jpg")
                    if (!file.parentFile.exists()) file.parentFile.mkdirs()
                    FileOutputStream(file).use { BitmapFactory.decodeStream(input).compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    values.put(COL_PLAYLIST_COVER_PATH, file.absolutePath)
                }
            } catch (e: Exception) { Log.e(TAG, "Lỗi khi cập nhật ảnh playlist", e) }
        }
        return db.update(TABLE_PLAYLISTS, values, "$COL_PLAYLIST_ID = ?", arrayOf(id.toString())) > 0
    }

    fun setPlaylistBannerStatus(playlistId: Long, isBanner: Boolean): Boolean {
        val values = ContentValues().apply { put(COL_PLAYLIST_TYPE, if (isBanner) TYPE_SUGGESTED else TYPE_USER) }
        return writableDatabase.update(TABLE_PLAYLISTS, values, "$COL_PLAYLIST_ID = ?", arrayOf(playlistId.toString())) > 0
    }

    fun toggleFavoritePlaylist(id: Long, isFavorite: Boolean) {
        val values = ContentValues().apply { put(COL_PLAYLIST_IS_FAVORITE, if (isFavorite) 1 else 0) }
        writableDatabase.update(TABLE_PLAYLISTS, values, "$COL_PLAYLIST_ID = ?", arrayOf(id.toString()))
    }

    fun getFavoritePlaylists(userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        readableDatabase.query(TABLE_PLAYLISTS, null, "$COL_PLAYLIST_IS_FAVORITE = 1", null, null, null, "$COL_PLAYLIST_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))
                val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_CREATED_AT))
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?", arrayOf(id.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                list.add(Playlist(id, name, cover, count, true, type, createdAt))
            }
        }
        return list
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long): Boolean {
        val values = ContentValues().apply { put(COL_PS_PLAYLIST_ID, playlistId); put(COL_PS_SONG_ID, songId) }
        return writableDatabase.insertWithOnConflict(TABLE_PLAYLIST_SONGS, null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L
    }

    fun updatePlaylistName(playlistId: Long, newName: String): Boolean {
        val values = ContentValues().apply { put(COL_PLAYLIST_NAME, newName) }
        return writableDatabase.update(TABLE_PLAYLISTS, values, "$COL_PLAYLIST_ID = ?", arrayOf(playlistId.toString())) > 0
    }

    fun isPlaylistFavorite(playlistId: Long): Boolean {
        val query = "SELECT $COL_PLAYLIST_IS_FAVORITE FROM $TABLE_PLAYLISTS WHERE $COL_PLAYLIST_ID = ?"
        readableDatabase.rawQuery(query, arrayOf(playlistId.toString())).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getInt(0) == 1
        }
        return false
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long): Boolean {
        return writableDatabase.delete(TABLE_PLAYLIST_SONGS, "$COL_PS_PLAYLIST_ID = ? AND $COL_PS_SONG_ID = ?", arrayOf(playlistId.toString(), songId.toString())) > 0
    }

    fun getSongsInPlaylist(playlistId: Long): List<Song> {
        val list = mutableListOf<Song>()
        val query = "SELECT s.* FROM $TABLE_SONGS s INNER JOIN $TABLE_PLAYLIST_SONGS ps ON s.$COL_ID = ps.$COL_PS_SONG_ID WHERE ps.$COL_PS_PLAYLIST_ID = ?"
        readableDatabase.rawQuery(query, arrayOf(playlistId.toString())).use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        return list
    }

    fun getSongsNotInPlaylist(playlistId: Long): List<Song> {
        val list = mutableListOf<Song>()
        val query = """
            SELECT * FROM $TABLE_SONGS 
            WHERE $COL_ID NOT IN (
                SELECT $COL_PS_SONG_ID 
                FROM $TABLE_PLAYLIST_SONGS 
                WHERE $COL_PS_PLAYLIST_ID = ?
            ) AND $COL_IS_PUBLIC = 1
        """.trimIndent()
        readableDatabase.rawQuery(query, arrayOf(playlistId.toString())).use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        return list
    }

    // --- QUẢN LÝ ALBUMS ---

    fun getAllAlbums(): List<Playlist> {
        val list = mutableListOf<Playlist>()
        val db = readableDatabase
        // Truy vấn tất cả album từ mới đến cũ
        db.query(TABLE_ALBUMS, null, null, null, null, null, "$COL_ALBUM_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ALBUM_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_NAME))
                val artistUserId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ALBUM_ARTIST_ID))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_COVER))
                val isPublic = cursor.getInt(cursor.getColumnIndexOrThrow("is_public"))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow("is_favorite")) == 1

                // Lấy số lượng bài hát trong album này
                val count = db.rawQuery("SELECT COUNT(*) FROM $TABLE_SONGS WHERE album_id = ?", arrayOf(id.toString())).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }

                list.add(Playlist(id, name, cover, count, isFav, isPublic, artistUserId.toLong()))
            }
        }
        return list
    }

    fun getAlbumById(albumId: Long): Playlist? {
        readableDatabase.query(TABLE_ALBUMS, null, "$COL_ALBUM_ID = ?", arrayOf(albumId.toString()), null, null, null).use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_COVER))
                val isPublic = cursor.getInt(cursor.getColumnIndexOrThrow("is_public"))
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_SONGS WHERE album_id = ?", arrayOf(albumId.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                return Playlist(albumId, name, cover, count, false, isPublic)
            }
        }
        return null
    }

    fun insertAlbum(name: String, artistUserId: Int, coverUri: Uri? = null, isPublic: Int = 0): Long {
        var coverPath: String? = null
        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(File(appContext.filesDir, "album_covers"), "ac_${System.currentTimeMillis()}.jpg")
                    if (!file.parentFile.exists()) file.parentFile.mkdirs()
                    FileOutputStream(file).use { BitmapFactory.decodeStream(input).compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    coverPath = file.absolutePath
                }
            } catch (e: Exception) {}
        }
        val values = ContentValues().apply { put(COL_ALBUM_NAME, name); put(COL_ALBUM_ARTIST_ID, artistUserId); put(COL_ALBUM_COVER, coverPath); put("is_public", isPublic) }
        return writableDatabase.insert(TABLE_ALBUMS, null, values)
    }

    fun getAlbumsByArtist(artistUserId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        readableDatabase.query(TABLE_ALBUMS, null, "$COL_ALBUM_ARTIST_ID = ?", arrayOf(artistUserId.toString()), null, null, "$COL_ALBUM_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ALBUM_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_NAME))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_COVER))
                val isPublic = cursor.getInt(cursor.getColumnIndexOrThrow("is_public"))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow("is_favorite")) == 1
                val count = readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_SONGS WHERE album_id = ?", arrayOf(id.toString())).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
                list.add(Playlist(id, name, cover, count, isFav, isPublic, artistUserId.toLong()))
            }
        }
        return list
    }

    fun getSongsByAlbum(albumId: Long): List<Song> {
        val list = mutableListOf<Song>()
        readableDatabase.query(TABLE_SONGS, null, "album_id = ?", arrayOf(albumId.toString()), null, null, null).use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        return list
    }

    // --- HÀM XÓA ALBUM NHƯNG GIỮ LẠI BÀI HÁT ---
    fun deleteAlbumOnly(albumId: Long): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            // Bước 1: Cập nhật tất cả bài hát thuộc album này về trạng thái "Không thuộc album nào"
            val values = ContentValues().apply {
                put("album_id", -1L) // Hoặc putNull("album_id") tùy logic của bạn
            }
            db.update(TABLE_SONGS, values, "album_id = ?", arrayOf(albumId.toString()))

            // Bước 2: Bây giờ mới xóa Album
            val rows = db.delete(TABLE_ALBUMS, "$COL_ALBUM_ID = ?", arrayOf(albumId.toString()))

            db.setTransactionSuccessful()
            rows > 0
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xóa Album: ${e.message}")
            false
        } finally {
            db.endTransaction()
        }
    }

    fun updateAlbum(id: Long, name: String, coverUri: Uri? = null, isPublic: Int = 0): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_ALBUM_NAME, name)
            put("is_public", isPublic)
        }
        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(File(appContext.filesDir, "album_covers"), "ac_${System.currentTimeMillis()}.jpg")
                    if (!file.parentFile.exists()) file.parentFile.mkdirs()
                    FileOutputStream(file).use { BitmapFactory.decodeStream(input).compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    values.put(COL_ALBUM_COVER, file.absolutePath)
                }
            } catch (e: Exception) {}
        }
        return db.update(TABLE_ALBUMS, values, "$COL_ALBUM_ID = ?", arrayOf(id.toString())) > 0
    }

    // --- QUẢN LÝ ALBUM YÊU THÍCH ---
    // 1. LẤY DANH SÁCH ALBUM YÊU THÍCH (CHO TAB FAVORITE)
    fun getFavoriteAlbums(): List<Playlist> {
        val list = mutableListOf<Playlist>()
        // Chú ý: Điều kiện phải chính xác là "is_favorite = 1"
        readableDatabase.query(TABLE_ALBUMS, null, "is_favorite = 1", null, null, null, "$COL_ALBUM_ID DESC").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ALBUM_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_NAME))
                val artistUserId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ALBUM_ARTIST_ID))
                val cover = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM_COVER))
                val isPublic = cursor.getInt(cursor.getColumnIndexOrThrow("is_public"))

                var count = 0
                readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_SONGS WHERE album_id = ?", arrayOf(id.toString())).use { c ->
                    if (c.moveToFirst()) count = c.getInt(0)
                }

                // Chú ý biến thứ 5 (isFavorite) phải được set là true
                list.add(Playlist(id, name, cover, count, true, isPublic, artistUserId.toLong()))
            }
        }
        return list
    }

    // 2. LƯU TRẠNG THÁI KHI BẤM NÚT TRÁI TIM
    fun toggleFavoriteAlbum(albumId: Long, isFavorite: Boolean) {
        val values = ContentValues().apply {
            // Chú ý: Tên cột bắt buộc phải là "is_favorite"
            put("is_favorite", if (isFavorite) 1 else 0)
        }
        writableDatabase.update(TABLE_ALBUMS, values, "$COL_ALBUM_ID = ?", arrayOf(albumId.toString()))
    }

    // 3. KIỂM TRA TRẠNG THÁI LÚC MỚI MỞ MÀN HÌNH
    fun isAlbumFavorite(albumId: Long): Boolean {
        readableDatabase.rawQuery(
            "SELECT is_favorite FROM $TABLE_ALBUMS WHERE $COL_ALBUM_ID = ?",
            arrayOf(albumId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getInt(0) == 1
            }
        }
        return false
    }

    // --- QUẢN LÝ NGHỆ SĨ (ARTISTS) ---

    fun getArtistById(artistId: Int): Artist? {
        readableDatabase.rawQuery("SELECT * FROM artists WHERE id = ?", arrayOf(artistId.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                val uId = if (!cursor.isNull(cursor.getColumnIndexOrThrow("userId"))) cursor.getInt(cursor.getColumnIndexOrThrow("userId")) else null
                val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                val img = cursor.getString(cursor.getColumnIndexOrThrow("imagePath"))
                return Artist(artistId, uId, name, img)
            }
        }
        return null
    }

    fun updateArtist(artistId: Int, name: String, imageUri: Uri? = null): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply { put("name", name) }
        imageUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(File(appContext.filesDir, "artists"), "art_${System.currentTimeMillis()}.jpg")
                    if (!file.parentFile.exists()) file.parentFile.mkdirs()
                    FileOutputStream(file).use { input.copyTo(it) }
                    values.put("imagePath", file.absolutePath)
                }
            } catch (e: Exception) {}
        }
        return db.update("artists", values, "id = ?", arrayOf(artistId.toString())) > 0
    }

    fun updateArtistAvatar(userId: Int, newPath: String): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("imagePath", newPath)
        }

        return db.update("artists", values, "userId = ?", arrayOf(userId.toString())) > 0
    }

    fun insertArtist(userId: Int, name: String, imagePath: String?): Long {
        val values = ContentValues().apply {
            put("userId", userId)
            put("name", name)
            put("imagePath", imagePath)
        }
        return writableDatabase.insert("artists", null, values)
    }

    fun insertArtist(userId: Int, name: String, imageUri: Uri?): Long {
        var path: String? = null
        imageUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(File(appContext.filesDir, "artists"), "art_${System.currentTimeMillis()}.jpg")
                    if (!file.parentFile.exists()) file.parentFile.mkdirs()
                    FileOutputStream(file).use { input.copyTo(it) }
                    path = file.absolutePath
                }
            } catch (e: Exception) {}
        }
        val values = ContentValues().apply { put("userId", userId); put("name", name); put("imagePath", path) }
        return writableDatabase.insert("artists", null, values)
    }

    fun getAllArtists(): List<Artist> {
        val list = mutableListOf<Artist>()
        readableDatabase.rawQuery("SELECT * FROM artists", null).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                val uId = if (!cursor.isNull(cursor.getColumnIndexOrThrow("userId"))) cursor.getInt(cursor.getColumnIndexOrThrow("userId")) else null
                val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                val img = cursor.getString(cursor.getColumnIndexOrThrow("imagePath"))
                list.add(Artist(id, uId, name, img))
            }
        }
        return list
    }

    fun deleteArtist(artistId: Int): Boolean {
        return writableDatabase.delete("artists", "id = ?", arrayOf(artistId.toString())) > 0
    }

    fun deleteArtistByUserId(userId: Int): Boolean {
        val db = writableDatabase
        return db.delete("artists", "userId = ?", arrayOf(userId.toString())) > 0
    }

    // --- LỊCH SỬ & PHÁT GẦN ĐÂY ---
    fun insertRecentlyPlayed(songId: Long, userId: Int) {
        val values = ContentValues().apply { put(COL_RECENT_SONG_ID, songId); put(COL_RECENT_USER_ID, userId) }
        writableDatabase.insertWithOnConflict(TABLE_RECENTLY_PLAYED, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getRecentlyPlayedSongs(userId: Int): List<Song> {
        val list = mutableListOf<Song>()
        val query = "SELECT s.* FROM $TABLE_SONGS s INNER JOIN $TABLE_RECENTLY_PLAYED r ON s.$COL_ID = r.$COL_RECENT_SONG_ID WHERE r.$COL_RECENT_USER_ID = ? AND s.$COL_IS_PUBLIC = 1 ORDER BY r.$COL_RECENT_TIMESTAMP DESC LIMIT 10"
        readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) list.add(cursorToSong(cursor))
        }
        return list
    }

    fun insertSearchHistory(keyword: String) {
        if (keyword.isBlank()) return
        val values = ContentValues().apply { put(COL_HISTORY_KEYWORD, keyword.trim()) }
        writableDatabase.insertWithOnConflict(TABLE_SEARCH_HISTORY, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getSearchHistory(): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT $COL_HISTORY_KEYWORD FROM $TABLE_SEARCH_HISTORY ORDER BY $COL_HISTORY_ID DESC LIMIT 10", null).use { cursor ->
            while (cursor.moveToNext()) list.add(cursor.getString(0))
        }
        return list
    }

    fun deleteHistoryItem(keyword: String): Boolean {
        return writableDatabase.delete(TABLE_SEARCH_HISTORY, "$COL_HISTORY_KEYWORD = ?", arrayOf(keyword)) > 0
    }

    fun clearSearchHistory() { writableDatabase.delete(TABLE_SEARCH_HISTORY, null, null) }

    // --- HELPER METHODS ---
    private fun getAudioDurationMs(path: String): String? {
        return try {
            val ret = android.media.MediaMetadataRetriever()
            ret.setDataSource(path)
            val d = ret.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            ret.release(); d
        } catch (e: Exception) { null }
    }

    private fun cursorToSong(cursor: Cursor): Song {
        return Song(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
            coverPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_COVER_PATH)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
            artist = cursor.getString(cursor.getColumnIndexOrThrow(COL_ARTIST)),
            audioPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_AUDIO_PATH)),
            lyrics = cursor.getString(cursor.getColumnIndexOrThrow(COL_LYRICS)),
            isFavorite = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_FAVORITE)) == 1,
            album = cursor.getString(cursor.getColumnIndexOrThrow(COL_ALBUM)),
            duration = cursor.getString(cursor.getColumnIndexOrThrow(COL_DURATION)),
            albumId = cursor.getLong(cursor.getColumnIndexOrThrow("album_id")),
            artistId = cursor.getInt(cursor.getColumnIndexOrThrow("artist_id")),
            isPublic = cursor.getInt(cursor.getColumnIndexOrThrow("is_public"))
        )
    }
}