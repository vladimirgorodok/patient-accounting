package com.mypractice.patients.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.Payment
import com.mypractice.patients.data.Session
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.fmtDateTimeRu
import com.mypractice.patients.data.maskDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parseDateRu
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parsePayment
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useList
import java.time.LocalDate
import java.time.YearMonth

private val MONTHS = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

private data class PayRow(
    val key: String,
    val date: String,        // "YYYY-MM-DD"
    val patientId: String,
    val amount: Double,
    val label: String,
    val sub: String,
    val sessionId: String? = null,
    val payment: Payment? = null,
)

private fun sessionPayDate(s: Session): String =
    s.paymentDate?.takeIf { it.isNotBlank() } ?: s.dateStr()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(onOpenSession: (String) -> Unit) {
    val sessions = useList("sessions", ::parseSession)
    val payments = useList("payments", ::parsePayment)
    val patients = useList("patients", ::parsePatient)

    var month by remember { mutableStateOf(YearMonth.now()) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Payment?>(null) }
    var deleteTarget by remember { mutableStateOf<Payment?>(null) }

    val prefix = "%04d-%02d".format(month.year, month.monthValue)
    val names = remember(patients) { patients.associate { it.id to it.fio } }

    val rows = remember(sessions, payments, prefix) {
        val list = mutableListOf<PayRow>()
        sessions.forEach { s ->
            val amount = Math.round(s.paymentAmount).toDouble()
            val date = sessionPayDate(s)
            if (amount <= 0.0 || date.isBlank() || !date.startsWith(prefix)) return@forEach
            list += PayRow(
                key = "s:${s.id}",
                date = date,
                patientId = s.patientId,
                amount = amount,
                label = if (s.isSession) "Сеанс" else "Консультация",
                sub = listOf(fmtDateTimeRu(s.datetime), s.comment).filter { it.isNotBlank() }.joinToString(" · "),
                sessionId = s.id,
            )
        }
        payments.forEach { p ->
            if (p.date.isBlank() || !p.date.startsWith(prefix)) return@forEach
            list += PayRow(
                key = "p:${p.id}",
                date = p.date,
                patientId = p.patientId,
                amount = Math.round(p.amount).toDouble(),
                label = "Оплата",
                sub = p.comment,
                payment = p,
            )
        }
        list.sortedWith(
            compareByDescending<PayRow> { it.date }
                .thenByDescending { if (it.sessionId != null) sessions.find { s -> s.id == it.sessionId }?.datetime ?: 0L else 0L },
        )
    }

    val sessionsSum = rows.filter { it.label == "Сеанс" }.sumOf { it.amount }
    val consultSum = rows.filter { it.label == "Консультация" }.sumOf { it.amount }
    val otherSum = rows.filter { it.label == "Оплата" }.sumOf { it.amount }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showForm = true
            }) { Icon(Icons.Default.Add, "Оплата") }
        },
    ) { pad ->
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

            StatCard("За сеансы", sessionsSum)
            StatCard("За консультации", consultSum)
            StatCard("Прочие оплаты", otherSum)
            StatCard("Итого получено", sessionsSum + consultSum + otherSum)

            SectionTitle("Оплаты за ${MONTHS[month.monthValue - 1].lowercase()}")
            if (rows.isEmpty()) {
                Text(
                    "Оплат нет — нажмите «+», чтобы добавить поступление",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            rows.forEach { r ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (r.sessionId != null) onOpenSession(r.sessionId)
                                else r.payment?.let { editing = it; showForm = true }
                            }
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${fmtDateRu(r.date)} · ${names[r.patientId] ?: "пациент?"}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                listOf(r.label, r.sub).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            "${money(r.amount)} ₽",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        if (r.payment != null) {
                            val p = r.payment
                            IconButton(onClick = { editing = p; showForm = true }) {
                                Icon(Icons.Default.Edit, "Изменить оплату")
                            }
                            IconButton(onClick = { deleteTarget = p }) {
                                Icon(Icons.Default.Delete, "Удалить оплату", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.size(80.dp))
        }
    }

    if (showForm) {
        PaymentDialog(
            editing = editing,
            patients = patients.map { it.id to it.fio },
            unpaidSessions = { patientId ->
                if (patientId.isBlank()) emptyList()
                else sessions
                    .filter { it.patientId == patientId && Math.round(it.paymentAmount) <= 0 }
                    .sortedByDescending { it.datetime }
            },
            onDismiss = { showForm = false; editing = null },
        )
    }

    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить оплату?") },
            text = {
                Text(
                    "${fmtDateRu(p.date)} · ${names[p.patientId] ?: "пациент"} · ${money(p.amount)} ₽. " +
                        "Оплата будет удалена безвозвратно.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Db.delete("payments/${p.id}")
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
private fun StatCard(label: String, value: Double) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentDialog(
    editing: Payment?,
    patients: List<Pair<String, String>>,
    unpaidSessions: (String) -> List<Session>,
    onDismiss: () -> Unit,
) {
    var patientId by remember { mutableStateOf(editing?.patientId ?: "") }
    var date by remember { mutableStateOf(fmtDateRu(editing?.date ?: LocalDate.now().toString())) }
    var amount by remember { mutableStateOf(editing?.let { Math.round(it.amount).toString() } ?: "") }
    var comment by remember { mutableStateOf(editing?.comment ?: "") }
    var sessionId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val unpaid = unpaidSessions(patientId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing != null) "Изменить оплату" else "Новая оплата") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Dropdown(
                    "Пациент",
                    listOf("" to "— выбрать —") + patients,
                    patientId,
                    { patientId = it; sessionId = "" },
                )
                Field(
                    "Дата оплаты",
                    date,
                    { date = maskDateRu(it) },
                    keyboardType = KeyboardType.Number,
                    placeholder = "ДД.ММ.ГГГГ",
                )
                Field(
                    "Сумма, ₽",
                    amount,
                    { amount = it },
                    keyboardType = KeyboardType.Number,
                )
                if (editing == null) {
                    Dropdown(
                        "За какой сеанс?",
                        listOf("" to "— без привязки (предоплата / прочее) —") +
                            unpaid.map {
                                it.id to "${it.dateRu()} ${it.timeStr()} · " +
                                    (if (it.isSession) "сеанс" else "консультация")
                            },
                        sessionId,
                        { sessionId = it },
                    )
                }
                Field(
                    "Комментарий",
                    comment,
                    { comment = it },
                    singleLine = false,
                    placeholder = "Например: оплата за курс / перевод",
                )
                if (error.isNotBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val dateIso = parseDateRu(date)
                val amt = amount.trim().toDoubleOrNull()?.let { Math.round(it).toDouble() } ?: 0.0
                when {
                    patientId.isBlank() -> error = "Выберите пациента"
                    amt <= 0.0 -> error = "Укажите сумму оплаты"
                    dateIso.isBlank() -> error = "Укажите дату оплаты (ДД.ММ.ГГГГ)"
                    else -> {
                        if (editing != null) {
                            Db.set(
                                "payments/${editing.id}",
                                mapOf(
                                    "patientId" to patientId,
                                    "date" to dateIso,
                                    "amount" to amt,
                                    "comment" to comment.trim(),
                                ),
                            )
                        } else if (sessionId.isNotBlank()) {
                            Db.set(
                                "sessions/$sessionId",
                                mapOf("paymentAmount" to amt, "paymentDate" to dateIso),
                            )
                        } else {
                            val id = Db.newId("payments")
                            Db.set(
                                "payments/$id",
                                mapOf(
                                    "patientId" to patientId,
                                    "date" to dateIso,
                                    "amount" to amt,
                                    "comment" to comment.trim(),
                                ),
                            )
                        }
                        onDismiss()
                    }
                }
            }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
