package org.quranreviewer.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.quranreviewer.app.R
import org.quranreviewer.app.data.Surah

@Composable
fun HomeScreen(
    surahs: List<Surah>,
    onSurah: (Surah) -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(query, surahs) {
        val q = query.trim()
        if (q.isEmpty()) surahs
        else surahs.filter { s ->
            s.number.toString() == q || s.nameEn.contains(q, ignoreCase = true) || s.nameAr.contains(q)
        }
    }
    AppScaffold(
        title = stringResource(R.string.home_title),
        onBack = null,
        actions = {
            TextButton(onClick = onHistory) { Text(stringResource(R.string.history)) }
            TextButton(onClick = onSettings) { Text(stringResource(R.string.settings)) }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn {
                items(filtered, key = { it.number }) { s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSurah(s) }.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${s.number}", modifier = Modifier.width(40.dp), style = MaterialTheme.typography.titleMedium)
                        Column(Modifier.weight(1f)) {
                            Text(s.nameEn, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.ayah_count, s.ayahCount), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(s.nameAr, fontSize = 22.sp)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
