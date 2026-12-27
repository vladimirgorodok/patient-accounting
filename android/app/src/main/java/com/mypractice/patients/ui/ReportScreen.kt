package com.mypractice.patients.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val debtSum = debt.sumOf { it.plan(methods) }

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { pad ->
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Оплаты за месяц", paidMonthSum, Modifier.weight(1f))
                StatCard("К отчислению (план)", planSum, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard("Отчислено (факт)", factSum, Modifier.weight(1f))
                StatCard("Остаток", debtSum, Modifier.weight(1f), danger = debtSum > 0)
            }

            SectionTitle("Оплаты за месяц (${paidSessions.size})", PaddingValues(top = 4.dp, bottom = 0.dp))
            if (paidSessions.isEmpty()) {
                EmptyLine("Оплат нет — оплата указывается в карточке сеанса")
            } else {
                AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    paidSessions.forEachIndexed { index, s ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val p = patients.find { it.id == s.patientId }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(s.id) }
                                .padding(vertical = 9.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    p?.fio ?: "пациент?",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    (if (s.isSession) "Сеанс" else "Консультация") + " · " +
                                        fmtDateRu(s.paymentDate?.takeIf { it.isNotBlank() } ?: s.dateStr()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "${money(s.paymentAmount)} ₽",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            SectionTitle("Не отчислено (${debt.size})", PaddingValues(top = 4.dp, bottom = 0.dp))
            if (debt.isEmpty()) {
                AppCard(padding = PaddingValues(16.dp)) {
                    Text(
                        "Всё отчислено ✓",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalExtra.current.ok,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    debt.forEachIndexed { index, s ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val p = patients.find { it.id == s.patientId }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(s.id) }
                                .padding(vertical = 9.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${p?.fio ?: "пациент?"} · ${s.dateRu()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "Оплата ${money(s.paymentAmount)} ₽ → к отчислению ${money(s.plan(methods))} ₽",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${money(s.plan(methods))} ₽",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            SectionTitle("Отчислено в этом месяце", PaddingValues(top = 4.dp, bottom = 0.dp))
            if (factSessions.isEmpty()) {
                EmptyLine("Пока ничего не перечислено")
            } else {
                AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                    factSessions.sortedBy { it.deductionPaidAt }.forEachIndexed { index, s ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val p = patients.find { it.id == s.patientId }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSession(s.id) }
                                .padding(vertical = 9.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    p?.fio ?: "пациент?",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    fmtDateRu(s.deductionPaidAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "${money(s.deductionActual ?: 0.0)} ₽",
                                style = MaterialTheme.typography.titleSmall,
                                color = LocalExtra.current.ok,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(84.dp))
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Double,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    val ex = LocalExtra.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier.height(92.dp),
    ) {
        Row(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        if (danger) Brush.verticalGradient(listOf(ex.danger, Color(0xFFF97316)))
                        else brandBrush(),
                    ),
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    label.uppercase(),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${money(value)} ₽",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    AppCard(padding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
