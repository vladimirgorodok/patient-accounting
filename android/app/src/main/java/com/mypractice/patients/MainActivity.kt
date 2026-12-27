package com.mypractice.patients

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.mypractice.patients.data.supabase
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import com.mypractice.patients.ui.AppTheme
import com.mypractice.patients.ui.CalendarScreen
import com.mypractice.patients.ui.DictionariesScreen
import com.mypractice.patients.ui.LoginScreen
import com.mypractice.patients.ui.PatientDetailScreen
import com.mypractice.patients.ui.PatientsScreen
import com.mypractice.patients.ui.ReportScreen
import com.mypractice.patients.ui.SessionEditScreen
import com.mypractice.patients.ui.ThemeDialog
import kotlinx.coroutines.launch

private sealed interface Screen {
    data object Patients : Screen
    data class Patient(val id: String) : Screen
    data object Calendar : Screen
    data class Session(val id: String, val patientId: String, val backTo: Screen) : Screen
    data object Dictionaries : Screen
    data object Report : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            AppTheme {
                Root()
            }
        }
    }
}

@Composable
private fun BrandMark() {
    Box(
        Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "П",
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Root() {
    val status by supabase.auth.sessionStatus.collectAsState()
    val user = (status as? SessionStatus.Authenticated)?.session?.user
    val scope = rememberCoroutineScope()
    var showTheme by remember { mutableStateOf(false) }

    if (status is SessionStatus.LoadingFromStorage) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Загрузка…") }
        return
    }
    if (user == null) {
        LoginScreen()
        return
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Patients) }

    // System Back on detail screens returns inside the app (back to the patient
    // list or to the screen it was opened from) instead of closing the app.
    BackHandler(enabled = screen is Screen.Patient || screen is Screen.Session) {
        screen = when (val s = screen) {
            is Screen.Patient -> Screen.Patients
            is Screen.Session -> s.backTo
            else -> screen
        }
    }

    val tabs = listOf(
        Screen.Patients to ("Пациенты" to Icons.Default.Groups),
        Screen.Calendar to ("Календарь" to Icons.Default.CalendarMonth),
        Screen.Dictionaries to ("Справочники" to Icons.Default.MenuBook),
        Screen.Report to ("Отчёт" to Icons.Default.Description),
    )
    // Detail screens bring their own back-arrow header, so the brand bar is only
    // shown on the four root tabs.
    val showBrandBar = screen is Screen.Patients || screen is Screen.Calendar ||
        screen is Screen.Dictionaries || screen is Screen.Report

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = Color.Transparent,
        topBar = {
            if (showBrandBar) {
                TopAppBar(
                    windowInsets = WindowInsets(0),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BrandMark()
                            Column {
                                Text(
                                    "Практика",
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "учёт пациентов",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showTheme = true }) {
                            Icon(Icons.Default.Palette, "Оформление")
                        }
                        IconButton(onClick = { scope.launch { supabase.auth.signOut() } }) {
                            Icon(Icons.Default.Logout, "Выйти")
                        }
                    },
                )
            }
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets(0),
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                tabs.forEach { (tab, meta) ->
                    val (label, icon) = meta
                    NavigationBarItem(
                        selected = screen == tab || (tab is Screen.Patients && screen is Screen.Patient),
                        onClick = { screen = tab },
                        icon = { Icon(icon, label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        val content = Modifier.padding(pad)
        when (val s = screen) {
            is Screen.Patients -> androidx.compose.foundation.layout.Box(content) {
                PatientsScreen(onOpen = { screen = Screen.Patient(it) })
            }

            is Screen.Patient -> androidx.compose.foundation.layout.Box(content) {
                PatientDetailScreen(
                    patientId = s.id,
                    onBack = { screen = Screen.Patients },
                    onOpenSession = { screen = Screen.Session(it, s.id, Screen.Patient(s.id)) },
                    onAddSession = { screen = Screen.Session("", s.id, Screen.Patient(s.id)) },
                )
            }

            is Screen.Calendar -> androidx.compose.foundation.layout.Box(content) {
                CalendarScreen(
                    onOpenSession = { id -> screen = Screen.Session(id, "", Screen.Calendar) },
                    onAddSession = { patientId -> screen = Screen.Session("", patientId, Screen.Calendar) },
                )
            }

            is Screen.Session -> androidx.compose.foundation.layout.Box(content) {
                SessionEditScreen(
                    sessionId = s.id,
                    patientId = s.patientId,
                    onBack = { screen = s.backTo },
                    onOpenPatient = { screen = Screen.Patient(it) },
                )
            }

            is Screen.Dictionaries -> androidx.compose.foundation.layout.Box(content) {
                DictionariesScreen()
            }

            is Screen.Report -> androidx.compose.foundation.layout.Box(content) {
                ReportScreen(onOpenSession = { screen = Screen.Session(it, "", Screen.Report) })
            }
        }
    }

    if (showTheme) ThemeDialog(onDismiss = { showTheme = false })
}
