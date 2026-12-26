package com.mypractice.patients

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        setContent {
            AppTheme {
                Root()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Root() {
    val status by supabase.auth.sessionStatus.collectAsState()
    val user = (status as? SessionStatus.Authenticated)?.session?.user

    if (status is SessionStatus.LoadingFromStorage) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Загрузка…") }
        return
    }
    if (user == null) {
        LoginScreen()
        return
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Patients) }

    val tabs = listOf(
        Screen.Patients to ("Пациенты" to Icons.Default.Groups),
        Screen.Calendar to ("Календарь" to Icons.Default.CalendarMonth),
        Screen.Dictionaries to ("Справочники" to Icons.Default.MenuBook),
        Screen.Report to ("Отчёт" to Icons.Default.Description),
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { (tab, meta) ->
                    val (label, icon) = meta
                    NavigationBarItem(
                        selected = screen == tab || (tab is Screen.Patients && screen is Screen.Patient),
                        onClick = { screen = tab },
                        icon = { Icon(icon, label) },
                        label = { Text(label) },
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

            is Screen.Patient -> PatientDetailScreen(
                patientId = s.id,
                onBack = { screen = Screen.Patients },
                onOpenSession = { screen = Screen.Session(it, s.id, Screen.Patient(s.id)) },
                onAddSession = { screen = Screen.Session("", s.id, Screen.Patient(s.id)) },
            )

            is Screen.Calendar -> CalendarScreen(
                onOpenSession = { id -> screen = Screen.Session(id, "", Screen.Calendar) },
                onAddSession = { patientId -> screen = Screen.Session("", patientId, Screen.Calendar) },
            )

            is Screen.Session -> SessionEditScreen(
                sessionId = s.id,
                patientId = s.patientId,
                onBack = { screen = s.backTo },
                onOpenPatient = { screen = Screen.Patient(it) },
            )

            is Screen.Dictionaries -> DictionariesScreen()
            is Screen.Report -> ReportScreen(onOpenSession = { screen = Screen.Session(it, "", Screen.Report) })
        }
    }
}
