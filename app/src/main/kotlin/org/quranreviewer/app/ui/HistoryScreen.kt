package org.quranreviewer.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.quranreviewer.app.R
import org.quranreviewer.app.data.Session
import org.quranreviewer.app.data.SurahNames
import java.text.DateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(sessions: List<Session>, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    AppScaffold(title = stringResource(R.string.history), onBack = onBack) { padding ->
        if (sessions.isEmpty()) {
            Text(stringResource(R.string.history_empty), Modifier.padding(padding).padding(24.dp))
            return@AppScaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            items(sessions, key = { it.id }) { s ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(s.id) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${SurahNames.transliterated[s.surah - 1]} ${s.fromAyah}–${s.toAyah}", style = MaterialTheme.typography.titleMedium)
                        Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(s.id)), style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${s.report.accuracyPercent.roundToInt()}%", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                }
                HorizontalDivider()
            }
        }
    }
}
