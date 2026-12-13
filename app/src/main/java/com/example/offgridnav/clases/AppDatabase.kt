package com.example.offgridnav.clases

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

@Database(
    entities = [PoiEntry::class, Town::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun poiDao(): PoiDao

    companion object {
        private val instances = ConcurrentHashMap<String, AppDatabase>()

        fun getRegionDbFile(context: Context, regionSlug: String): File {
            val appContext = context.applicationContext
            val config = RegionConfig.load(appContext, regionSlug)
            val dir = File(appContext.filesDir, config.regionDirPath).apply {
                mkdirs()
            }
            return File(dir, config.dbFileName)
        }

        fun ensureRegionDbCopiedFromAsset(
            context: Context,
            regionSlug: String,
            assetPath: String? = null
        ): File {
            val appContext = context.applicationContext
            val config = RegionConfig.load(appContext, regionSlug)
            val resolvedAssetPath = assetPath ?: config.dbAssetPath
            val destFile = getRegionDbFile(appContext, config.slug)

            if (destFile.exists() && destFile.length() > 0L) {
                return destFile
            }

            val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
            appContext.assets.open(resolvedAssetPath).use { input ->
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

        fun getInstance(context: Context, regionSlug: String): AppDatabase {
            val appContext = context.applicationContext
            val config = RegionConfig.load(appContext, regionSlug)

            return instances.computeIfAbsent(config.slug) { slug ->
                val dbFile = ensureRegionDbCopiedFromAsset(appContext, slug)
                Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    dbFile.absolutePath
                ).build()
            }
        }
    }
}