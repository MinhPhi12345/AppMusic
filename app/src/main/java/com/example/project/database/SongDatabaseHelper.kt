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
import java.io.IOException
import com.example.project.model.Artist

class SongDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val TAG = "SongDatabaseHelper"
        private const val DATABASE_NAME = "music.db"
        // 1. ĐỔI VERSION LÊN 8
        private const val DATABASE_VERSION = 9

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
        private const val COL_HISTORY_TIMESTAMP = "timestamp"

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
        private const val COL_ALBUM_ARTIST_ID = "artist_user_id" // ID của Nghệ sĩ
        private const val COL_ALBUM_COVER = "coverPath"
        private const val COL_IS_PUBLIC = "is_public"

    }
    private val appContext: Context = context.applicationContext

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        try {
            // 1. Bảng bài hát (songs)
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
                    $COL_IS_PUBLIC INTEGER DEFAULT 0, -- 0: Riêng tư, 1: Công khai
                    FOREIGN KEY(album_id) REFERENCES $TABLE_ALBUMS($COL_ALBUM_ID) ON DELETE SET DEFAULT
                )
            """.trimIndent()
            db.execSQL(createSongs)

            // 2. Bảng danh sách phát (playlists)
            val createPlaylists = """
                CREATE TABLE $TABLE_PLAYLISTS (
                    $COL_PLAYLIST_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_PLAYLIST_NAME TEXT NOT NULL,
                    $COL_PLAYLIST_COVER_PATH TEXT,
                    $COL_PLAYLIST_IS_FAVORITE INTEGER DEFAULT 0,
                    $COL_PLAYLIST_TYPE INTEGER DEFAULT 0,
                    user_id INTEGER -- Thêm cột này để lưu ID từ UserDatabaseHelper
                )
            """.trimIndent()
            db.execSQL(createPlaylists)

            // 3. Bảng trung gian (playlist_songs)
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

            // 4. Bảng nghệ sĩ (artists)
            val createArtists = """
                CREATE TABLE artists (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    userId INTEGER, -- Liên kết với tài khoản User
                    name TEXT NOT NULL,
                    imagePath TEXT
                )
                """.trimIndent()
            db.execSQL(createArtists)

            // 5. Bảng lịch sử tìm kiếm (search_history)
            val createSearchHistory = """
                CREATE TABLE search_history (
                    history_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    keyword TEXT UNIQUE,
                    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
                )
                """.trimIndent()
            db.execSQL(createSearchHistory)

            // 6. Bảng Thể loại (genres)
            val createGenres = """
                CREATE TABLE $TABLE_GENRES (
                    $COL_GENRE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_GENRE_NAME TEXT UNIQUE NOT NULL
                )
            """.trimIndent()
            db.execSQL(createGenres)

            // 7. Bảng trung gian Bài hát - Thể loại (song_genres)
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

            // 2. THÊM is_public VÀO CÂU TẠO BẢNG ALBUMS
            val createAlbums = """
            CREATE TABLE $TABLE_ALBUMS (
                $COL_ALBUM_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_ALBUM_NAME TEXT NOT NULL,
                $COL_ALBUM_ARTIST_ID INTEGER,
                $COL_ALBUM_COVER TEXT,
                is_public INTEGER DEFAULT 0
            )
        """.trimIndent()
            db.execSQL(createAlbums)

            android.util.Log.d(TAG, "Đã tạo tất cả các bảng thành công")

        } catch (e: Exception) {
            android.util.Log.e(TAG, "Lỗi khi tạo database", e)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            try {
                val createSearchHistory = """
            CREATE TABLE IF NOT EXISTS $TABLE_SEARCH_HISTORY (
                $COL_HISTORY_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_HISTORY_KEYWORD TEXT UNIQUE, 
                $COL_HISTORY_TIMESTAMP DATETIME DEFAULT CURRENT_TIMESTAMP
            )
        """.trimIndent()
                db.execSQL(createSearchHistory)
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v2", e) }
        }

        if (oldVersion < 3) {
            try {
                db.execSQL("CREATE TABLE IF NOT EXISTS $TABLE_GENRES ($COL_GENRE_ID INTEGER PRIMARY KEY AUTOINCREMENT, $COL_GENRE_NAME TEXT UNIQUE NOT NULL)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS $TABLE_SONG_GENRES (
                        $COL_SG_SONG_ID INTEGER,
                        $COL_SG_GENRE_ID INTEGER,
                        PRIMARY KEY($COL_SG_SONG_ID, $COL_SG_GENRE_ID),
                        FOREIGN KEY($COL_SG_SONG_ID) REFERENCES $TABLE_SONGS($COL_ID) ON DELETE CASCADE,
                        FOREIGN KEY($COL_SG_GENRE_ID) REFERENCES $TABLE_GENRES($COL_GENRE_ID) ON DELETE CASCADE
                    )
                """.trimIndent())
                Log.i(TAG, "Đã nâng cấp database lên v3: Thêm bảng thể loại")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v3", e) }
        }

        if (oldVersion < 4) {
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS $TABLE_RECENTLY_PLAYED (
                        $COL_RECENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        $COL_RECENT_SONG_ID INTEGER,
                        $COL_RECENT_USER_ID INTEGER,
                        $COL_RECENT_TIMESTAMP DATETIME DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE($COL_RECENT_SONG_ID, $COL_RECENT_USER_ID) ON CONFLICT REPLACE
                    )
                """.trimIndent())
                db.execSQL("ALTER TABLE $TABLE_PLAYLISTS ADD COLUMN user_id INTEGER")
                db.execSQL("UPDATE $TABLE_PLAYLISTS SET user_id = 1 WHERE user_id IS NULL")
                Log.i(TAG, "Nâng cấp v4 thành công: Đã tạo bảng recently_played")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v4", e) }
        }

        if (oldVersion < 5) {
            try {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS $TABLE_ALBUMS (
                        $COL_ALBUM_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                        $COL_ALBUM_NAME TEXT NOT NULL,
                        $COL_ALBUM_ARTIST_ID INTEGER,
                        $COL_ALBUM_COVER TEXT
                    )
                """.trimIndent())
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN album_id INTEGER DEFAULT -1")
                Log.i(TAG, "Nâng cấp v5 thành công: Đã tạo bảng albums")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v5", e) }
        }

        if (oldVersion < 6) {
            try {
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN artist_id INTEGER DEFAULT -1")
                Log.i(TAG, "Nâng cấp v6 thành công: Đã thêm cột artist_id")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v6 (Cột artist_id có thể đã tồn tại)", e) }
        }

        if (oldVersion < 7) {
            try {
                db.execSQL("ALTER TABLE $TABLE_SONGS ADD COLUMN $COL_IS_PUBLIC INTEGER DEFAULT 0")
                db.execSQL("UPDATE $TABLE_SONGS SET $COL_IS_PUBLIC = 1 WHERE artist_id = -1")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v7", e) }
        }

        // 3. THÊM LOGIC NÂNG CẤP V8 ĐỂ SỬA LỖI ALBUM
        if (oldVersion < 8) {
            try {
                db.execSQL("ALTER TABLE $TABLE_ALBUMS ADD COLUMN is_public INTEGER DEFAULT 0")
                Log.i(TAG, "Nâng cấp v8 thành công: Đã thêm is_public cho bảng albums")
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi nâng cấp v8", e)
            }
        }

        if (oldVersion < 9) {
            try {
                // Đang trong giai đoạn phát triển, cách nhanh nhất là xóa bảng cũ tạo bảng mới
                db.execSQL("DROP TABLE IF EXISTS artists")
                val createArtists = """
                    CREATE TABLE artists (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        userId INTEGER, 
                        name TEXT NOT NULL,
                        imagePath TEXT
                    )
                    """.trimIndent()
                db.execSQL(createArtists)
                Log.i(TAG, "Nâng cấp v9 thành công: Đã tạo lại bảng artists với cột userId")
            } catch (e: Exception) { Log.e(TAG, "Lỗi nâng cấp v9", e) }
        }
    }

    // --- QUẢN LÝ THỂ LOẠI ---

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
        val query = """
            DELETE FROM $TABLE_SONG_GENRES 
            WHERE $COL_SG_SONG_ID = ? 
            AND $COL_SG_GENRE_ID IN (SELECT $COL_GENRE_ID FROM $TABLE_GENRES WHERE $COL_GENRE_NAME = ?)
        """.trimIndent()
        db.execSQL(query, arrayOf(songId.toString(), genreName))
    }

    fun getGenresForSong(songId: Long): List<String> {
        val list = mutableListOf<String>()
        val query = """
            SELECT g.$COL_GENRE_NAME FROM $TABLE_GENRES g
            JOIN $TABLE_SONG_GENRES sg ON g.$COL_GENRE_ID = sg.$COL_SG_GENRE_ID
            WHERE sg.$COL_SG_SONG_ID = ?
        """.trimIndent()

        readableDatabase.rawQuery(query, arrayOf(songId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.getString(0))
            }
        }
        return list
    }

    fun getSongsByGenre(genreName: String): List<Song> {
        val list = mutableListOf<Song>()
        val query = """
            SELECT s.* FROM $TABLE_SONGS s
            JOIN $TABLE_SONG_GENRES sg ON s.$COL_ID = sg.$COL_SG_SONG_ID
            JOIN $TABLE_GENRES g ON g.$COL_GENRE_ID = sg.$COL_SG_GENRE_ID
            WHERE g.$COL_GENRE_NAME = ? COLLATE NOCASE
        """.trimIndent()

        readableDatabase.rawQuery(query, arrayOf(genreName)).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }
        return list
    }

    private fun copyResourceToInternalFile(resId: Int, fileName: String, subDir: String = "covers"): String? {
        return try {
            val dir = File(appContext.filesDir, subDir)
            if (!dir.exists() && !dir.mkdirs()) return null

            val file = File(dir, fileName)
            if (file.exists()) return file.absolutePath

            appContext.resources.openRawResource(resId).use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "Lỗi copy resource $resId → $fileName", e)
            null
        }
    }

    fun getAllSongs(): List<Song> {
        val songs = mutableListOf<Song>()
        readableDatabase.query(
            TABLE_SONGS,
            null,
            "$COL_IS_PUBLIC = 1", // Chỉ lấy nhạc đã công khai
            null, null, null, "$COL_ID DESC"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    songs.add(cursorToSong(cursor))
                } while (cursor.moveToNext())
            }
        }
        return songs
    }

    fun getFavoriteSongs(): List<Song> {
        val songs = mutableListOf<Song>()
        readableDatabase.query(
            TABLE_SONGS,
            null,
            "$COL_IS_FAVORITE = 1 AND $COL_IS_PUBLIC = 1", // Thêm điều kiện IsPublic
            null, null, null, "$COL_ID DESC"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    songs.add(cursorToSong(cursor))
                } while (cursor.moveToNext())
            }
        }
        return songs
    }

    fun toggleFavorite(songId: Long, isFav: Boolean) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COL_IS_FAVORITE, if (isFav) 1 else 0)
        }
        db.update(TABLE_SONGS, values, "$COL_ID = ?", arrayOf(songId.toString()))
    }

    fun isSongFavorite(songId: Long): Boolean {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT $COL_IS_FAVORITE FROM $TABLE_SONGS WHERE $COL_ID = ?",
            arrayOf(songId.toString())
        )

        var favorite = false
        if (cursor.moveToFirst()) {
            favorite = cursor.getInt(0) == 1
        }
        cursor.close()
        return favorite
    }

    fun searchSongs(query: String): List<Song> {
        val list = mutableListOf<Song>()
        val db = readableDatabase
        val selection = "($COL_TITLE LIKE ? OR $COL_ARTIST LIKE ?) AND $COL_IS_PUBLIC = 1"
        val args = arrayOf("%$query%", "%$query%")

        db.query(TABLE_SONGS, null, selection, args, null, null, "$COL_TITLE ASC").use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }

        val songsByGenre = getSongsByGenre(query)
        for (song in songsByGenre) {
            if (list.none { it.id == song.id }) {
                list.add(song)
            }
        }

        Log.d("DB_CHECK", "Query: $query -> Found: ${list.size} bài")
        return list
    }

    fun insertSong(
        title: String,
        artist: String,
        album: String? = null,
        durationMs: String? = null,
        coverUri: Uri? = null,
        audioUri: Uri? = null,
        lyrics: String? = null,
        albumId: Long = -1L,
        artistId: Int = -1,
        isPublic: Int = 0
    ): Long {
        var finalDuration = durationMs
        writableDatabase.use { db ->
            var coverPath: String? = null

            coverUri?.let { uri ->
                try {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        val bitmap = BitmapFactory.decodeStream(input)
                            ?: run {
                                Log.e(TAG, "Không decode được bitmap từ Uri: $uri")
                                return@let
                            }

                        val coversDir = File(appContext.filesDir, "covers")
                        if (!coversDir.exists() && !coversDir.mkdirs()) {
                            Log.e(TAG, "Không tạo được thư mục covers")
                            return@let
                        }

                        val fileName = "cover_${System.currentTimeMillis()}.jpg"

                        val file = File(coversDir, fileName)

                        FileOutputStream(file).use { out ->
                            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                                Log.w(TAG, "Compress bitmap thất bại cho file $fileName")
                            }
                        }

                        coverPath = file.absolutePath

                    } ?: Log.e(TAG, "Không mở được InputStream từ Uri: $uri")
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi khi lưu ảnh cover từ Uri", e)
                }
            }

            var finalAudioPath: String? = null

            audioUri?.let { uri ->
                try {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->

                        val dir = File(appContext.filesDir, "audios")
                        if (!dir.exists()) dir.mkdirs()

                        val fileName = "audio_${System.currentTimeMillis()}.mp3"
                        val file = File(dir, fileName)

                        FileOutputStream(file).use { output ->
                            input.copyTo(output)
                        }

                        finalAudioPath = file.absolutePath
                        finalDuration = getAudioDurationMs(finalAudioPath!!)
                        Log.d(TAG, "Đã tính được duration: $finalDuration")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi lưu audio", e)
                }
            }

            val values = ContentValues().apply {
                put(COL_TITLE, title)
                put(COL_ARTIST, artist)
                put(COL_ALBUM, album)
                put(COL_DURATION, finalDuration)
                put(COL_COVER_PATH, coverPath)
                put(COL_AUDIO_PATH, finalAudioPath)
                put(COL_LYRICS, lyrics)
                if (albumId != -1L) put("album_id", albumId) else putNull("album_id")
                if (artistId != -1) put("artist_id", artistId) else putNull("artist_id")
                put("is_public", isPublic)
            }
            return db.insert(TABLE_SONGS, null, values)
        }
    }

    fun updateSong(
        id: Long,
        title: String? = null,
        artist: String? = null,
        album: String? = null,
        durationMs: String? = null,
        audioUri: Uri? = null,
        lyrics: String? = null,
        coverUri: Uri? = null,
        albumId: Long? = null,
        isPublic: Int? = null
    ): Boolean {
        writableDatabase.use { db ->
            var success = false

            db.beginTransaction()
            try {
                val values = ContentValues()

                title?.let { values.put(COL_TITLE, it) }
                artist?.let { values.put(COL_ARTIST, it) }
                album?.let { values.put(COL_ALBUM, it) }
                durationMs?.let { values.put(COL_DURATION, it) }
                lyrics?.let { values.put(COL_LYRICS, it) }
                albumId?.let { values.put("album_id", it) }
                isPublic?.let { values.put("is_public", it) }

                coverUri?.let { uri ->
                    var oldCoverPath: String? = null
                    db.query(
                        TABLE_SONGS,
                        arrayOf(COL_COVER_PATH),
                        "$COL_ID = ?",
                        arrayOf(id.toString()),
                        null, null, null
                    ).use { cursor ->
                        if (cursor.moveToFirst()) {
                            oldCoverPath = cursor.getString(0)
                        }
                    }

                    var newCoverPath: String? = null
                    try {
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            val bitmap = BitmapFactory.decodeStream(input)
                                ?: throw IOException("Không decode được bitmap từ Uri")

                            val coversDir = File(appContext.filesDir, "covers")
                            if (!coversDir.exists() && !coversDir.mkdirs()) {
                                throw IOException("Không tạo được thư mục covers")
                            }

                            val fileName = "cover_${System.currentTimeMillis()}.jpg"
                            val file = File(coversDir, fileName)

                            FileOutputStream(file).use { out ->
                                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                                    throw IOException("Compress bitmap thất bại")
                                }
                            }

                            newCoverPath = file.absolutePath
                            values.put(COL_COVER_PATH, newCoverPath)
                        } ?: throw IOException("Không mở được InputStream từ Uri")
                    } catch (e: Exception) {
                        Log.e(TAG, "Lỗi khi cập nhật ảnh bìa cho bài hát id=$id", e)
                    }

                    oldCoverPath?.let { path ->
                        if (path != newCoverPath) {
                            try {
                                val oldFile = File(path)
                                if (oldFile.exists() && !oldFile.delete()) {
                                    Log.w(TAG, "Không xóa được file ảnh cũ: $path")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Lỗi khi xóa file ảnh cũ: $path", e)
                            }
                        }
                    }
                }

                audioUri?.let { uri ->
                    var oldAudioPath: String? = null

                    db.query(
                        TABLE_SONGS,
                        arrayOf(COL_AUDIO_PATH),
                        "$COL_ID = ?",
                        arrayOf(id.toString()),
                        null, null, null
                    ).use { cursor ->
                        if (cursor.moveToFirst()) {
                            oldAudioPath = cursor.getString(0)
                        }
                    }

                    var newAudioPath: String? = null

                    try {
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            val dir = File(appContext.filesDir, "audios")
                            if (!dir.exists()) dir.mkdirs()

                            val fileName = "audio_${System.currentTimeMillis()}.mp3"
                            val file = File(dir, fileName)

                            FileOutputStream(file).use { output ->
                                input.copyTo(output)
                            }

                            newAudioPath = file.absolutePath
                            values.put(COL_AUDIO_PATH, newAudioPath)

                            val newDurationMs = getAudioDurationMs(newAudioPath)
                            values.put(COL_DURATION, newDurationMs)

                        } ?: throw IOException("Không mở được InputStream audio")

                    } catch (e: Exception) {
                        Log.e(TAG, "Lỗi khi cập nhật audio id=$id", e)
                    }

                    oldAudioPath?.let { path ->
                        if (path != newAudioPath) {
                            try {
                                val oldFile = File(path)
                                if (oldFile.exists() && !oldFile.delete()) {
                                    Log.w(TAG, "Không xóa được audio cũ: $path")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Lỗi xóa audio cũ: $path", e)
                            }
                        }
                    }
                }

                val rows = db.update(
                    TABLE_SONGS,
                    values,
                    "$COL_ID = ?",
                    arrayOf(id.toString())
                )

                success = rows > 0
                if (success) {
                    db.setTransactionSuccessful()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi update bài hát id=$id", e)
            } finally {
                db.endTransaction()
            }

            return success
        }
    }

    fun deleteSong(songId: Long): Boolean {
        writableDatabase.use { db ->
            var coverPath: String? = null
            var audioPath: String? = null

            db.query(
                TABLE_SONGS,
                arrayOf(COL_COVER_PATH, COL_AUDIO_PATH),
                "$COL_ID = ?",
                arrayOf(songId.toString()),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    coverPath = cursor.getString(0)
                    audioPath = cursor.getString(1)
                }
            }

            val rowsDeleted = try {
                db.delete(TABLE_SONGS, "$COL_ID = ?", arrayOf(songId.toString()))
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi xóa bài hát ID $songId", e)
                0
            }

            coverPath?.let { path ->
                try {
                    val file = File(path)
                    if (file.exists() && !file.delete()) {
                        Log.w(TAG, "Không xóa được file ảnh: $path")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi khi xóa file ảnh: $path", e)
                }
            }

            audioPath?.let { path ->
                try {
                    val file = File(path)
                    if (file.exists() && !file.delete()) {
                        Log.w(TAG, "Không xóa được file audio: $path")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi khi xóa file audio: $path", e)
                }
            }

            return rowsDeleted > 0
        }
    }

    fun updateSongPublicStatus(songId: Long, isPublic: Boolean): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_IS_PUBLIC, if (isPublic) 1 else 0)
        }
        return db.update(TABLE_SONGS, values, "$COL_ID = ?", arrayOf(songId.toString())) > 0
    }

    fun getAllPlaylists(userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        val db = readableDatabase

        // Lọc: (Playlist của chính tôi) HOẶC (Playlist hệ thống - TYPE_SUGGESTED)
        // Giả sử Admin luôn tạo playlist với type = TYPE_SUGGESTED (1)
        val selection = "user_id = ? OR $COL_PLAYLIST_TYPE = ?"
        val selectionArgs = arrayOf(userId.toString(), TYPE_SUGGESTED.toString())

        db.query(
            TABLE_PLAYLISTS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COL_PLAYLIST_NAME ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val coverPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))
                val isFavorite = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_IS_FAVORITE)) == 1

                // Đếm số bài hát
                val count = db.rawQuery(
                    "SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?",
                    arrayOf(id.toString())
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

                list.add(Playlist(id, name, coverPath, count, isFavorite, type))
            }
        }
        return list
    }

    fun toggleFavoritePlaylist(id: Long, isFavorite: Boolean) {
        val values = ContentValues()
        values.put("isFavorite", if (isFavorite) 1 else 0)

        writableDatabase.update(
            TABLE_PLAYLISTS,
            values,
            "$COL_PLAYLIST_ID=?",
            arrayOf(id.toString())
        )
    }

    fun getFavoritePlaylists(userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()

        // ĐÃ SỬA: Chỉ lọc theo is_favorite = 1.
        // Bỏ điều kiện AND user_id = ? để Artist cũng thấy được Playlist hệ thống đã thích.
        val selection = "$COL_PLAYLIST_IS_FAVORITE = 1"

        readableDatabase.query(
            TABLE_PLAYLISTS,
            null,
            selection,
            null, // Không cần truyền selectionArgs nữa vì không còn dấu "?"
            null,
            null,
            "$COL_PLAYLIST_NAME ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val coverPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))

                // Tính số lượng bài hát trong playlist đó
                val count = readableDatabase.rawQuery(
                    "SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?",
                    arrayOf(id.toString())
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

                // Mặc định là true vì đang ở trong tab Yêu thích
                list.add(Playlist(id, name, coverPath, count, true, type))
            }
        }

        return list
    }

    fun insertPlaylist(name: String, userId: Int, coverUri: Uri? = null, type: Int = TYPE_USER): Long {
        var coverPath: String? = null

        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val bitmap = BitmapFactory.decodeStream(input) ?: return -1L
                    val dir = File(appContext.filesDir, "playlist_covers")
                    if (!dir.exists() && !dir.mkdirs()) return -1L

                    val fileName = "playlist_cover_${System.currentTimeMillis()}.jpg"
                    val file = File(dir, fileName)

                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    coverPath = file.absolutePath
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi lưu cover playlist từ Uri", e)
            }
        }

        val values = ContentValues().apply {
            put(COL_PLAYLIST_NAME, name)
            put(COL_PLAYLIST_COVER_PATH, coverPath)
            put(COL_PLAYLIST_IS_FAVORITE, 0)
            put(COL_PLAYLIST_TYPE, type)
            put("user_id", userId)
        }
        return writableDatabase.insert(TABLE_PLAYLISTS, null, values)
    }

    fun updatePlaylist(
        id: Long,
        name: String? = null,
        coverUri: Uri? = null
    ): Boolean {
        writableDatabase.use { db ->
            var success = false

            db.beginTransaction()
            try {
                val values = ContentValues()

                name?.let { values.put(COL_PLAYLIST_NAME, it) }

                coverUri?.let { uri ->
                    var oldCoverPath: String? = null
                    db.query(
                        TABLE_PLAYLISTS,
                        arrayOf(COL_PLAYLIST_COVER_PATH),
                        "$COL_PLAYLIST_ID = ?",
                        arrayOf(id.toString()),
                        null, null, null
                    ).use { cursor ->
                        if (cursor.moveToFirst()) {
                            oldCoverPath = cursor.getString(0)
                        }
                    }

                    var newCoverPath: String? = null
                    try {
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            val bitmap = BitmapFactory.decodeStream(input)
                                ?: throw IOException("Không decode được bitmap từ Uri")

                            val dir = File(appContext.filesDir, "playlist_covers")
                            if (!dir.exists() && !dir.mkdirs()) {
                                throw IOException("Không tạo được thư mục playlist_covers")
                            }

                            val fileName = "playlist_cover_${System.currentTimeMillis()}.jpg"
                            val file = File(dir, fileName)

                            FileOutputStream(file).use { out ->
                                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                                    throw IOException("Compress bitmap thất bại")
                                }
                            }

                            newCoverPath = file.absolutePath
                            values.put(COL_PLAYLIST_COVER_PATH, newCoverPath)
                        } ?: throw IOException("Không mở được InputStream từ Uri")
                    } catch (e: Exception) {
                        Log.e(TAG, "Lỗi khi cập nhật ảnh bìa playlist id=$id", e)
                    }

                    oldCoverPath?.let { path ->
                        if (path != newCoverPath) {
                            try {
                                val oldFile = File(path)
                                if (oldFile.exists() && !oldFile.delete()) {
                                    Log.w(TAG, "Không xóa được file ảnh playlist cũ: $path")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Lỗi xóa file ảnh playlist cũ: $path", e)
                            }
                        }
                    }
                }

                val rows = db.update(
                    TABLE_PLAYLISTS,
                    values,
                    "$COL_PLAYLIST_ID = ?",
                    arrayOf(id.toString())
                )

                success = rows > 0
                if (success) {
                    db.setTransactionSuccessful()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi update playlist id=$id", e)
            } finally {
                db.endTransaction()
            }

            return success
        }
    }

    fun createPlaylist(name: String, coverPath: String?, type: Int): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COL_PLAYLIST_NAME, name)
            put(COL_PLAYLIST_COVER_PATH, coverPath)
            put(COL_PLAYLIST_TYPE, type)
            put(COL_PLAYLIST_IS_FAVORITE, 0)
        }
        return db.insert(TABLE_PLAYLISTS, null, values)
    }

    fun deletePlaylist(playlistId: Long): Boolean {
        writableDatabase.use { db ->

            var coverPath: String? = null

            db.query(
                TABLE_PLAYLISTS,
                arrayOf(COL_PLAYLIST_COVER_PATH),
                "$COL_PLAYLIST_ID = ?",
                arrayOf(playlistId.toString()),
                null, null, null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    coverPath = cursor.getString(0)
                }
            }

            val rowsDeleted = db.delete(
                TABLE_PLAYLISTS,
                "$COL_PLAYLIST_ID = ?",
                arrayOf(playlistId.toString())
            )

            coverPath?.let { path ->
                try {
                    val file = File(path)
                    if (file.exists() && !file.delete()) {
                        Log.w(TAG, "Không xóa được file ảnh playlist: $path")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Lỗi khi xóa file ảnh playlist", e)
                }
            }

            return rowsDeleted > 0
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long): Boolean {
        val db = writableDatabase

        val cursor = db.rawQuery(
            "SELECT MAX(position) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?",
            arrayOf(playlistId.toString())
        )

        var nextPosition = 0
        if (cursor.moveToFirst()) {
            nextPosition = cursor.getInt(0) + 1
        }
        cursor.close()

        val values = ContentValues().apply {
            put(COL_PS_PLAYLIST_ID, playlistId)
            put(COL_PS_SONG_ID, songId)
            put("position", nextPosition)
        }

        return db.insertWithOnConflict(
            TABLE_PLAYLIST_SONGS,
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long): Boolean {
        val rows = writableDatabase.delete(
            TABLE_PLAYLIST_SONGS,
            "$COL_PS_PLAYLIST_ID = ? AND $COL_PS_SONG_ID = ?",
            arrayOf(playlistId.toString(), songId.toString())
        )
        return rows > 0
    }

    fun isPlaylistFavorite(id: Long): Boolean {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT $COL_PLAYLIST_IS_FAVORITE FROM $TABLE_PLAYLISTS WHERE $COL_PLAYLIST_ID = ?",
            arrayOf(id.toString())
        )
        var favorite = false
        if (cursor.moveToFirst()) {
            favorite = cursor.getInt(0) == 1
        }
        cursor.close()
        return favorite
    }

    fun getSongsInPlaylist(playlistId: Long): List<Song> {
        val songs = mutableListOf<Song>()
        val db = readableDatabase

        val query = """
        SELECT s.* FROM $TABLE_SONGS s
        INNER JOIN $TABLE_PLAYLIST_SONGS ps ON s.$COL_ID = ps.$COL_PS_SONG_ID
        WHERE ps.$COL_PS_PLAYLIST_ID = ?
    """.trimIndent()

        db.rawQuery(query, arrayOf(playlistId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                songs.add(cursorToSong(cursor))
            }
        }
        return songs
    }

    fun getAllSongsSorted(): List<Song> {
        val songs = mutableListOf<Song>()
        readableDatabase.use { db ->
            db.query(
                TABLE_SONGS,
                null,
                "$COL_IS_PUBLIC = 1",
                null, null, null,
                "$COL_TITLE ASC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    songs.add(cursorToSong(cursor))
                }
            }
        }
        return songs
    }

    fun getSongsNotInPlaylist(playlistId: Long): List<Song> {
        val list = mutableListOf<Song>()
        readableDatabase.rawQuery("""
            SELECT s.* FROM $TABLE_SONGS s
            WHERE s.$COL_ID NOT IN (
                SELECT $COL_PS_SONG_ID FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?
            )
            ORDER BY s.$COL_TITLE
        """.trimIndent(), arrayOf(playlistId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }
        return list
    }

    fun getUserPlaylists(userId: Int): List<Playlist> {
        return getPlaylistsByType(TYPE_USER, userId)
    }

    fun getSuggestedPlaylists(userId: Int): List<Playlist> {
        return getPlaylistsByType(TYPE_SUGGESTED, userId)
    }

    private fun getPlaylistsByType(type: Int, userId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        val db = readableDatabase

        val selection: String
        val selectionArgs: Array<String>

        if (type == TYPE_SUGGESTED) {
            // Nếu là hàng gợi ý (Banner/Hệ thống): Lấy tất cả playlist có type này, không phân biệt user
            selection = "$COL_PLAYLIST_TYPE = ?"
            selectionArgs = arrayOf(type.toString())
        } else {
            // Nếu là playlist của User: Chỉ lấy của chính user đó
            selection = "$COL_PLAYLIST_TYPE = ? AND user_id = ?"
            selectionArgs = arrayOf(type.toString(), userId.toString())
        }

        db.query(
            TABLE_PLAYLISTS, null, selection, selectionArgs, null, null, "$COL_PLAYLIST_NAME ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_PLAYLIST_ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_NAME))
                val coverPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_PLAYLIST_COVER_PATH))
                val isFav = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_IS_FAVORITE)) == 1
                val pType = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PLAYLIST_TYPE))

                val count = db.rawQuery(
                    "SELECT COUNT(*) FROM $TABLE_PLAYLIST_SONGS WHERE $COL_PS_PLAYLIST_ID = ?",
                    arrayOf(id.toString())
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

                list.add(Playlist(id, name, coverPath, count, isFav, pType))
            }
        }
        return list
    }

    fun getSongCount(): Int {
        readableDatabase.use { db ->
            db.rawQuery("SELECT COUNT(*) FROM $TABLE_SONGS", null).use { cursor ->
                return if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        }
    }

    private fun getAudioDurationMs(audioFilePath: String): String? {
        return try {
            val retriever = android.media.MediaMetadataRetriever()
            retriever.setDataSource(audioFilePath)
            val durationStr = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
            retriever.release()
            durationStr
        } catch (e: Exception) {
            Log.e(TAG, "Không lấy được duration từ file: $audioFilePath", e)
            null
        }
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

    fun getAllArtists(): List<Artist> {
        val list = mutableListOf<Artist>()
        val db = readableDatabase
        db.rawQuery("SELECT * FROM artists", null).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    val id = cursor.getInt(cursor.getColumnIndexOrThrow("id"))
                    // Kiểm tra null cho cột userId
                    val userIdIndex = cursor.getColumnIndex("userId")
                    val userId = if (!cursor.isNull(userIdIndex)) cursor.getInt(userIdIndex) else null
                    val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                    val imagePath = cursor.getString(cursor.getColumnIndexOrThrow("imagePath"))

                    list.add(Artist(id, userId, name, imagePath))
                } while (cursor.moveToNext())
            }
        }
        return list
    }

    fun insertArtist(userId: Int, name: String, imageUri: Uri?): Long {
        val db = this.writableDatabase
        var finalPath: String? = null

        imageUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val dir = File(appContext.filesDir, "artists")
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, "artist_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { inputStream.copyTo(it) }
                    finalPath = file.absolutePath
                }
            } catch (e: Exception) {
                Log.e("DB_ERROR", "Lỗi lưu ảnh: ${e.message}")
            }
        }

        val values = ContentValues().apply {
            put("userId", userId)
            put("name", name)
            put("imagePath", finalPath)
        }
        return db.insert("artists", null, values)
    }

    fun deleteArtist(artistId: Int): Boolean {
        val db = this.writableDatabase
        val result = db.delete("artists", "id = ?", arrayOf(artistId.toString()))
        return result > 0
    }

    fun updateArtist(artistId: Int, newName: String, newImageUri: Uri?): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("name", newName)
        }

        newImageUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val dir = File(appContext.filesDir, "artists")
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, "artist_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { inputStream.copyTo(it) }
                    values.put("imagePath", file.absolutePath)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating artist image", e)
            }
        }

        return db.update("artists", values, "id = ?", arrayOf(artistId.toString())) > 0
    }

    fun getSongsByArtist(artistName: String): List<Song> {
        val list = mutableListOf<Song>()
        val selection = "artist = ? AND $COL_IS_PUBLIC = 1 COLLATE NOCASE"
        val selectionArgs = arrayOf(artistName)

        readableDatabase.query(TABLE_SONGS, null, selection, selectionArgs, null, null, null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }
        return list
    }

    fun getSongsByArtistId(artistUserId: Int): List<Song> {
        val list = mutableListOf<Song>()
        val db = readableDatabase
        val selection = "artist_id = ?"
        val selectionArgs = arrayOf(artistUserId.toString())

        db.query(
            TABLE_SONGS,
            null,
            selection,
            selectionArgs,
            null,
            null,
            "$COL_ID DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }
        return list
    }

    fun insertSearchHistory(keyword: String) {
        if (keyword.isBlank()) return
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_HISTORY_KEYWORD, keyword.trim())
        }
        db.insertWithOnConflict(TABLE_SEARCH_HISTORY, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getSearchHistory(): List<String> {
        val list = mutableListOf<String>()
        val db = readableDatabase
        val query = "SELECT $COL_HISTORY_KEYWORD FROM $TABLE_SEARCH_HISTORY ORDER BY $COL_HISTORY_ID DESC LIMIT 10"

        db.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.getString(0))
            }
        }
        return list
    }

    fun deleteHistoryItem(keyword: String) {
        writableDatabase.delete(TABLE_SEARCH_HISTORY, "$COL_HISTORY_KEYWORD = ?", arrayOf(keyword))
    }

    fun clearSearchHistory() {
        writableDatabase.delete(TABLE_SEARCH_HISTORY, null, null)
    }

    fun updatePlaylistName(id: Long, newName: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COL_PLAYLIST_NAME, newName)
        }
        val rows = db.update(TABLE_PLAYLISTS, values, "$COL_PLAYLIST_ID = ?", arrayOf(id.toString()))
        return rows > 0
    }

    fun deletePlaylistPermanently(playlistId: Long): Boolean {
        val db = writableDatabase
        var coverPath: String? = null

        db.query(TABLE_PLAYLISTS, arrayOf(COL_PLAYLIST_COVER_PATH),
            "$COL_PLAYLIST_ID = ?", arrayOf(playlistId.toString()), null, null, null).use { cursor ->
            if (cursor.moveToFirst()) {
                coverPath = cursor.getString(0)
            }
        }

        val deletedRows = db.delete(TABLE_PLAYLISTS, "$COL_PLAYLIST_ID = ?", arrayOf(playlistId.toString()))

        coverPath?.let { path ->
            val file = java.io.File(path)
            if (file.exists()) file.delete()
        }

        return deletedRows > 0
    }

    fun setPlaylistBannerStatus(playlistId: Long, isBanner: Boolean): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(COL_PLAYLIST_TYPE, if (isBanner) TYPE_SUGGESTED else TYPE_USER)
        }
        val rows = db.update(TABLE_PLAYLISTS, values, "$COL_PLAYLIST_ID = ?", arrayOf(playlistId.toString()))
        return rows > 0
    }

    fun getSongById(songId: Long): Song? {
        val db = readableDatabase
        var song: Song? = null

        val cursor = db.query(
            TABLE_SONGS,
            null,
            "$COL_ID = ?",
            arrayOf(songId.toString()),
            null, null, null
        )

        cursor.use { c ->
            if (c.moveToFirst()) {
                song = cursorToSong(c)
            }
        }
        return song
    }

    fun insertRecentlyPlayed(songId: Long, userId: Int) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_RECENT_SONG_ID, songId)
            put(COL_RECENT_USER_ID, userId)
        }
        db.insertWithOnConflict(TABLE_RECENTLY_PLAYED, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getRecentlyPlayedSongs(userId: Int): List<Song> {
        val list = mutableListOf<Song>()

        // Truy vấn kết hợp bảng Songs và bảng Recently Played
        // Sắp xếp theo Timestamp giảm dần (DESC) để bài mới nhất lên đầu
        // Giới hạn LIMIT 10 bài hát
        val query = """
        SELECT s.* FROM $TABLE_SONGS s
        INNER JOIN $TABLE_RECENTLY_PLAYED r ON s.$COL_ID = r.$COL_RECENT_SONG_ID
        WHERE r.$COL_RECENT_USER_ID = ? AND s.$COL_IS_PUBLIC = 1
        ORDER BY r.$COL_RECENT_TIMESTAMP DESC 
        LIMIT 10
    """.trimIndent()

        readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }
        return list
    }

    fun insertAlbum(name: String, artistUserId: Int, coverUri: Uri? = null, isPublic: Int = 0): Long {
        var coverPath: String? = null

        coverUri?.let { uri ->
            try {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val bitmap = BitmapFactory.decodeStream(input) ?: return@let
                    val dir = File(appContext.filesDir, "album_covers")
                    if (!dir.exists() && !dir.mkdirs()) return@let

                    val fileName = "album_cover_${System.currentTimeMillis()}.jpg"
                    val file = File(dir, fileName)

                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    coverPath = file.absolutePath
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi lưu cover album từ Uri", e)
            }
        }

        val values = ContentValues().apply {
            put(COL_ALBUM_NAME, name)
            put(COL_ALBUM_ARTIST_ID, artistUserId)
            put(COL_ALBUM_COVER, coverPath)
            put("is_public", isPublic)
        }

        return writableDatabase.insert(TABLE_ALBUMS, null, values)
    }

    fun updateAlbum(id: Long, name: String, coverUri: Uri?, isPublic: Int): Boolean {
        val db = writableDatabase
        var success = false

        db.beginTransaction() // Bắt đầu Transaction để bảo vệ dữ liệu
        try {
            val values = ContentValues().apply {
                put(COL_ALBUM_NAME, name)
                put("is_public", isPublic)
            }

            // Xử lý ảnh bìa
            coverUri?.let { uri ->
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val bitmap = BitmapFactory.decodeStream(input)
                    val dir = File(appContext.filesDir, "album_covers")
                    if (!dir.exists()) dir.mkdirs()

                    val file = File(dir, "album_cover_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    values.put(COL_ALBUM_COVER, file.absolutePath)
                }
            }

            // 1. Cập nhật thông tin Album
            val albumRows = db.update(TABLE_ALBUMS, values, "$COL_ALBUM_ID = ?", arrayOf(id.toString()))

            // 2. Tự động đồng bộ trạng thái Public cho các bài hát thuộc album này
            val songValues = ContentValues().apply {
                put("is_public", isPublic)
            }
            db.update(TABLE_SONGS, songValues, "album_id = ?", arrayOf(id.toString()))

            db.setTransactionSuccessful() // Đánh dấu thành công
            success = albumRows > 0
        } catch (e: Exception) {
            Log.e("DB_ERROR", "Lỗi updateAlbum: ${e.message}")
        } finally {
            db.endTransaction() // Kết thúc Transaction
        }
        return success
    }

    fun deleteAlbumWithSongs(albumId: Long): Boolean {
        val db = writableDatabase
        var success = false

        // Sử dụng Transaction để đảm bảo: Hoặc xóa hết, hoặc không xóa gì cả nếu gặp lỗi
        db.beginTransaction()
        try {
            // 1. Lấy danh sách đường dẫn file (nhạc & ảnh) của các bài hát thuộc album để xóa file vật lý
            val songFiles = mutableListOf<Pair<String?, String?>>() // Pair(audioPath, coverPath)
            val querySongs = "SELECT $COL_AUDIO_PATH, $COL_COVER_PATH FROM $TABLE_SONGS WHERE album_id = ?"
            db.rawQuery(querySongs, arrayOf(albumId.toString())).use { cursor ->
                while (cursor.moveToNext()) {
                    songFiles.add(Pair(cursor.getString(0), cursor.getString(1)))
                }
            }

            // 2. Xóa tất cả bài hát thuộc Album này trong Database
            // Việc xóa bài hát trước sẽ gỡ bỏ ràng buộc Khóa ngoại (Foreign Key)
            db.delete(TABLE_SONGS, "album_id = ?", arrayOf(albumId.toString()))

            // 3. Lấy đường dẫn ảnh bìa của chính Album đó để xóa file
            var albumCoverPath: String? = null
            db.query(TABLE_ALBUMS, arrayOf(COL_ALBUM_COVER), "$COL_ALBUM_ID = ?", arrayOf(albumId.toString()), null, null, null).use { cursor ->
                if (cursor.moveToFirst()) {
                    albumCoverPath = cursor.getString(0)
                }
            }

            // 4. Xóa Album trong Database
            val deletedAlbumRows = db.delete(TABLE_ALBUMS, "$COL_ALBUM_ID = ?", arrayOf(albumId.toString()))

            if (deletedAlbumRows > 0) {
                // Nếu xóa DB thành công thì tiến hành xóa file vật lý để giải phóng bộ nhớ

                // Xóa file của các bài hát
                for (paths in songFiles) {
                    paths.first?.let { File(it).apply { if (exists()) delete() } } // Xóa nhạc
                    paths.second?.let { File(it).apply { if (exists()) delete() } } // Xóa ảnh bài hát
                }

                // Xóa file ảnh bìa Album
                albumCoverPath?.let { File(it).apply { if (exists()) delete() } }

                db.setTransactionSuccessful()
                success = true
                Log.d(TAG, "Đã xóa sạch Album ID $albumId và các bài hát liên quan.")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi xóa Album và bài hát: ${e.message}")
            success = false
        } finally {
            db.endTransaction()
        }

        return success
    }

    fun getAlbumsByArtist(artistUserId: Int): List<Playlist> {
        val list = mutableListOf<Playlist>()
        val db = readableDatabase
        val selection = "$COL_ALBUM_ARTIST_ID = ?"
        val selectionArgs = arrayOf(artistUserId.toString())

        db.query(
            TABLE_ALBUMS, null, selection, selectionArgs, null, null, "$COL_ALBUM_ID DESC"
        ).use { cursor ->
            // Lấy index các cột trước vòng lặp để tối ưu hiệu năng
            val idIdx = cursor.getColumnIndexOrThrow(COL_ALBUM_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(COL_ALBUM_NAME)
            val coverIdx = cursor.getColumnIndexOrThrow(COL_ALBUM_COVER)
            val publicIdx = cursor.getColumnIndexOrThrow("is_public")

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val name = cursor.getString(nameIdx)
                val coverPath = cursor.getString(coverIdx)
                val isPublic = cursor.getInt(publicIdx) // Lấy đúng trạng thái từ DB

                // Đếm số bài hát trong album
                val count = db.rawQuery(
                    "SELECT COUNT(*) FROM $TABLE_SONGS WHERE album_id = ?",
                    arrayOf(id.toString())
                ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

                // Truyền isPublic vào biến 'type' (hoặc biến tương ứng trong Model Playlist của bạn)
                list.add(Playlist(id, name, coverPath, count, false, isPublic))
            }
        }
        return list
    }

    fun getSongsByAlbum(albumId: Long): List<Song> {
        val list = mutableListOf<Song>()
        val selection = "album_id = ?"
        val selectionArgs = arrayOf(albumId.toString())

        readableDatabase.query(TABLE_SONGS, null, selection, selectionArgs, null, null, null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToSong(cursor))
            }
        }
        return list
    }
}