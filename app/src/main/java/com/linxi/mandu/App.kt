package com.linxi.mandu

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.linxi.mandu.data.db.AppDatabase
import com.linxi.mandu.data.library.LibraryRepository
import com.linxi.mandu.data.password.SecretsRepository
import com.linxi.mandu.data.reader.PageStore
import com.linxi.mandu.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import java.io.File

class App : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache {
            MemoryCache.Builder(this).maxSizePercent(0.15).build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(cacheDir, "image_cache"))
                .maxSizeBytes(256L * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .build()
}

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val db: AppDatabase = AppDatabase.get(context)
    val settings: SettingsRepository = SettingsRepository(context)
    val secrets: SecretsRepository = SecretsRepository(db)
    val pageStore: PageStore = PageStore(File(context.cacheDir, "mandu"), db, secrets) {
        settings.settings.first().pageCacheMb
    }
    val library: LibraryRepository = LibraryRepository(db, settings, secrets, pageStore)
}
