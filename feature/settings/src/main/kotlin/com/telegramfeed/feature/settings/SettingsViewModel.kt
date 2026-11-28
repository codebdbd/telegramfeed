package com.telegramfeed.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.AccountSettingsDao
import com.telegramfeed.core.database.entity.AccountEntity
import com.telegramfeed.core.database.entity.AccountSettingsEntity
import com.telegramfeed.core.export.BackupManager
import com.telegramfeed.core.export.BackupResult
import com.telegramfeed.core.export.ImportResult
import com.telegramfeed.core.media.MediaCacheManager
import com.telegramfeed.core.model.AccountSettings
import com.telegramfeed.core.model.AppLanguage
import com.telegramfeed.core.model.DisplayDensity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val activeAccount: AccountEntity? = null,
    val allAccounts: List<AccountEntity> = emptyList(),
    val settings: AccountSettings = AccountSettings(accountId = ""),
    val mediaCacheSizeBytes: Long = 0L,
    val statusMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val accountSettingsDao: AccountSettingsDao,
    private val mediaCacheManager: MediaCacheManager,
    private val backupManager: BackupManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            accountDao.getAll().collect { accounts ->
                val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
                _uiState.value = _uiState.value.copy(
                    activeAccount = active,
                    allAccounts = accounts,
                )
                if (active != null) {
                    val cacheBytes = mediaCacheManager.getTotalCacheSize(active.localAccountId)
                    _uiState.value = _uiState.value.copy(mediaCacheSizeBytes = cacheBytes)

                    accountSettingsDao.getSettingsFlow(active.localAccountId).collect { dbSettings ->
                        if (dbSettings != null) {
                            _uiState.value = _uiState.value.copy(
                                settings = AccountSettings(
                                    accountId = dbSettings.accountId,
                                    language = AppLanguage.valueOf(dbSettings.language),
                                    displayDensity = DisplayDensity.valueOf(dbSettings.displayDensity),
                                    autoDownloadOnWifi = dbSettings.autoDownloadOnWifi,
                                    autoDownloadOnMobile = dbSettings.autoDownloadOnMobile,
                                    retentionDays = dbSettings.retentionDays,
                                    cacheLimitBytes = dbSettings.cacheLimitBytes,
                                    biometricLockEnabled = dbSettings.biometricLockEnabled,
                                    linkPreviewEnabled = dbSettings.linkPreviewEnabled,
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun switchAccount(accountId: String) {
        viewModelScope.launch {
            accountDao.setActive(accountId)
        }
    }

    fun removeAccount(accountId: String) {
        viewModelScope.launch {
            accountDao.deleteById(accountId)
            accountSettingsDao.delete(accountId)
            mediaCacheManager.clearCache(accountId)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        val current = _uiState.value.settings.copy(language = lang)
        saveSettings(current)
    }

    fun setBiometricLock(enabled: Boolean) {
        val current = _uiState.value.settings.copy(biometricLockEnabled = enabled)
        saveSettings(current)
    }

    fun setCacheLimit(bytes: Long?) {
        val current = _uiState.value.settings.copy(cacheLimitBytes = bytes)
        saveSettings(current)
    }

    fun setRetentionDays(days: Int?) {
        val current = _uiState.value.settings.copy(retentionDays = days)
        saveSettings(current)
    }

    fun clearMediaCache() {
        val accountId = _uiState.value.activeAccount?.localAccountId ?: return
        viewModelScope.launch {
            mediaCacheManager.clearCache(accountId)
            val newSize = mediaCacheManager.getTotalCacheSize(accountId)
            _uiState.value = _uiState.value.copy(
                mediaCacheSizeBytes = newSize,
                statusMessage = "Media cache cleared"
            )
        }
    }

    fun exportBackup(context: Context, uri: Uri, password: String) {
        val accountId = _uiState.value.activeAccount?.localAccountId ?: return
        viewModelScope.launch {
            when (val res = backupManager.exportBackup(context, uri, password, accountId)) {
                is BackupResult.Success -> _uiState.value = _uiState.value.copy(statusMessage = "Backup created successfully")
                is BackupResult.Error -> _uiState.value = _uiState.value.copy(statusMessage = "Backup failed: ${res.message}")
            }
        }
    }

    fun importBackup(context: Context, uri: Uri, password: String) {
        viewModelScope.launch {
            when (val res = backupManager.importBackup(context, uri, password)) {
                is ImportResult.Success -> _uiState.value = _uiState.value.copy(statusMessage = "Backup imported successfully (${res.itemsRestored} items)")
                is ImportResult.WrongPassword -> _uiState.value = _uiState.value.copy(statusMessage = "Wrong password for backup")
                is ImportResult.CorruptedFile -> _uiState.value = _uiState.value.copy(statusMessage = "Backup file is corrupted")
                is ImportResult.SchemaMismatch -> _uiState.value = _uiState.value.copy(statusMessage = "Incompatible backup version")
                is ImportResult.Error -> _uiState.value = _uiState.value.copy(statusMessage = "Import error: ${res.message}")
            }
        }
    }

    private fun saveSettings(settings: AccountSettings) {
        val accountId = _uiState.value.activeAccount?.localAccountId ?: return
        _uiState.value = _uiState.value.copy(settings = settings)
        viewModelScope.launch {
            val entity = AccountSettingsEntity(
                accountId = accountId,
                language = settings.language.name,
                displayDensity = settings.displayDensity.name,
                autoDownloadOnWifi = settings.autoDownloadOnWifi,
                autoDownloadOnMobile = settings.autoDownloadOnMobile,
                retentionDays = settings.retentionDays,
                cacheLimitBytes = settings.cacheLimitBytes,
                biometricLockEnabled = settings.biometricLockEnabled,
                linkPreviewEnabled = settings.linkPreviewEnabled,
                targetTranslationLanguage = settings.targetTranslationLanguage,
                readFiltersEnabled = settings.readFiltersEnabled,
            )
            accountSettingsDao.upsert(entity)
        }
    }
}
