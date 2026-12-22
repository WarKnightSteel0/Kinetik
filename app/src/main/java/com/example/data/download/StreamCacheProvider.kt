package com.example.data.download

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

@OptIn(UnstableApi::class)
object StreamCacheProvider {
    private const val STREAM_CACHE_DIR = "stream_cache"
    private const val DEFAULT_MAX_CACHE_BYTES = 256L * 1024L * 1024L

    @Volatile
    private var simpleCache: SimpleCache? = null

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    fun getCacheDir(context: Context): File {
        return File(context.applicationContext.filesDir, STREAM_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun getCache(context: Context, maxBytes: Long = DEFAULT_MAX_CACHE_BYTES): SimpleCache {
        return simpleCache ?: synchronized(this) {
            simpleCache ?: run {
                val appContext = context.applicationContext
                val dbProvider = databaseProvider ?: StandaloneDatabaseProvider(appContext).also {
                    databaseProvider = it
                }
                val evictor = LeastRecentlyUsedCacheEvictor(maxBytes.coerceAtLeast(32L * 1024L * 1024L))
                SimpleCache(getCacheDir(appContext), evictor, dbProvider).also {
                    simpleCache = it
                }
            }
        }
    }

    fun buildCacheDataSourceFactory(context: Context, maxBytes: Long = DEFAULT_MAX_CACHE_BYTES): DataSource.Factory {
        val appContext = context.applicationContext
        val cache = getCache(appContext, maxBytes)
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) Kinetik/1.0")
        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)

        val sinkFactory = CacheDataSink.Factory()
            .setCache(cache)
            .setFragmentSize(2L * 1024L * 1024L)

        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setCacheWriteDataSinkFactory(sinkFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    fun getCacheUsageBytes(context: Context): Long {
        return synchronized(this) {
            simpleCache?.cacheSpace ?: computeDirSize(getCacheDir(context))
        }
    }

    fun clearStreamCache(context: Context) {
        synchronized(this) {
            val cache = simpleCache
            if (cache != null) {
                runCatching {
                    val keys = cache.keys.toList()
                    keys.forEach { key ->
                        runCatching { cache.removeResource(key) }
                    }
                }
            } else {
                getCacheDir(context).listFiles()?.forEach { runCatching { it.deleteRecursively() } }
            }
        }
    }

    private fun computeDirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }
    }
}
