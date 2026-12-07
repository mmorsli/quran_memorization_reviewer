package org.quranreviewer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.quranreviewer.app.R
import org.quranreviewer.app.data.Session
import org.quranreviewer.matcher.ExtraKind
import org.quranreviewer.matcher.WordStatus
import kotlin.math.roundToInt

@Composable
fun ReportScreen(session: Session, title: String, onBack: () -> Unit, onReciteAgain: () -> Unit) {
    val r = session.report
    AppScaffold(title = stringResource(R.string.report_title), onBack = onBack) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Summary(session, title) }
            if (r.jumps.isNotEmpty()) {
                items(r.jumps) { j ->
                    Card(Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.jump_message, j.atAyah.toString(), j.heardFrom.toString()),
                            Modifier.padding(16.dp),
                            color = ReportColors.wrong,
                        )
                    }
                }
            }
            if (r.words.any { it.status == WordStatus.NOT_RECITED }) {
                item { Text(stringResource(R.string.stopped_at), style = MaterialTheme.typography.bodySmall) }
            }
            item { Legend() }
            items(r.ayahs) { ayah -> AyahCard(session, ayah.ref.ayah) }
            item { MistakeList(session) }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.done)) }
                    Button(onClick = onReciteAgain, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.recite_again)) }
                }
            }
        }
    }
}

@Composable
private fun Summary(session: Session, title: String) {
    val r = session.report
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.accuracy), style = MaterialTheme.typography.labelLarge)
            Text("${r.accuracyPercent.roundToInt()}%", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = scoreColor(r.accuracyPercent))
            Text(stringResource(R.string.words_correct, r.correctWordCount, r.recitedWordCount))
            Spacer(Modifier.height(8.dp))
            Stat(R.string.wrong_words, r.wrongWordCount, ReportColors.wrong)
            Stat(R.string.skipped_words, r.skippedWordCount, ReportColors.skipped)
            Stat(R.string.added_words, r.addedWordCount, ReportColors.added)
            if (r.pronunciationCount > 0) Stat(R.string.pronunciation, r.pronunciationCount, ReportColors.pronunciation)
            Stat(R.string.hesitations, r.hesitationCount, MaterialTheme.colorScheme.onSurface)
            Stat(R.string.repetitions, r.repetitionCount, MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun Stat(label: Int, value: Int, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(stringResource(label), Modifier.weight(1f))
        Text("$value", color = color, fontWeight = FontWeight.Bold)
    }
}

private fun scoreColor(p: Double) = when {
    p >= 90 -> ReportColors.correct
    p >= 70 -> ReportColors.added
    else -> ReportColors.wrong
}

@Composable
private fun Legend() {
    FlowRowCompat {
        LegendItem(ReportColors.correct, stringResource(R.string.legend_correct))
        LegendItem(ReportColors.wrong, stringResource(R.string.legend_wrong))
        LegendItem(ReportColors.skipped, stringResource(R.string.legend_skipped))
        LegendItem(ReportColors.added, stringResource(R.string.legend_added))
        LegendItem(ReportColors.notRecited, stringResource(R.string.legend_not_recited))
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp, bottom = 4.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(" $label", style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompat(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth()) { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahCard(session: Session, ayahNumber: Int) {
    val r = session.report
    val indices = r.words.indices.filter { r.words[it].ayah.ayah == ayahNumber }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(stringResource(R.string.ayah_label, ayahNumber), style = MaterialTheme.typography.labelMedium)
            // Quran text always reads right to left, whatever the interface language.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in indices) {
                        val w = r.words[i]
                        if (w.hesitatedBefore) Text("…", fontSize = 22.sp, color = ReportColors.notRecited)
                        WordChip(w.text, w.status)
                        for (extra in r.extras.filter { it.afterWordIndex == i && it.kind == ExtraKind.ADDED_WORD }) {
                            Text("+${extra.text}", fontSize = 20.sp, color = ReportColors.added)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordChip(text: String, status: WordStatus) {
    val color = when (status) {
        WordStatus.CORRECT -> ReportColors.correct
        WordStatus.WRONG_WORD -> ReportColors.wrong
        WordStatus.SKIPPED -> ReportColors.skipped
        WordStatus.PRONUNCIATION -> ReportColors.pronunciation
        WordStatus.NOT_RECITED -> ReportColors.notRecited
    }
    val background = if (status == WordStatus.CORRECT || status == WordStatus.NOT_RECITED) Color.Transparent else color.copy(alpha = 0.12f)
    Text(
        text,
        fontSize = 24.sp,
        color = color,
        textDecoration = if (status == WordStatus.SKIPPED) TextDecoration.LineThrough else null,
        modifier = Modifier.background(background, RoundedCornerShape(6.dp)).padding(horizontal = 2.dp),
    )
}

@Composable
private fun MistakeList(session: Session) {
    val r = session.report
    val mistakes = r.words.filter { it.status == WordStatus.WRONG_WORD || it.status == WordStatus.SKIPPED || it.status == WordStatus.PRONUNCIATION }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.mistakes_title), style = MaterialTheme.typography.titleMedium)
            if (mistakes.isEmpty() && r.addedWordCount == 0) {
                Text(stringResource(R.string.no_mistakes), color = ReportColors.correct)
            }
            for (m in mistakes) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${m.ayah}", Modifier.padding(end = 12.dp), style = MaterialTheme.typography.labelMedium)
                    Column {
                        WordChip(m.text, m.status)
                        m.heard?.let { Text(stringResource(R.string.heard_instead, it), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            for (e in r.extras.filter { it.kind == ExtraKind.ADDED_WORD }) {
                Text("+${e.text}", fontSize = 20.sp, color = ReportColors.added)
            }
        }
    }
}
