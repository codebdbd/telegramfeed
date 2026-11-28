package com.telegramfeed.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
import com.telegramfeed.core.database.entity.AccountEntity
import com.telegramfeed.core.database.entity.AccountSettingsEntity
import com.telegramfeed.core.database.entity.BookmarkEntity
import com.telegramfeed.core.database.entity.BookmarkFolderEntity
import com.telegramfeed.core.database.entity.BookmarkFolderLinkEntity
import com.telegramfeed.core.database.entity.CategoryEntity
import com.telegramfeed.core.database.entity.CategorySourceEntity
import com.telegramfeed.core.database.entity.ClusterMemberEntity
import com.telegramfeed.core.database.entity.DiagnosticEntryEntity
import com.telegramfeed.core.database.entity.DraftEntity
import com.telegramfeed.core.database.entity.DuplicateClusterEntity
import com.telegramfeed.core.database.entity.FilterRuleEntity
import com.telegramfeed.core.database.entity.MediaCacheEntity
import com.telegramfeed.core.database.entity.MessageEntity
import com.telegramfeed.core.database.entity.MessageFtsEntity
import com.telegramfeed.core.database.entity.ReadProgressEntity
import com.telegramfeed.core.database.entity.SavedLinkEntity
import com.telegramfeed.core.database.entity.SourceEntity
import com.telegramfeed.core.database.entity.SyncCursorEntity
import com.telegramfeed.core.database.entity.TranslationCacheEntity
import com.telegramfeed.core.database.entity.UiPositionEntity

@Database(
    entities = [
        AccountEntity::class,
        AccountSettingsEntity::class,
        BookmarkEntity::class,
        BookmarkFolderEntity::class,
        BookmarkFolderLinkEntity::class,
        CategoryEntity::class,
        CategorySourceEntity::class,
        ClusterMemberEntity::class,
        DiagnosticEntryEntity::class,
        DraftEntity::class,
        DuplicateClusterEntity::class,
        FilterRuleEntity::class,
        MediaCacheEntity::class,
        MessageEntity::class,
        MessageFtsEntity::class,
        ReadProgressEntity::class,
        SavedLinkEntity::class,
        SourceEntity::class,
        SyncCursorEntity::class,
        TranslationCacheEntity::class,
        UiPositionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun accountDao(): AccountDao
    abstract fun accountSettingsDao(): AccountSettingsDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun bookmarkFolderDao(): BookmarkFolderDao
    abstract fun categoryDao(): CategoryDao
    abstract fun categorySourceDao(): CategorySourceDao
    abstract fun diagnosticEntryDao(): DiagnosticEntryDao
    abstract fun draftDao(): DraftDao
    abstract fun duplicateClusterDao(): DuplicateClusterDao
    abstract fun filterRuleDao(): FilterRuleDao
    abstract fun mediaCacheDao(): MediaCacheDao
    abstract fun messageDao(): MessageDao
    abstract fun readProgressDao(): ReadProgressDao
    abstract fun savedLinkDao(): SavedLinkDao
    abstract fun sourceDao(): SourceDao
    abstract fun syncCursorDao(): SyncCursorDao
    abstract fun translationCacheDao(): TranslationCacheDao
    abstract fun uiPositionDao(): UiPositionDao

    companion object {
        private const val DATABASE_NAME = "telegram_feed.db"

        fun build(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
