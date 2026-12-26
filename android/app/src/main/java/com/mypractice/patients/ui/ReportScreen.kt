package com.mypractice.patients.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parseMethod
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useList
import java.time.YearMonth

private val MONTHS = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(onOpenSession: (String) -> Unit) {
    val sessions = useList("sessions", ::parseSession)
    val patients = useList("patients", ::parsePatient)
    val methods = useList("methods", ::parseMethod)

    var month by remember { mutableStateOf(YearMonth.now()) }
    val prefix = "%04d-%02d".format(month.year, month.monthValue)

    // plan: done sessions with payment this month
    val paying = sessions.filter {
        it.isSession && it.status == "done" && (it.paymentDate ?: "").startsWith(prefix)
    }
    val planSum = paying.sumOf { it.plan(methods) }

    // fact: actual deductions paid out this month (by payout date)
    val factSessions = sessions.filter {
        it.isSession && it.deductionActual != null && (it.deductionPaidAt ?: "").startsWith(prefix)
    }
    val factSum = factSessions.sumOf { it.deductionActual ?: 0.0 }

    // payments for the month (session or consultation), by payment date or session date
    val paidSessions = sessions
        .filter { s ->
            Math.round(s.paymentAmount) > 0 &&
                (s.paymentDate?.takeIf { it.isNotBlank() } ?: s.dateStr()).startsWith(prefix)
        }
        .sortedByDescending { it.datetime }
    val paidMonthSum = paidSessions.sumOf { Math.round(it.paymentAmount).toDouble() }

    // debt: done sessions with payment, no fact yet
    val debt = sessions.filter {
        it.isSession && it.status == "done" && it.paymentAmount > 0 && it.deductionActual == null
    }.sortedByDescending { it.datetime }

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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

            Stat("Оплаты за месяц", paidMonthSum)
            Stat("К отчислению (план)", planSum)
            Stat("Отчислено (факт)", factSum)
            Stat("Остаток (не отчислено)", debt.sumOf { it.plan(methods) })

            SectionTitle("Оплаты за месяц (${paidSessions.size})")
            if (paidSessions.isEmpty()) {
                Text(
                    "Оплат нет — оплата указывается в карточке сеанса",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            paidSessions.forEach { s ->
                val p = patients.find { it.id == s.patientId }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(s.id) },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(p?.fio ?: "пациент?", style = MaterialTheme.typography.titleSmall)
                            Text(
                                (if (s.isSession) "Сеанс" else "Консультация") + " · " +
                                    fmtDateRu(s.paymentDate?.takeIf { it.isNotBlank() } ?: s.dateStr()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            "${money(s.paymentAmount)} ₽",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            SectionTitle("Не отчислено (${debt.size})")
            if (debt.isEmpty()) Text("Все отчислено ✓", color = MaterialTheme.colorScheme.primary)
            debt.forEach { s ->
                val p = patients.find { it.id == s.patientId }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(s.id) },
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${p?.fio ?: "пациент?"} · ${s.dateRu()}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Оплата ${money(s.paymentAmount)} ₽ → к отчислению ${money(s.plan(methods))} ₽",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SectionTitle("Отчислено в этом месяце")
            if (factSessions.isEmpty()) Text("—", style = MaterialTheme.typography.bodySmall)
            factSessions.sortedBy { it.deductionPaidAt }.forEach { s ->
                val p = patients.find { it.id == s.patientId }
                Text(
                    "${fmtDateRu(s.deductionPaidAt)} · ${p?.fio ?: "пациент?"} — ${money(s.deductionActual ?: 0.0)} ₽",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(s.id) }
                        .padding(vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: Double) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                "${money(value)} ₽",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
