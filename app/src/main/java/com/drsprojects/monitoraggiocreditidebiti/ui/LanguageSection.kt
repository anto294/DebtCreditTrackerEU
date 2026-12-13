package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.drsprojects.monitoraggiocreditidebiti.R

/** Languages the app is translated into: keep in sync with res/xml/locales_config.xml. */
internal enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    ITALIAN("it"),
}

/** Selected language, or SYSTEM when the app follows the phone language. */
internal fun currentLanguage(): AppLanguage {
    val locales = AppCompatDelegate.getApplicationLocales()
    if (locales.isEmpty) return AppLanguage.SYSTEM
    val language = locales[0]?.language
    return AppLanguage.entries.firstOrNull { it.tag == language } ?: AppLanguage.SYSTEM
}

/** Applies the language: the system recreates the activity, so no state is kept here. */
internal fun setLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
}

@Composable
fun LanguageSection() {
    val selected = currentLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().segmentRow()) {
            AppLanguage.entries.forEachIndexed { index, language ->
                SegmentedButton(
                    selected = selected == language,
                    onClick = { if (selected != language) setLanguage(language) },
                    shape = SegmentedButtonDefaults.itemShape(index, AppLanguage.entries.size),
                    // Language names are shown in their own language so they stay recognizable.
                    label = {
                        Text(
                            when (language) {
                                AppLanguage.SYSTEM -> stringResource(R.string.system)
                                AppLanguage.ENGLISH -> "English"
                                AppLanguage.ITALIAN -> "Italiano"
                            },
                        )
                    },
                    modifier = Modifier.segment().testTag("language-${language.name}"),
                )
            }
        }
    }
}
