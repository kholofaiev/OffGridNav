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

        fun getRegionDbFile(context: Context, regionSlug: String? = null): File {
            val config = RegionConfig.load(
                context,
                regionSlug ?: RegionConfig.load(context).slug
            )
            val dir = File(context.applicationContext.filesDir, config.regionDirPath).apply {
                mkdirs()
            }
            return File(dir, config.dbFileName)
        }

        fun ensureRegionDbCopiedFromAsset(
            context: Context,
            regionSlug: String? = null,
            assetPath: String? = null
        ): File {
            val config = RegionConfig.load(
                context,
                regionSlug ?: RegionConfig.load(context).slug
            )
            val resolvedAssetPath = assetPath ?: config.dbAssetPath
            val destFile = getRegionDbFile(context, config.slug)
            if (destFile.exists() && destFile.length() > 0L) {
                return destFile
            }
            val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
            context.applicationContext.assets.open(resolvedAssetPath).use { input ->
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

        fun getInstance(context: Context, regionSlug: String? = null): AppDatabase {
            val resolvedSlug = regionSlug ?: RegionConfig.load(context).slug
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appContext = context.applicationContext
                    val dbFile = ensureRegionDbCopiedFromAsset(appContext, resolvedSlug)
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