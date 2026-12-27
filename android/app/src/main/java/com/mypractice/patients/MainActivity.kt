package com.mypractice.patients

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.mypractice.patients.data.supabase
import com.mypractice.patients.ui.AppTheme
import com.mypractice.patients.ui.Avatar
import com.mypractice.patients.ui.BrandMark
import com.mypractice.patients.ui.CalendarScreen
import com.mypractice.patients.ui.DictionariesScreen
import com.mypractice.patients.ui.LocalExtra
import com.mypractice.patients.ui.LoginScreen
import com.mypractice.patients.ui.PatientDetailScreen
import com.mypractice.patients.ui.PatientsScreen
import com.mypractice.patients.ui.ReportScreen
import com.mypractice.patients.ui.SessionEditScreen
import com.mypractice.patients.ui.SquareIconButton
import com.mypractice.patients.ui.ThemeDialog
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.launch

private sealed interface Screen {
    data object Patients : Screen
    data class Patient(val id: String) : Screen
    data object Calendar : Screen
    data class Session(val id: String, val patientId: String, val backTo: Screen) : Screen
    data object Dictionaries : Screen
    data object Report : Screen
}

private data class TabSpec(
    val screen: Screen,
    val label: String,
    val icon: ImageVector,
    val iconSelected: ImageVector,
)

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
private fun BrandBar(email: String, onTheme: () -> Unit, onSignOut: () -> Unit) {
    val ex = LocalExtra.current
    var menu by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ex.glass,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandMark(size = 38.dp, corner = 12.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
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
            SquareIconButton(Icons.Default.Palette, "Оформление", onTheme)
            Spacer(Modifier.width(8.dp))
            Box {
                Avatar(
                    text = email.ifBlank { "П" }.take(1).uppercase(),
                    seed = email.ifBlank { "П" },
                    size = 40.dp,
                    onClick = { menu = true },
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            "АККАУНТ",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            email.ifBlank { "—" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Данные общие для всех пользователей",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DropdownMenuItem(
                        text = { Text("Оформление") },
                        leadingIcon = { Icon(Icons.Default.Palette, null) },
                        onClick = { menu = false; onTheme() },
                    )
                    DropdownMenuItem(
                        text = { Text("Выйти", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.Logout, null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { menu = false; onSignOut() },
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomDock(tabs: List<TabSpec>, current: Screen, onSelect: (Screen) -> Unit) {
    val ex = LocalExtra.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ex.glass,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEach { tab ->
                val selected = current == tab.screen ||
                    (tab.screen is Screen.Patients && current is Screen.Patient)
                val bg by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    label = "navBg",
                )
                val fg = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg)
                        .clickable { onSelect(tab.screen) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        if (selected) tab.iconSelected else tab.icon,
                        tab.label,
                        tint = fg,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun Root() {
    val status by supabase.auth.sessionStatus.collectAsState()
    val user = (status as? SessionStatus.Authenticated)?.session?.user
    val email = user?.email ?: ""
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
        TabSpec(Screen.Patients, "Пациенты", Icons.Outlined.Groups, Icons.Filled.Groups),
        TabSpec(Screen.Calendar, "Календарь", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
        TabSpec(Screen.Dictionaries, "Справочники", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
        TabSpec(Screen.Report, "Отчёт", Icons.Outlined.Description, Icons.Filled.Description),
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
                BrandBar(
                    email = email,
                    onTheme = { showTheme = true },
                    onSignOut = { scope.launch { supabase.auth.signOut() } },
                )
            }
        },
        bottomBar = {
            BottomDock(tabs = tabs, current = screen, onSelect = { screen = it })
        },
    ) { pad ->
        val content = Modifier.padding(pad)
        when (val s = screen) {
            is Screen.Patients -> Box(content) {
                PatientsScreen(onOpen = { screen = Screen.Patient(it) })
            }

            is Screen.Patient -> Box(content) {
                PatientDetailScreen(
                    patientId = s.id,
                    onBack = { screen = Screen.Patients },
                    onOpenSession = { screen = Screen.Session(it, s.id, Screen.Patient(s.id)) },
                    onAddSession = { screen = Screen.Session("", s.id, Screen.Patient(s.id)) },
                )
            }

            is Screen.Calendar -> Box(content) {
                CalendarScreen(
                    onOpenSession = { id -> screen = Screen.Session(id, "", Screen.Calendar) },
                    onAddSession = { patientId -> screen = Screen.Session("", patientId, Screen.Calendar) },
                )
            }

            is Screen.Session -> Box(content) {
                SessionEditScreen(
                    sessionId = s.id,
                    patientId = s.patientId,
                    onBack = { screen = s.backTo },
                    onOpenPatient = { screen = Screen.Patient(it) },
                )
            }

            is Screen.Dictionaries -> Box(content) {
                DictionariesScreen()
            }

            is Screen.Report -> Box(content) {
                ReportScreen(onOpenSession = { screen = Screen.Session(it, "", Screen.Report) })
            }
        }
    }

    if (showTheme) ThemeDialog(onDismiss = { showTheme = false })
}
