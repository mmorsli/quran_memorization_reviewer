package org.quranreviewer.app.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import org.quranreviewer.app.R
import org.quranreviewer.app.data.Settings

/** Settings plus the About section with the required credits for the text and model. */
@Composable
fun SettingsScreen(settings: Settings, onBack: () -> Unit) {
    var strict by remember { mutableStateOf(settings.strictPronunciation) }
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    AppScaffold(title = stringResource(R.string.settings), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.strict_mode), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.strict_mode_body), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = strict, onCheckedChange = { strict = it; settings.strictPronunciation = it })
            }
            HorizontalDivider()
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageChip(stringResource(R.string.language_system), "", current)
                LanguageChip(stringResource(R.string.language_english), "en", current)
                LanguageChip(stringResource(R.string.language_arabic), "ar", current)
            }
            HorizontalDivider()
            Text(stringResource(R.string.about), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.about_body))
            Text(stringResource(R.string.about_text_credit), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.about_model_credit), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.about_disclaimer), style = MaterialTheme.typography.bodySmall)
            Text("tanzil.net", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LanguageChip(label: String, tag: String, current: String) {
    FilterChip(
        selected = current == tag,
        onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) },
        label = { Text(label) },
    )
}
