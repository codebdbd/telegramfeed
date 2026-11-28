package com.telegramfeed.core.database.di

import android.content.Context
import com.telegramfeed.core.database.AppDatabase
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.AccountSettingsDao
import com.telegramfeed.core.database.dao.BookmarkDao
import com.telegramfeed.core.database.dao.BookmarkFolderDao
import com.telegramfeed.core.database.dao.CategoryDao
import com.telegramfeed.core.database.dao.CategorySourceDao
import com.telegramfeed.core.database.dao.DiagnosticEntryDao
import com.telegramfeed.core.database.dao.DraftDao
import com.telegramfeed.core.database.dao.DuplicateClusterDao
import com.telegramfeed.core.database.dao.FilterRuleDao
import com.telegramfeed.core.database.dao.MediaCacheDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.ReadProgressDao
import com.telegramfeed.core.database.dao.SavedLinkDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.dao.SyncCursorDao
import com.telegramfeed.core.database.dao.TranslationCacheDao
import com.telegramfeed.core.database.dao.UiPositionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.build(context)
    }

    @Provides
    fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()

    @Provides
    fun provideAccountSettingsDao(db: AppDatabase): AccountSettingsDao = db.accountSettingsDao()

    @Provides
    fun provideBookmarkDao(db: AppDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    fun provideBookmarkFolderDao(db: AppDatabase): BookmarkFolderDao = db.bookmarkFolderDao()

    @Provides
    fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideCategorySourceDao(db: AppDatabase): CategorySourceDao = db.categorySourceDao()

    @Provides
    fun provideDiagnosticEntryDao(db: AppDatabase): DiagnosticEntryDao = db.diagnosticEntryDao()

    @Provides
    fun provideDraftDao(db: AppDatabase): DraftDao = db.draftDao()

    @Provides
    fun provideDuplicateClusterDao(db: AppDatabase): DuplicateClusterDao = db.duplicateClusterDao()

    @Provides
    fun provideFilterRuleDao(db: AppDatabase): FilterRuleDao = db.filterRuleDao()

    @Provides
    fun provideMediaCacheDao(db: AppDatabase): MediaCacheDao = db.mediaCacheDao()

    @Provides
    fun provideMessageDao(db: AppDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideReadProgressDao(db: AppDatabase): ReadProgressDao = db.readProgressDao()

    @Provides
    fun provideSavedLinkDao(db: AppDatabase): SavedLinkDao = db.savedLinkDao()

    @Provides
    fun provideSourceDao(db: AppDatabase): SourceDao = db.sourceDao()

    @Provides
    fun provideSyncCursorDao(db: AppDatabase): SyncCursorDao = db.syncCursorDao()

    @Provides
    fun provideTranslationCacheDao(db: AppDatabase): TranslationCacheDao = db.translationCacheDao()

    @Provides
    fun provideUiPositionDao(db: AppDatabase): UiPositionDao = db.uiPositionDao()
}
