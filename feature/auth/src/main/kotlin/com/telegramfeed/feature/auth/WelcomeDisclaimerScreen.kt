package com.telegramfeed.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Supported UI languages for the disclaimer screen. */
enum class DisclaimerLanguage { UA, RU, EN }

private data class LocalizedStrings(
    val appName: String,
    val warningTitle: String,
    val warningBody: String,
    val continueBtn: String,
)

private val uaStrings = LocalizedStrings(
    appName = "Telegram Feed",
    warningTitle = "⚠ Увага",
    warningBody = """
        Це неофіційний клієнт Telegram, створений на основі TDLib.
        Він не пов'язаний з Telegram Messenger LLP та не підтримується ними.
        
        Використовуючи цей застосунок, ви погоджуєтесь з умовами
        Telegram API: https://core.telegram.org/api/terms
        
        Ваші дані зберігаються локально на пристрої.
    """.trimIndent(),
    continueBtn = "Продовжити",
)

private val ruStrings = LocalizedStrings(
    appName = "Telegram Feed",
    warningTitle = "⚠ Внимание",
    warningBody = """
        Это неофициальный клиент Telegram, созданный на основе TDLib.
        Он не связан с Telegram Messenger LLP и не поддерживается ими.
        
        Используя это приложение, вы соглашаетесь с условиями
        Telegram API: https://core.telegram.org/api/terms
        
        Ваши данные хранятся локально на устройстве.
    """.trimIndent(),
    continueBtn = "Продолжить",
)

private val enStrings = LocalizedStrings(
    appName = "Telegram Feed",
    warningTitle = "⚠ Notice",
    warningBody = """
        This is an unofficial Telegram client built on top of TDLib.
        It is not affiliated with or endorsed by Telegram Messenger LLP.
        
        By using this application you agree to the
        Telegram API terms: https://core.telegram.org/api/terms
        
        Your data is stored locally on this device.
    """.trimIndent(),
    continueBtn = "Continue",
)

private fun DisclaimerLanguage.strings() = when (this) {
    DisclaimerLanguage.UA -> uaStrings
    DisclaimerLanguage.RU -> ruStrings
    DisclaimerLanguage.EN -> enStrings
}

/**
 * First screen shown to new users. Explains the unofficial nature of the app
 * and lets the user pick their preferred language.
 */
@Composable
fun WelcomeDisclaimerScreen(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedLang by rememberSaveable { mutableStateOf(DisclaimerLanguage.EN) }
    val strings = selectedLang.strings()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // ---- App icon + name ----
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Send,          // placeholder for real app icon
                contentDescription = strings.appName,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(96.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Unofficial Telegram client",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(32.dp))

        // ---- Language picker ----
        LanguageButtonGroup(
            selected = selectedLang,
            onSelect = { selectedLang = it },
        )

        Spacer(Modifier.height(24.dp))

        // ---- Animated disclaimer text ----
        AnimatedContent(
            targetState = strings,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "DisclaimerText",
        ) { loc ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = loc.warningTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = loc.warningBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        // ---- Continue button ----
        AnimatedContent(
            targetState = strings.continueBtn,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "ContinueBtnText",
        ) { label ->
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun LanguageButtonGroup(
    selected: DisclaimerLanguage,
    onSelect: (DisclaimerLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        DisclaimerLanguage.UA to "🇺🇦 Укр",
        DisclaimerLanguage.RU to "🇷🇺 Рус",
        DisclaimerLanguage.EN to "🇬🇧 Eng",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        options.forEach { (lang, label) ->
            val isSelected = lang == selected
            if (isSelected) {
                Button(
                    onClick = { onSelect(lang) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text(label)
                }
            } else {
                OutlinedButton(onClick = { onSelect(lang) }) {
                    Text(label)
                }
            }
        }
    }
}
