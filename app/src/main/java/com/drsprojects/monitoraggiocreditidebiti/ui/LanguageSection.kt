package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.LocaleManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import com.drsprojects.monitoraggiocreditidebiti.R
import java.util.Locale

/**
 * Languages the app is translated into, in the alphabetical order of their own names: keep in sync with
 * res/xml/locales_config.xml.
 */
internal enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    GERMAN("de"),
    ENGLISH_US("en-US"),
    ENGLISH_UK("en-GB"),
    SPANISH("es"),
    FRENCH("fr"),
    ITALIAN("it"),
    PORTUGUESE_BR("pt-BR"),
}

/** Selected language, or SYSTEM when the app follows the phone language. */
internal fun currentLanguage(): AppLanguage {
    val locales = AppCompatDelegate.getApplicationLocales()
    if (locales.isEmpty) return AppLanguage.SYSTEM
    val locale = locales[0] ?: return AppLanguage.SYSTEM
    // The exact tag first; then the language alone, so a plain "en" chosen before the regional variants
    // existed shows as American English, the base of the strings.
    return AppLanguage.entries.firstOrNull { it.tag == locale.toLanguageTag() }
        ?: AppLanguage.entries.firstOrNull { it.tag?.substringBefore('-') == locale.language }
        ?: AppLanguage.SYSTEM
}

/** Applies the language: the system recreates the activity, so no state is kept here. */
internal fun setLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
}

/**
 * A context whose texts are in the language of the app, for what is written outside the activities: notifications
 * and widget. Below Android 13 only the activities follow the choice made in the settings, so these stayed in the
 * language of the phone.
 */
fun Context.inAppLanguage(): Context = ContextCompat.getContextForLanguage(this)

/**
 * The same for numbers and dates, which follow the default locale of the process. Below Android 13 only an activity
 * sets it, and the reminders and the widget can start the process without any: call it when the process starts.
 */
fun applyLanguageToFormats(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
    LocaleManagerCompat.getApplicationLocales(context)[0]?.let(Locale::setDefault)
}

/** Language names are shown in their own language so they stay recognizable. */
@Composable
private fun languageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.system)
    AppLanguage.GERMAN -> "Deutsch"
    AppLanguage.ENGLISH_US -> "English (US)"
    AppLanguage.ENGLISH_UK -> "English (UK)"
    AppLanguage.SPANISH -> "Español"
    AppLanguage.FRENCH -> "Français"
    AppLanguage.ITALIAN -> "Italiano"
    AppLanguage.PORTUGUESE_BR -> "Português (Brasil)"
}

@Composable
fun LanguageSection() {
    val selected = currentLanguage()
    var choosing by rememberSaveable { mutableStateOf(false) }
    // Same layout as the currency section: a button with the current choice opens the list.
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { choosing = true },
            modifier = Modifier.fillMaxWidth().testTag("language"),
        ) { Text(languageLabel(selected)) }
    }

    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.language)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AppLanguage.entries.forEach { language ->
                        Row(
                            Modifier.fillMaxWidth()
                                .selectable(selected = language == selected, role = Role.RadioButton) {
                                    choosing = false
                                    if (language != selected) setLanguage(language)
                                }
                                .padding(vertical = 4.dp)
                                .testTag("language-${language.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(selected = language == selected, onClick = null)
                            Text(languageLabel(language))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
