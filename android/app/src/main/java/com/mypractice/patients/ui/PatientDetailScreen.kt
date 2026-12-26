package com.mypractice.patients.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.supabase
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mypractice.patients.data.Patient
import com.mypractice.patients.data.PatientReq
import com.mypractice.patients.data.Photo
import com.mypractice.patients.data.Session
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parsePatientReq
import com.mypractice.patients.data.parsePayment
import com.mypractice.patients.data.parsePhoto
import com.mypractice.patients.data.parseReq
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.useDoc
import com.mypractice.patients.data.useList
import com.mypractice.patients.data.Method
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.maskDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parseDateRu
import com.mypractice.patients.data.parseMethod

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(
    patientId: String,
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onAddSession: () -> Unit,
) {
    val patient = useDoc("patients/$patientId", ::parsePatient)
    val photos = useList("patients/$patientId/photos", ::parsePhoto)
    val reqDict = useList("requests", ::parseReq)
    val patientReqs = useList("patients/$patientId/requests", ::parsePatientReq)
    val methods = useList("methods", ::parseMethod)
    val sessions = useList("sessions", ::parseSession).filter { it.patientId == patientId }
    val payments = useList("payments", ::parsePayment).filter { it.patientId == patientId }

    var last by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var middle by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(patient) {
        patient?.let {
            last = it.lastName; first = it.firstName; middle = it.middleName
            dob = fmtDateRu(it.dob); address = it.address; saved = false
        }
    }

    var fullIndex by remember { mutableStateOf<Int?>(null) }
    var deleteSessionTarget by remember { mutableStateOf<Session?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: return@rememberLauncherForActivityResult
        val name = "${System.currentTimeMillis()}.jpg"
        scope.launch {
            try {
                val path = "patients/$patientId/$name"
                withContext(Dispatchers.IO) {
                    supabase.storage.from("photos").upload(path, bytes)
                    val url = supabase.storage.from("photos").publicUrl(path)
                    Db.set(
                        "patients/$patientId/photos/${Db.newId("patients/$patientId/photos")}",
                        mapOf(
                            "url" to url,
                            "sort" to System.currentTimeMillis(),
                        ),
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Не удалось загрузить фото: ${e.message ?: "ошибка"}",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                Text(patient?.fio ?: "…", style = MaterialTheme.typography.titleLarge)
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddSession) { Icon(Icons.Default.Add, "Сеанс") }
        },
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            if (patient == null) { Text("Загрузка…"); return@Column }

            // ---- photos ----
            SectionTitle("Фото")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                photos.sortedBy { it.sort }.forEachIndexed { index, ph ->
                    AsyncImage(
                        model = ph.url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { fullIndex = index },
                    )
                }
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { uploadLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Add, "Добавить фото") }
            }

            // ---- fields ----
            SectionTitle("Данные")
            Field("Фамилия", last, { last = it; saved = false })
            Field("Имя", first, { first = it; saved = false })
            Field("Отчество", middle, { middle = it; saved = false })
            Field(
                "Дата рождения",
                dob,
                { dob = maskDateRu(it); saved = false },
                keyboardType = KeyboardType.Number,
                placeholder = "ДД.ММ.ГГГГ",
            )
            Field("Адрес", address, { address = it; saved = false }, singleLine = false)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        Db.set(
                            "patients/$patientId",
                            mapOf(
                                "lastName" to last.trim(), "firstName" to first.trim(),
                                "middleName" to middle.trim(), "dob" to parseDateRu(dob),
                                "address" to address.trim(), "methodIds" to patient!!.methodIds,
                            ),
                        )
                        saved = true
                    },
                ) { Text("Сохранить") }
                if (saved) Text("✓ Сохранено", color = MaterialTheme.colorScheme.secondary)
            }

            // ---- methods ----
            SectionTitle("Методы работы")
            methods.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = patient.methodIds.contains(m.id),
                        onCheckedChange = { checked ->
                            val ids = if (checked) patient.methodIds + m.id else patient.methodIds - m.id
                            Db.set("patients/$patientId", mapOf("methodIds" to ids))
                        },
                    )
                    Text("${m.title} — ${m.deductionRate.toInt()}%")
                }
            }
            if (methods.isEmpty()) Text("Справочник методов пуст (вкладка «Справочники»)", style = MaterialTheme.typography.bodySmall)

            // ---- requests ----
            SectionTitle("Запросы")
            AddRequestForm(patientId, reqDict)
            patientReqs.sortedByDescending { it.date }.forEach { pr ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(reqDict.find { it.id == pr.requestId }?.title ?: "—")
                        Text(
                            listOf(fmtDateRu(pr.date), pr.comment).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { Db.delete("patients/$patientId/requests/${pr.id}") }) {
                        Icon(Icons.Default.Delete, "Удалить")
                    }
                }
            }

            // ---- sessions ----
            SectionTitle("Сеансы и консультации")
            sessions.sortedByDescending { it.datetime }.forEach { s ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(s.id) },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${s.dateRu()} ${s.timeStr()} · ${if (s.isSession) "сеанс" else "консультация"}")
                        Text(
                            when (s.status) { "done" -> "проведён"; "canceled" -> "отменён"; else -> "запланирован" } +
                                (if (s.paymentAmount > 0) " · оплата ${money(s.paymentAmount)} ₽" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { deleteSessionTarget = s }) {
                        Icon(Icons.Default.Delete, "Удалить", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (sessions.isEmpty()) Text("Сеансов нет", style = MaterialTheme.typography.bodySmall)

            // ---- standalone payments ----
            SectionTitle("Оплаты")
            payments.sortedByDescending { it.date }.forEach { p ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${fmtDateRu(p.date)} · ${p.comment.ifBlank { "Оплата" }}")
                        Text(
                            "${money(p.amount)} ₽",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = { Db.delete("payments/${p.id}") }) {
                        Icon(Icons.Default.Delete, "Удалить оплату", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (payments.isEmpty()) Text("Отдельных оплат нет", style = MaterialTheme.typography.bodySmall)

            androidx.compose.foundation.layout.Spacer(Modifier.size(80.dp))
        }
    }

    // ---- delete session confirmation ----
    deleteSessionTarget?.let { s ->
        AlertDialog(
            onDismissRequest = { deleteSessionTarget = null },
            title = { Text("Удалить запись?") },
            text = { Text("${s.dateRu()} ${s.timeStr()} — запись будет удалена безвозвратно.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        Db.delete("sessions/${s.id}")
                        deleteSessionTarget = null
                    },
                ) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteSessionTarget = null }) { Text("Отмена") }
            },
        )
    }

    // ---- fullscreen photo pager ----
    fullIndex?.let { start ->
        val pagerState = rememberPagerState(initialPage = start) { photos.size }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (photos.isNotEmpty()) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val ph = photos.sortedBy { it.sort }[page]
                    AsyncImage(
                        model = ph.url,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            IconButton(
                onClick = { fullIndex = null },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) { Icon(Icons.Default.Close, "Закрыть", tint = Color.White) }
            IconButton(
                onClick = {
                    val ph = photos.sortedBy { it.sort }.getOrNull(pagerState.currentPage)
                    if (ph != null) Db.delete("patients/$patientId/photos/${ph.id}")
                    if (photos.size <= 1) fullIndex = null
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) { Icon(Icons.Default.Delete, "Удалить фото", tint = Color.White) }
        }
    }
}

@Composable
private fun AddRequestForm(patientId: String, reqDict: List<com.mypractice.patients.data.ReqDict>) {
    var requestId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1.2f)) {
            Dropdown(
                "Запрос",
                reqDict.map { it.id to it.title },
                requestId,
                { requestId = it },
            )
        }
        Box(Modifier.weight(1f)) {
            Field(
                "Дата",
                date,
                { date = maskDateRu(it) },
                keyboardType = KeyboardType.Number,
                placeholder = "ДД.ММ.ГГГГ",
            )
        }
        TextButton(
            onClick = {
                if (requestId.isBlank()) return@TextButton
                Db.set(
                    "patients/$patientId/requests/${Db.newId("patients/$patientId/requests")}",
                    mapOf("requestId" to requestId, "date" to parseDateRu(date), "comment" to comment.trim()),
                )
                requestId = ""; date = ""; comment = ""
            },
            enabled = requestId.isNotBlank(),
        ) { Text("Добавить") }
    }
    if (reqDict.isEmpty()) Text("Справочник запросов пуст (вкладка «Справочники»)", style = MaterialTheme.typography.bodySmall)
    Field("Комментарий к запросу", comment, { comment = it })
}
