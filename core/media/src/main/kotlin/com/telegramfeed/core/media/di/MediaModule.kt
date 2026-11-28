package com.telegramfeed.core.media.di

import android.content.Context
import com.telegramfeed.core.database.dao.MediaCacheDao
import com.telegramfeed.core.media.MediaCacheManager
import com.telegramfeed.core.media.MediaPlayerManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MediaModule {

    @Provides
    @Singleton
    fun provideMediaCacheManager(mediaCacheDao: MediaCacheDao): MediaCacheManager {
        return MediaCacheManager(mediaCacheDao)
    }

    @Provides
    @Singleton
    fun provideMediaPlayerManager(@ApplicationContext context: Context): MediaPlayerManager {
        return MediaPlayerManager(context)
    }
}
