package org.quranreviewer.app.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.quranreviewer.app.QuranApp
import org.quranreviewer.app.R
import org.quranreviewer.app.audio.Recorder
import org.quranreviewer.app.data.Session
import org.quranreviewer.matcher.RecitationMatcher

sealed interface ReciteState {
    data object Ready : ReciteState
    data class Recording(val elapsedMs: Long) : ReciteState
    data class Processing(val progress: Float) : ReciteState
    data class Done(val sessionId: Long) : ReciteState
    data class Failed(val message: String) : ReciteState
}

class ReciteViewModel(app: Application) : AndroidViewModel(app) {
    private val quranApp = app as QuranApp
    private val recorder = Recorder()
    private val _state = MutableStateFlow<ReciteState>(ReciteState.Ready)
    val state: StateFlow<ReciteState> = _state
    val level: StateFlow<Float> = recorder.level
    private var job: Job? = null

    fun start(surah: Int, from: Int, to: Int) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            val started = System.currentTimeMillis()
            val ticker = launch {
                while (true) {
                    _state.value = ReciteState.Recording(System.currentTimeMillis() - started)
                    delay(250)
                }
            }
            val audio = try {
                recorder.record()
            } catch (e: Exception) {
                ticker.cancel()
                if (e is CancellationException) throw e
                _state.value = ReciteState.Failed(e.message ?: e.toString())
                return@launch
            }
            ticker.cancel()
            val duration = System.currentTimeMillis() - started
            _state.value = ReciteState.Processing(0f)
            try {
                val id = withContext(Dispatchers.Default) { check(audio, surah, from, to, duration) }
                _state.value = ReciteState.Done(id)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.value = ReciteState.Failed(e.message ?: e.toString())
            }
        }
    }

    fun stop() = recorder.stop()

    fun reset() {
        job?.cancel()
        _state.value = ReciteState.Ready
    }

    private fun check(audio: FloatArray, surah: Int, from: Int, to: Int, durationMs: Long): Long {
        val quran = quranApp.quran
        val recognizer = quranApp.models.recognizer()
        val heard = recognizer.transcribe(audio) { p -> _state.value = ReciteState.Processing(p) }
        val passage = quran.passage(surah, from, to)
        val matcher = RecitationMatcher(quranApp.settings.matchSettings(), quran.index)
        val report = matcher.match(passage, quran.dropLeadingBasmala(surah, from, heard))
        val session = Session(System.currentTimeMillis(), surah, from, to, durationMs, report)
        quranApp.sessions.save(session)
        return session.id
    }
}

@Composable
fun ReciteScreen(
    vm: ReciteViewModel,
    title: String,
    surah: Int,
    from: Int,
    to: Int,
    onBack: () -> Unit,
    onReport: (Long) -> Unit,
) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val level by vm.level.collectAsStateWithLifecycle()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }

    LaunchedEffect(state) {
        (state as? ReciteState.Done)?.let {
            vm.reset()
            onReport(it.sessionId)
        }
    }

    AppScaffold(title = title, onBack = { vm.reset(); onBack() }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when (val s = state) {
                ReciteState.Ready -> {
                    if (!hasPermission) {
                        Text(stringResource(R.string.mic_permission_needed), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                            Text(stringResource(R.string.grant_permission))
                        }
                    } else {
                        Text(stringResource(R.string.tap_to_start), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { vm.start(surah, from, to) }, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                            Text(stringResource(R.string.start), fontSize = 20.sp)
                        }
                    }
                }
                is ReciteState.Recording -> {
                    Text(stringResource(R.string.recording), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(16.dp))
                    Text(formatElapsed(s.elapsedMs), fontSize = 40.sp)
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(progress = { level }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(32.dp))
                    Button(onClick = vm::stop, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                        Text(stringResource(R.string.stop_and_check), fontSize = 20.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { vm.reset() }) { Text(stringResource(R.string.cancel)) }
                }
                is ReciteState.Processing -> {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.processing))
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                }
                is ReciteState.Failed -> {
                    Text(stringResource(R.string.error_generic, s.message), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { vm.reset() }) { Text(stringResource(R.string.try_again)) }
                }
                is ReciteState.Done -> CircularProgressIndicator()
            }
        }
    }
}

private fun formatElapsed(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
