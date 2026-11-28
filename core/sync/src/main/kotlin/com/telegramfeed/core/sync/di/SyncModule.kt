package com.telegramfeed.core.sync.di

import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.sync.SyncCursorManager
import com.telegramfeed.core.sync.SyncManager
import com.telegramfeed.core.telegram.MessageFetcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SyncModule {

    @Provides
    @Singleton
    fun provideSyncManager(
        sourceDao: SourceDao,
        messageDao: MessageDao,
        messageFetcher: MessageFetcher,
        cursorManager: SyncCursorManager,
    ): SyncManager {
        return SyncManager(sourceDao, messageDao, messageFetcher, cursorManager)
    }
}
