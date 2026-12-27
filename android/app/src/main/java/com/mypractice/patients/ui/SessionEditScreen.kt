package com.mypractice.patients.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.sp
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.fmtDateTimeRu
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.maskDateTimeRu
import com.mypractice.patients.data.maskDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parseDateTimeRu
import com.mypractice.patients.data.parseDateRu
import com.mypractice.patients.data.parseMethod
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useDoc
import com.mypractice.patients.data.useList

private val TYPES = listOf("session" to "Сеанс", "consultation" to "Консультация")
private val STATUSES = listOf("planned" to "Запланирован", "done" to "Проведён", "canceled" to "Отменён")

@Composable
fun SessionEditScreen(
    sessionId: String,
    patientId: String,
    onBack: () -> Unit,
    onOpenPatient: (String) -> Unit,
) {
    val isNew = sessionId.isEmpty()
    val loaded = useDoc(if (isNew) "" else "sessions/$sessionId", ::parseSession)
    val methods = useList("methods", ::parseMethod)
    val patients = useList("patients", ::parsePatient)
    // when opened from calendar/report the patient id comes from the session doc
    val effPatientId = patientId.ifBlank { loaded?.patientId ?: "" }
    val patient = patients.find { it.id == effPatientId }

    var type by remember { mutableStateOf("session") }
    var datetime by remember { mutableStateOf(LocalLike.nowRu()) }
    var duration by remember { mutableStateOf("60") }
    var methodId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("planned") }
    var amount by remember { mutableStateOf("0") }
    var paymentDate by remember { mutableStateOf("") }
    var actual by remember { mutableStateOf("") }
    var paidAt by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var inited by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(loaded) {
        if (loaded != null && !inited) {
            type = loaded.type
            datetime = fmtDateTimeRu(loaded.datetime)
            duration = loaded.durationMin.toString()
            methodId = loaded.methodId
            status = loaded.status
            amount = Math.round(loaded.paymentAmount).toString()
            paymentDate = fmtDateRu(loaded.paymentDate)
            actual = loaded.deductionActual?.let { Math.round(it).toString() } ?: ""
            paidAt = fmtDateRu(loaded.deductionPaidAt)
            comment = loaded.comment
            inited = true
        }
    }

    val amountD = amount.toDoubleOrNull() ?: 0.0
    val rate = methods.find { it.id == methodId }?.deductionRate ?: 50.0
    val plan = if (type == "session" && amountD > 0) amountD * rate / 100 else 0.0
    val actualD = actual.toDoubleOrNull() ?: 0.0

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            DetailHeader(
                title = if (isNew) "Новая запись" else "Запись",
                subtitle = patient?.fio,
                onBack = onBack,
            )
        },
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            patient?.let {
                AppCard(
                    padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = { onOpenPatient(it.id) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(text = it.fio, seed = it.id, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "ПАЦИЕНТ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                it.fio,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                            )
                        }
                        Text(
                            "Карточка →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            AppCard {
                CardTitle("Запись")
                Dropdown("Тип", TYPES, type, { type = it })
                MaskedField(
                    "Дата и время",
                    datetime,
                    { datetime = it },
                    ::maskDateTimeRu,
                    placeholder = "ДД.ММ.ГГГГ ЧЧ:ММ",
                )
                Field("Длительность, мин", duration, { duration = it }, keyboardType = KeyboardType.Number)
                if (type == "session") {
                    Dropdown(
                        "Метод работы",
                        (listOf("" to "— не выбран —") + methods.map { it.id to "${it.title} (${it.deductionRate.toInt()}%)" }),
                        methodId,
                        { methodId = it },
                    )
                }
                Dropdown("Статус", STATUSES, status, { status = it })
            }

            AppCard {
                CardTitle("Оплата")
                Field("Сумма оплаты, ₽", amount, { amount = it }, keyboardType = KeyboardType.Number)
                MaskedField(
                    "Дата оплаты",
                    paymentDate,
                    { paymentDate = it },
                    ::maskDateRu,
                    placeholder = "ДД.ММ.ГГГГ",
                )
            }

            if (type == "session") {
                AppCard {
                    CardTitle("Отчисление")
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "К отчислению · ${rate.toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "${money(plan)} ₽",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                    if (amountD > 0 && methodId.isBlank()) {
                        Text(
                            "Метод не выбран — считается по умолчанию 50%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Field(
                        "Факт отчисления, ₽",
                        actual,
                        { actual = it },
                        keyboardType = KeyboardType.Number,
                        placeholder = "пусто = не перечислено",
                    )
                    MaskedField(
                        "Дата перечисления",
                        paidAt,
                        { paidAt = it },
                        ::maskDateRu,
                        placeholder = "ДД.ММ.ГГГГ",
                    )
                    Text(
                        "Остаток: ${money(plan - actualD)} ₽",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            AppCard {
                CardTitle("Прочее")
                Field("Комментарий", comment, { comment = it }, singleLine = false)
            }

            GradientButton(
                text = "Сохранить",
                onClick = {
                    val id = if (isNew) Db.newId("sessions") else sessionId
                    val paymentIso = parseDateRu(paymentDate).takeIf { it.isNotBlank() }
                    val paidIso = parseDateRu(paidAt).takeIf { it.isNotBlank() }
                    val actualWhole = actual.trim().takeIf { it.isNotBlank() }
                        ?.toDoubleOrNull()?.let { Math.round(it).toDouble() }
                    Db.set(
                        "sessions/$id",
                        mapOf(
                            "patientId" to effPatientId,
                            "type" to type,
                            "datetime" to parseDateTimeRu(datetime),
                            "durationMin" to (duration.toIntOrNull() ?: 60),
                            "methodId" to methodId,
                            "status" to status,
                            "paymentAmount" to Math.round(amountD).toDouble(),
                            "paymentDate" to paymentIso,
                            "deductionActual" to actualWhole,
                            "deductionPaidAt" to paidIso,
                            "comment" to comment.trim(),
                        ),
                    )
                    onBack()
                },
                modifier = Modifier.padding(top = 2.dp),
            )
            if (!isNew) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Удалить запись", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.padding(bottom = 16.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Удалить запись?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("Запись будет удалена безвозвратно.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        Db.delete("sessions/$sessionId")
                        confirmDelete = false
                        onBack()
                    },
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            },
        )
    }
}

private object LocalLike {
    fun nowRu(): String = fmtDateTimeRu(System.currentTimeMillis())
}
