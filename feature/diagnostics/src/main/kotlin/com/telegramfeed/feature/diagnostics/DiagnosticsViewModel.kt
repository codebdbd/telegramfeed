package com.telegramfeed.feature.diagnostics

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.DiagnosticEntryDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.AccountEntity
import com.telegramfeed.core.database.entity.DiagnosticEntryEntity
import com.telegramfeed.core.media.MediaCacheManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class DiagnosticsUiState(
    val accounts: List<AccountEntity> = emptyList(),
    val totalSources: Int = 0,
    val enabledSources: Int = 0,
    val totalMessages: Int = 0,
    val mediaCacheSizeBytes: Long = 0L,
    val recentLogs: List<DiagnosticEntryEntity> = emptyList(),
    val exportStatus: String? = null,
)

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val sourceDao: SourceDao,
    private val messageDao: MessageDao,
    private val diagnosticEntryDao: DiagnosticEntryDao,
    private val mediaCacheManager: MediaCacheManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    init {
        loadDiagnostics()
    }

    private fun loadDiagnostics() {
        viewModelScope.launch {
            accountDao.getAll().collect { accList ->
                val active = accList.firstOrNull { it.active } ?: accList.firstOrNull()
                val cacheBytes = if (active != null) mediaCacheManager.getTotalCacheSize(active.localAccountId) else 0L

                _uiState.value = _uiState.value.copy(
                    accounts = accList,
                    mediaCacheSizeBytes = cacheBytes,
                )

                if (active != null) {
                    sourceDao.getAll(active.localAccountId).collect { sources ->
                        _uiState.value = _uiState.value.copy(
                            totalSources = sources.size,
                            enabledSources = sources.count { it.enabled },
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            diagnosticEntryDao.getRecent(50).collect { logs ->
                _uiState.value = _uiState.value.copy(recentLogs = logs)
            }
        }
    }

    fun exportReport(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

                context.contentResolver.openOutputStream(uri)?.use { os ->
                    OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                        writer.write("=========================================\n")
                        writer.write("      TELEGRAM FEED DIAGNOSTIC REPORT    \n")
                        writer.write("=========================================\n")
                        writer.write("Generated at: ${dateFormat.format(Date())}\n")
                        writer.write("Accounts registered: ${state.accounts.size}\n\n")

                        writer.write("--- ACCOUNT STATUS ---\n")
                        for (acc in state.accounts) {
                            writer.write("Account: ${acc.localAccountId.take(8)}... | Active: ${acc.active} | State: ${acc.authState}\n")
                        }
                        writer.write("\n")

                        writer.write("--- STORAGE ---\n")
                        writer.write("Total sources: ${state.totalSources} (${state.enabledSources} enabled)\n")
                        writer.write("Media cache: ${state.mediaCacheSizeBytes / (1024 * 1024)} MB\n\n")

                        writer.write("--- RECENT SANITIZED LOGS ---\n")
                        for (log in state.recentLogs) {
                            val time = dateFormat.format(Date(log.timestamp))
                            writer.write("[$time] [${log.severity}] [${log.component}] [${log.sanitizedCode}]: ${log.sanitizedMessage}\n")
                        }

                        writer.write("\n=========================================\n")
                        writer.write("CONFIDENTIALITY: This report contains NO message text, phone numbers, OTPs, or auth keys.\n")
                    }
                }
                _uiState.value = _uiState.value.copy(exportStatus = "Report exported successfully")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(exportStatus = "Failed to export report: ${e.message}")
            }
        }
    }
}
