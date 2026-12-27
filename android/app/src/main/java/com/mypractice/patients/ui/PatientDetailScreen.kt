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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.Method
import com.mypractice.patients.data.PatientReq
import com.mypractice.patients.data.ReqDict
import com.mypractice.patients.data.Session
import com.mypractice.patients.data.fmtDateRu
import com.mypractice.patients.data.maskDateRu
import com.mypractice.patients.data.money
import com.mypractice.patients.data.parseDateRu
import com.mypractice.patients.data.parseMethod
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.parsePatientReq
import com.mypractice.patients.data.parsePhoto
import com.mypractice.patients.data.parseReq
import com.mypractice.patients.data.parseSession
import com.mypractice.patients.data.supabase
import com.mypractice.patients.data.useDoc
import com.mypractice.patients.data.useList
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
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
            DetailHeader(
                title = patient?.fio ?: "…",
                subtitle = "Карточка пациента",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddSession,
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
            if (patient == null) {
                Text("Загрузка…", Modifier.padding(16.dp))
                return@Column
            }
            Spacer(Modifier.height(2.dp))

            // ---- photos ----
            AppCard(padding = PaddingValues(14.dp)) {
                CardTitle("Фото")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    photos.sortedBy { it.sort }.forEachIndexed { index, ph ->
                        AsyncImage(
                            model = ph.url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { fullIndex = index },
                        )
                    }
                    Box(
                        Modifier
                            .size(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { uploadLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Add,
                                "Добавить фото",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                "Фото",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // ---- fields ----
            AppCard {
                CardTitle("Данные")
                Field("Фамилия", last, { last = it; saved = false })
                Field("Имя", first, { first = it; saved = false })
                Field("Отчество", middle, { middle = it; saved = false })
                MaskedField(
                    "Дата рождения",
                    dob,
                    { dob = it; saved = false },
                    ::maskDateRu,
                    placeholder = "ДД.ММ.ГГГГ",
                )
                Field("Адрес", address, { address = it; saved = false }, singleLine = false)
                GradientButton(
                    text = "Сохранить",
                    onClick = {
                        Db.set(
                            "patients/$patientId",
                            mapOf(
                                "lastName" to last.trim(), "firstName" to first.trim(),
                                "middleName" to middle.trim(), "dob" to parseDateRu(dob),
                                "address" to address.trim(), "methodIds" to patient.methodIds,
                            ),
                        )
                        saved = true
                    },
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (saved) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            null,
                            tint = LocalExtra.current.ok,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            "Сохранено",
                            color = LocalExtra.current.ok,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // ---- methods ----
            AppCard {
                CardTitle("Методы работы")
                if (methods.isEmpty()) {
                    Text(
                        "Справочник методов пуст (вкладка «Справочники»)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        methods.forEach { m ->
                            val selected = patient.methodIds.contains(m.id)
                            PillChip(
                                label = "${m.title} · ${m.deductionRate.toInt()}%",
                                selected = selected,
                                onClick = {
                                    val ids = if (selected) patient.methodIds - m.id
                                    else patient.methodIds + m.id
                                    Db.set("patients/$patientId", mapOf("methodIds" to ids))
                                },
                            )
                        }
                    }
                }
            }

            // ---- requests ----
            AppCard {
                CardTitle("Запросы")
                AddRequestForm(patientId, reqDict)
                if (patientReqs.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                patientReqs.sortedByDescending { it.date }.forEach { pr ->
                    RequestRow(patientId, pr, reqDict)
                }
            }

            // ---- sessions ----
            AppCard {
                CardTitle("Сеансы и консультации")
                if (sessions.isEmpty()) {
                    Text(
                        "Сеансов пока нет",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                sessions.sortedByDescending { it.datetime }.forEachIndexed { index, s ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSession(s.id) }
                            .padding(vertical = 4.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${s.dateRu()} ${s.timeStr()} · ${if (s.isSession) "сеанс" else "консультация"}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatusBadge(s.status)
                                if (s.paymentAmount > 0) {
                                    Text(
                                        "оплата ${money(s.paymentAmount)} ₽",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { deleteSessionTarget = s }) {
                            Icon(
                                Icons.Default.Delete,
                                "Удалить",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(84.dp))
        }
    }

    // ---- delete session confirmation ----
    deleteSessionTarget?.let { s ->
        AlertDialog(
            onDismissRequest = { deleteSessionTarget = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Удалить запись?", fontWeight = FontWeight.ExtraBold) },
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
        val sortedPhotos = photos.sortedBy { it.sort }
        val pagerState = rememberPagerState(initialPage = start) { photos.size }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (sortedPhotos.isNotEmpty()) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val ph = sortedPhotos.getOrNull(page)
                    if (ph != null) {
                        AsyncImage(
                            model = ph.url,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        "${pagerState.currentPage + 1} / ${sortedPhotos.size}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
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
                    val ph = sortedPhotos.getOrNull(pagerState.currentPage)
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
private fun RequestRow(patientId: String, pr: PatientReq, reqDict: List<ReqDict>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                reqDict.find { it.id == pr.requestId }?.title ?: "—",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                listOf(fmtDateRu(pr.date), pr.comment).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { Db.delete("patients/$patientId/requests/${pr.id}") }) {
            Icon(
                Icons.Default.Delete,
                "Удалить",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AddRequestForm(patientId: String, reqDict: List<ReqDict>) {
    var requestId by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Dropdown(
            "Запрос",
            reqDict.map { it.id to it.title },
            requestId,
            { requestId = it },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                MaskedField(
                    "Дата",
                    date,
                    { date = it },
                    ::maskDateRu,
                    placeholder = "ДД.ММ.ГГГГ",
                )
            }
            Box(Modifier.weight(1.3f)) {
                Field("Комментарий", comment, { comment = it })
            }
        }
        GradientButton(
            text = "Добавить запрос",
            enabled = requestId.isNotBlank(),
            onClick = {
                Db.set(
                    "patients/$patientId/requests/${Db.newId("patients/$patientId/requests")}",
                    mapOf("requestId" to requestId, "date" to parseDateRu(date), "comment" to comment.trim()),
                )
                requestId = ""; date = ""; comment = ""
            },
        )
        if (reqDict.isEmpty()) {
            Text(
                "Справочник запросов пуст (вкладка «Справочники»)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
