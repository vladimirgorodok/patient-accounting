package com.mypractice.patients.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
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
import androidx.compose.ui.unit.dp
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
    val paidSum = paying.sumOf { it.paymentAmount }

    // fact: actual deductions paid out this month (by payout date)
    val factSessions = sessions.filter {
        it.isSession && it.deductionActual != null && (it.deductionPaidAt ?: "").startsWith(prefix)
    }
    val factSum = factSessions.sumOf { it.deductionActual ?: 0.0 }

    // consultation payments this month
    val consultSum = sessions.filter {
        !it.isSession && it.status == "done" && (it.paymentDate ?: "").startsWith(prefix)
    }.sumOf { it.paymentAmount }

    // debt: done sessions with payment, no fact yet
    val debt = sessions.filter {
        it.isSession && it.status == "done" && it.paymentAmount > 0 && it.deductionActual == null
    }.sortedByDescending { it.datetime }

    Scaffold { pad ->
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
                Text("${MONTHS[month.monthValue - 1]} ${month.year}", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ChevronRight, "Вперёд") }
            }

            Stat("Оплаты за сеансы", paidSum)
            Stat("К отчислению (план)", planSum)
            Stat("Отчислено (факт)", factSum)
            Stat("Остаток (не отчислено)", debt.sumOf { it.plan(methods) })
            Stat("Оплаты за консультации", consultSum)

            SectionTitle("Не отчислено (${debt.size})")
            if (debt.isEmpty()) Text("Все отчислено ✓", color = MaterialTheme.colorScheme.secondary)
            debt.forEach { s ->
                val p = patients.find { it.id == s.patientId }
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable { onOpenSession(s.id) },
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${p?.fio ?: "пациент?"} · ${s.dateStr()}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Оплата ${s.paymentAmount.toInt()} → к отчислению ${"%.2f".format(s.plan(methods))}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            SectionTitle("Отчислено в этом месяце")
            if (factSessions.isEmpty()) Text("—", style = MaterialTheme.typography.bodySmall)
            factSessions.sortedBy { it.deductionPaidAt }.forEach { s ->
                val p = patients.find { it.id == s.patientId }
                Text(
                    "${s.deductionPaidAt} · ${p?.fio ?: "пациент?"} — ${"%.2f".format(s.deductionActual ?: 0.0)}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(s.id) }
                        .padding(vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: Double) {
    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(label)
            Text(
                "%.2f".format(value),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
