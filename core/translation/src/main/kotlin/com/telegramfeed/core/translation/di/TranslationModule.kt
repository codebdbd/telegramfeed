package com.telegramfeed.core.translation.di

import com.telegramfeed.core.database.dao.TranslationCacheDao
import com.telegramfeed.core.translation.TranslationManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TranslationModule {

    @Provides
    @Singleton
    fun provideTranslationManager(
        translationCacheDao: TranslationCacheDao,
    ): TranslationManager {
        return TranslationManager(translationCacheDao)
    }
}
