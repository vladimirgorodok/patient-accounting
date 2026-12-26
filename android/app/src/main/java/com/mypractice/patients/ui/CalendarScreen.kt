package com.mypractice.patients.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.Patient
import com.mypractice.patients.data.Session
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useList
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

private val DAY_NAMES = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val MONTHS = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(onOpenSession: (String) -> Unit, onAddSession: (String) -> Unit) {
    val sessions = useList("sessions", ::parseSession)
    val patients = useList("patients", ::parsePatient)

    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now().toString()) }
    var pickingPatient by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Session?>(null) }

    val byDate: Map<String, List<Session>> = sessions.groupBy { it.dateStr() }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FloatingActionButton(onClick = { pickingPatient = true }) { Icon(Icons.Default.Add, "Сеанс") }
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ChevronLeft, "Назад") }
                Text(
                    "${MONTHS[month.monthValue - 1]} ${month.year}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ChevronRight, "Вперёд") }
            }

            Row(Modifier.fillMaxWidth()) {
                DAY_NAMES.forEach {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }

            val first = month.atDay(1)
            val offset = first.dayOfWeek.value - 1 // Monday = 1
            val days = month.lengthOfMonth()
            var cell = 0
            (0 until ((offset + days + 6) / 7)).forEach { _ ->
                Row(Modifier.fillMaxWidth()) {
                    (0 until 7).forEach { dow ->
                        val dayNum = cell - offset + 1
                        cell++
                        if (dayNum in 1..days) {
                            val date = month.atDay(dayNum)
                            val dateStr = date.toString()
                            val daySessions = byDate[dateStr] ?: emptyList()
                            val isSel = dateStr == selected
                            val isToday = date == LocalDate.now()
                            Box(
                                Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSel) MaterialTheme.colorScheme.primary
                                        else if (isToday) MaterialTheme.colorScheme.primaryContainer
                                        else androidx.compose.ui.graphics.Color.Transparent,
                                    )
                                    .clickable { selected = dateStr }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        dayNum.toString(),
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (daySessions.any { it.isSession }) Dot(MaterialTheme.colorScheme.secondary)
                                        if (daySessions.any { !it.isSession }) Dot(MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                            }
                        } else {
                            Box(Modifier.weight(1f))
                        }
                    }
                }
            }

            Text(
                "● сеансы   ● консультации",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )

            SectionTitle("День: ${fmtDateRu(selected)}")
            val dayList = (byDate[selected] ?: emptyList()).sortedBy { it.datetime }
            if (dayList.isEmpty()) Text("Свободно", style = MaterialTheme.typography.bodySmall)
            dayList.forEach { s ->
                Card(
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                ) {
                    val patient = patients.find { it.id == s.patientId }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSession(s.id) }
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${s.timeStr()} · ${patient?.fio ?: "пациент?"} · " +
                                    (if (s.isSession) "сеанс" else "консультация"),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                when (s.status) { "done" -> "проведён"; "canceled" -> "отменён"; else -> "запланирован" } +
                                    (if (s.paymentAmount > 0) " · оплата ${money(s.paymentAmount)} ₽" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { deleteTarget = s }) {
                            Icon(Icons.Default.Delete, "Удалить", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.size(80.dp))
        }
    }

    if (pickingPatient) {
        AlertDialog(
            onDismissRequest = { pickingPatient = false },
            title = { Text("Пациент") },
            text = {
                Column {
                    if (patients.isEmpty()) Text("Список пациентов пуст — добавьте в разделе «Пациенты»")
                    patients.sortedBy { it.lastName }.forEach { p: Patient ->
                        Text(
                            p.fio,
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pickingPatient = false
                                    onAddSession(p.id)
                                }
                                .padding(vertical = 10.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {},
        )
    }

    deleteTarget?.let { s ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить запись?") },
            text = {
                Text(
                    "«${patients.find { it.id == s.patientId }?.fio ?: "пациент"}» · " +
                        "${fmtDateRu(s.dateStr())} ${s.timeStr()}. Запись будет удалена безвозвратно.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Db.delete("sessions/${s.id}")
                        deleteTarget = null
                    },
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun Dot(color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color),
    )
}
