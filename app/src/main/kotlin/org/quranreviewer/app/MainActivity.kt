package org.quranreviewer.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.quranreviewer.app.ui.AppTheme
import org.quranreviewer.app.ui.HistoryScreen
import org.quranreviewer.app.ui.HomeScreen
import org.quranreviewer.app.ui.ModelScreen
import org.quranreviewer.app.ui.ReciteScreen
import org.quranreviewer.app.ui.ReciteViewModel
import org.quranreviewer.app.ui.ReportScreen
import org.quranreviewer.app.ui.SettingsScreen
import org.quranreviewer.app.ui.SetupScreen

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as QuranApp
        setContent {
            AppTheme {
                var modelReady by remember { mutableStateOf(app.models.isReady) }
                if (!modelReady) {
                    ModelScreen(app.models) { modelReady = true }
                    return@AppTheme
                }
                val nav = rememberNavController()
                val arabicUi = LocalConfiguration.current.locales[0].language == "ar"
                fun surahTitle(n: Int): String {
                    val s = app.quran.surahs[n - 1]
                    return if (arabicUi) "${s.number}. ${s.nameAr}" else "${s.number}. ${s.nameEn}"
                }
                NavHost(nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            surahs = app.quran.surahs,
                            onSurah = { nav.navigate("setup/${it.number}") },
                            onHistory = { nav.navigate("history") },
                            onSettings = { nav.navigate("settings") },
                        )
                    }
                    composable("setup/{surah}", listOf(navArgument("surah") { type = NavType.IntType })) { e ->
                        val surah = app.quran.surahs[e.arguments!!.getInt("surah") - 1]
                        SetupScreen(surah, onBack = { nav.popBackStack() }) { from, to ->
                            nav.navigate("recite/${surah.number}/$from/$to")
                        }
                    }
                    composable(
                        "recite/{surah}/{from}/{to}",
                        listOf(
                            navArgument("surah") { type = NavType.IntType },
                            navArgument("from") { type = NavType.IntType },
                            navArgument("to") { type = NavType.IntType },
                        ),
                    ) { e ->
                        val args = e.arguments!!
                        val surah = args.getInt("surah")
                        val from = args.getInt("from")
                        val to = args.getInt("to")
                        val vm: ReciteViewModel = viewModel()
                        ReciteScreen(
                            vm = vm,
                            title = "${surahTitle(surah)} $from–$to",
                            surah = surah, from = from, to = to,
                            onBack = { nav.popBackStack() },
                            onReport = { id ->
                                nav.navigate("report/$id") { popUpTo("recite/{surah}/{from}/{to}") { inclusive = true } }
                            },
                        )
                    }
                    composable("report/{id}", listOf(navArgument("id") { type = NavType.LongType })) { e ->
                        val session = remember { app.sessions.load(e.arguments!!.getLong("id")) }
                        if (session == null) {
                            nav.popBackStack()
                        } else {
                            ReportScreen(
                                session = session,
                                title = "${surahTitle(session.surah)} ${session.fromAyah}–${session.toAyah}",
                                onBack = { nav.popBackStack() },
                                onReciteAgain = {
                                    nav.navigate("recite/${session.surah}/${session.fromAyah}/${session.toAyah}") {
                                        popUpTo("report/{id}") { inclusive = true }
                                    }
                                },
                            )
                        }
                    }
                    composable("history") {
                        val sessions = remember { app.sessions.all() }
                        HistoryScreen(sessions, onBack = { nav.popBackStack() }, onOpen = { nav.navigate("report/$it") })
                    }
                    composable("settings") {
                        SettingsScreen(app.settings, onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
