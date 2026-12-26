package com.velunara.browser.browser

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Insert
import androidx.room.OnConflictStrategy

// One row per tab, keyed by tabId. Mirrors [VelunaraTabMetadata].
@Entity(tableName = "tab_metadata")
data class VelunaraTabMetadataEntity(
    @PrimaryKey val tabId: String,
    val tabGroupId: String?,
    val tabGroupTitle: String?,
    val tabGroupColorHex: String?,
    val customTitle: String?,
    val workspaceId: String?,
    val isPinned: Boolean,
    val isPinnedGlobal: Boolean,
    val parentId: String?
) {
    fun toModel() = VelunaraTabMetadata(
        tabId, tabGroupId, tabGroupTitle, tabGroupColorHex, customTitle,
        workspaceId, isPinned, isPinnedGlobal, parentId
    )

    companion object {
        fun from(m: VelunaraTabMetadata) = VelunaraTabMetadataEntity(
            m.tabId, m.tabGroupId, m.tabGroupTitle, m.tabGroupColorHex, m.customTitle,
            m.workspaceId, m.isPinned, m.isPinnedGlobal, m.parentId
        )
    }
}

@Dao
interface VelunaraTabMetadataDao {
    @Query("SELECT * FROM tab_metadata")
    fun getAll(): List<VelunaraTabMetadataEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(rows: List<VelunaraTabMetadataEntity>)

    @Query("DELETE FROM tab_metadata")
    fun deleteAll()

    // Atomically makes the table equal to [rows].
    @Transaction
    fun replaceAll(rows: List<VelunaraTabMetadataEntity>) {
        deleteAll()
        if (rows.isNotEmpty()) insertAll(rows)
    }
}

@Database(entities = [VelunaraTabMetadataEntity::class], version = 1, exportSchema = false)
abstract class VelunaraTabMetadataDatabase : RoomDatabase() {
    abstract fun dao(): VelunaraTabMetadataDao

    companion object {
        @Volatile private var instance: VelunaraTabMetadataDatabase? = null

        @JvmStatic
        fun get(context: Context): VelunaraTabMetadataDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VelunaraTabMetadataDatabase::class.java,
                    "velunara_tab_metadata.db"
                ).build().also { instance = it }
            }
    }
}

// One-time import of the old SharedPreferences JSON blob (key "tab_metadata_map") into Room. Kept free of Android types so it can be unit-tested on the JVM.
object VelunaraTabMetadataMigration {
    // Parses the legacy map; returns empty on blank/corrupt input (never throws).
    @JvmStatic
    fun parseLegacyJson(json: String?): Map<String, VelunaraTabMetadata> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val type = object : com.google.gson.reflect.TypeToken<Map<String, VelunaraTabMetadata>>() {}.type
            val parsed: Map<String, VelunaraTabMetadata>? = com.google.gson.Gson().fromJson(json, type)
            parsed.orEmpty().filter { (k, v) -> k.isNotBlank() && v.tabId == k }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
