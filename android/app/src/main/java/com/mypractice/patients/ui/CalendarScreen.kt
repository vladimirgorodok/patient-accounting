package com.mypractice.patients.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.Patient
import com.mypractice.patients.data.Session
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useList
import java.time.LocalDate
import java.time.YearMonth

private val DAY_NAMES = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val MONTHS = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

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
            ExtendedFloatingActionButton(
                onClick = { pickingPatient = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Сеанс", fontWeight = FontWeight.Bold) },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            ) {
                SquareIconButton(Icons.Default.ChevronLeft, "Предыдущий месяц", {
                    month = month.minusMonths(1)
                })
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        MONTHS[month.monthValue - 1],
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        month.year.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SquareIconButton(Icons.Default.ChevronRight, "Следующий месяц", {
                    month = month.plusMonths(1)
                })
            }

            AppCard(padding = PaddingValues(10.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    DAY_NAMES.forEach {
                        Text(
                            it.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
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
                                DayCell(
                                    dayNum = dayNum,
                                    isSel = isSel,
                                    isToday = isToday,
                                    isSunday = dow == 6,
                                    statuses = daySessions.map { it.status },
                                    onClick = { selected = dateStr },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Box(Modifier.weight(1f).height(52.dp))
                            }
                        }
                    }
                }

                Row(
                    Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(LocalExtra.current.plannedFg, "запланирован")
                    LegendDot(LocalExtra.current.ok, "проведён")
                    LegendDot(LocalExtra.current.danger, "отменён")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "День · ${fmtDateRu(selected)}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 2.dp),
                )
                val dayList = (byDate[selected] ?: emptyList()).sortedBy { it.datetime }
                if (dayList.isEmpty()) {
                    AppCard(padding = PaddingValues(20.dp)) {
                        Text(
                            "Свободно — записей на этот день нет",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                        dayList.forEachIndexed { index, s ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val patient = patients.find { it.id == s.patientId }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSession(s.id) }
                                    .padding(vertical = 8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            s.timeStr(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                        StatusBadge(s.status)
                                    }
                                    Text(
                                        patient?.fio ?: "пациент?",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                    Text(
                                        (if (s.isSession) "сеанс" else "консультация") +
                                            (if (s.paymentAmount > 0) " · оплата ${money(s.paymentAmount)} ₽" else ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { deleteTarget = s }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        "Удалить",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(84.dp))
        }
    }

    if (pickingPatient) {
        AlertDialog(
            onDismissRequest = { pickingPatient = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Выберите пациента", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    if (patients.isEmpty()) {
                        Text(
                            "Список пациентов пуст — добавьте в разделе «Пациенты»",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    patients.sortedBy { it.lastName }.forEach { p: Patient ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    pickingPatient = false
                                    onAddSession(p.id)
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                        ) {
                            Avatar(text = p.fio, seed = p.id, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                p.fio,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickingPatient = false }) { Text("Отмена") } },
        )
    }

    deleteTarget?.let { s ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Удалить запись?", fontWeight = FontWeight.ExtraBold) },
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
private fun DayCell(
    dayNum: Int,
    isSel: Boolean,
    isToday: Boolean,
    isSunday: Boolean,
    statuses: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (isSel) MaterialTheme.colorScheme.surface
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val ex = LocalExtra.current
    val dots = buildList {
        if (statuses.any { it == "done" }) add(ex.ok)
        if (statuses.any { it == "planned" || (it != "done" && it != "canceled") }) add(ex.plannedFg)
        if (statuses.any { it == "canceled" }) add(ex.danger)
    }
    Box(
        modifier
            .padding(2.dp)
            .height(52.dp)
            .clip(shape)
            .background(bg)
            .let {
                if (isSel) it.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else it
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .let { if (isToday) it.background(brandBrush()) else it },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    dayNum.toString(),
                    fontSize = 12.5.sp,
                    fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.SemiBold,
                    color = when {
                        isToday -> Color.White
                        isSunday -> LocalExtra.current.warn
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            if (dots.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 3.dp),
                ) {
                    dots.take(3).forEach { c ->
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(c),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
