package com.example.offgridnav.clases

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File
import java.io.FileOutputStream

@Database(
    entities = [PoiEntry::class, Town::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun poiDao(): PoiDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getRegionDbFile(context: Context, regionSlug: String = "burren"): File {
            val dir = File(context.applicationContext.filesDir, "regions/$regionSlug").apply {
                mkdirs()
            }
            return File(dir, "$regionSlug.db")
        }

        fun ensureRegionDbCopiedFromAsset(
            context: Context,
            regionSlug: String = "burren",
            assetPath: String = "regions/$regionSlug/$regionSlug.db"
        ): File {
            val destFile = getRegionDbFile(context, regionSlug)
            if (destFile.exists() && destFile.length() > 0L) {
                return destFile
            }
            val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
            context.applicationContext.assets.open(assetPath).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            return destFile
        }

        fun getInstance(context: Context, regionSlug: String = "burren"): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appContext = context.applicationContext
                    val dbFile = ensureRegionDbCopiedFromAsset(appContext, regionSlug)
                    Room.databaseBuilder(
                        appContext,
                        AppDatabase::class.java,
                        dbFile.absolutePath
                    ).build().also { INSTANCE = it }
                }
            }
        }
    }
}