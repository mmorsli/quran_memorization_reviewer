package org.quranreviewer.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.quranreviewer.app.R
import org.quranreviewer.app.speech.ModelManager

/** Shown on first launch until the speech model has been downloaded. */
@Composable
fun ModelScreen(models: ModelManager, onReady: () -> Unit) {
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Float?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    AppScaffold(title = stringResource(R.string.app_name), onBack = null) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.model_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.model_body, ModelManager.APPROX_SIZE_MB))
            Text(stringResource(R.string.model_wifi_hint), style = MaterialTheme.typography.bodySmall)
            val p = progress
            if (p != null) {
                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.model_downloading, (p * 100).toInt()))
            } else {
                Button(
                    onClick = {
                        error = null
                        progress = 0f
                        scope.launch {
                            try {
                                models.download { progress = it }
                                onReady()
                            } catch (e: Exception) {
                                error = e.message ?: e.toString()
                                progress = null
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.model_download)) }
            }
            error?.let { Text(stringResource(R.string.model_failed, it), color = MaterialTheme.colorScheme.error) }
        }
    }
}
