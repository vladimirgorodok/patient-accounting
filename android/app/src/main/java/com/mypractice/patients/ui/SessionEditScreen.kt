package com.mypractice.patients.ui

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.Method
import com.mypractice.patients.data.Session
import com.mypractice.patients.data.fmtDateTimeRu
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.maskDateTimeRu
import com.mypractice.patients.data.maskDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parseDateTimeRu
import com.mypractice.patients.data.parseDateRu
import com.mypractice.patients.data.parseMethod
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useDoc
import com.mypractice.patients.data.useList
import com.mypractice.patients.data.parsePatient
import java.time.format.DateTimeFormatter

private val TYPES = listOf("session" to "Сеанс", "consultation" to "Консультация")
private val STATUSES = listOf("planned" to "Запланирован", "done" to "Проведён", "canceled" to "Отменён")

@OptIn(ExperimentalMaterial3Api::class)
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
    var datetime by remember {
        mutableStateOf(
            LocalLike.nowRu(),
        )
    }
    var duration by remember { mutableStateOf("60") }
    var methodId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("planned") }
    var amount by remember { mutableStateOf("0") }
    var paymentDate by remember { mutableStateOf("") }
    var actual by remember { mutableStateOf("") }
    var paidAt by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var inited by remember { mutableStateOf(false) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                Text(
                    if (isNew) "Новая запись" else "Запись",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            patient?.let {
                Text(
                    "Пациент: ${it.fio}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                )
                TextButton(onClick = { onOpenPatient(it.id) }) { Text("Открыть карточку →") }
            }

            Dropdown("Тип", TYPES, type, { type = it })
            Field(
                "Дата и время",
                datetime,
                { datetime = maskDateTimeRu(it) },
                keyboardType = KeyboardType.Number,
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

            SectionTitle("Оплата")
            Field("Сумма оплаты, ₽", amount, { amount = it }, keyboardType = KeyboardType.Number)
            Field(
                "Дата оплаты",
                paymentDate,
                { paymentDate = maskDateRu(it) },
                keyboardType = KeyboardType.Number,
                placeholder = "ДД.ММ.ГГГГ",
            )

            if (type == "session") {
                SectionTitle("Отчисление")
                Text(
                    "К отчислению (по методу ${rate.toInt()}%): ${money(plan)} ₽",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall,
                )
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
                Field(
                    "Дата перечисления",
                    paidAt,
                    { paidAt = maskDateRu(it) },
                    keyboardType = KeyboardType.Number,
                    placeholder = "ДД.ММ.ГГГГ",
                )
                Text(
                    "Остаток: ${money(plan - actualD)} ₽",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionTitle("Прочее")
            Field("Комментарий", comment, { comment = it }, singleLine = false)

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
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
                    shape = MaterialTheme.shapes.small,
                ) { Text("Сохранить") }
                if (!isNew) {
                    TextButton(
                        onClick = {
                            Db.delete("sessions/$sessionId")
                            onBack()
                        },
                    ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

private object LocalLike {
    fun nowRu(): String = fmtDateTimeRu(System.currentTimeMillis())
}
