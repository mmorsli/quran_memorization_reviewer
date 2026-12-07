package org.quranreviewer.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.quranreviewer.app.R
import org.quranreviewer.app.data.Surah

@Composable
fun SetupScreen(surah: Surah, onBack: () -> Unit, onStart: (from: Int, to: Int) -> Unit) {
    var from by rememberSaveable { mutableStateOf("1") }
    var to by rememberSaveable { mutableStateOf(surah.ayahCount.toString()) }
    val fromN = from.toIntOrNull()
    val toN = to.toIntOrNull()
    val valid = fromN != null && toN != null && fromN in 1..surah.ayahCount && toN in fromN..surah.ayahCount

    AppScaffold(title = "${surah.number}. ${surah.nameEn}", onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(surah.nameAr, fontSize = 32.sp)
            Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = from, onValueChange = { from = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.from_ayah)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = to, onValueChange = { to = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.to_ayah)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
            }
            Text(stringResource(R.string.recite_hint), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { onStart(fromN!!, toN!!) }, enabled = valid, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.start_reciting))
            }
        }
    }
}
