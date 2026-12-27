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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.parseMethod
import com.mypractice.patients.data.parseReq
import com.mypractice.patients.data.useList

@Composable
fun DictionariesScreen() {
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.padding(top = 4.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SegmentButton("Запросы", tab == 0, { tab = 0 }, Modifier.weight(1f))
                    SegmentButton("Методы", tab == 1, { tab = 1 }, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.padding(top = 12.dp))
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (tab == 0) RequestsDict() else MethodsDict()
                Spacer(Modifier.padding(bottom = 24.dp))
            }
        }
    }
}

@Composable
private fun SegmentButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    ) {
        Text(
            label,
            Modifier.padding(vertical = 10.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

@Composable
private fun RequestsDict() {
    val requests = useList("requests", ::parseReq)
    var title by remember { mutableStateOf("") }

    AppCard {
        CardTitle("Новый запрос")
        Field("Название запроса", title, { title = it })
        GradientButton(
            text = "Добавить запрос",
            enabled = title.isNotBlank(),
            onClick = {
                if (title.isBlank()) return@GradientButton
                Db.set("requests/${Db.newId("requests")}", mapOf("title" to title.trim()))
                title = ""
            },
        )
    }

    if (requests.isEmpty()) {
        AppCard(padding = PaddingValues(20.dp)) {
            Text(
                "Пока пусто — добавьте первый запрос",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            requests.sortedBy { it.title }.forEachIndexed { index, r ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    Text(
                        r.title,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(onClick = { Db.delete("requests/${r.id}") }) {
                        Icon(
                            Icons.Default.Delete,
                            "Удалить",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodsDict() {
    val methods = useList("methods", ::parseMethod)
    var title by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("50") }

    AppCard {
        CardTitle("Новый метод")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1.5f)) {
                Field("Название метода", title, { title = it })
            }
            Box(Modifier.weight(0.8f)) {
                Field("Ставка, %", rate, { rate = it }, keyboardType = KeyboardType.Number)
            }
        }
        GradientButton(
            text = "Добавить метод",
            enabled = title.isNotBlank(),
            onClick = {
                if (title.isBlank()) return@GradientButton
                Db.set(
                    "methods/${Db.newId("methods")}",
                    mapOf(
                        "title" to title.trim(),
                        "deductionRate" to (rate.toDoubleOrNull() ?: 50.0).let { Math.round(it).toDouble() },
                    ),
                )
                title = ""; rate = "50"
            },
        )
    }

    if (methods.isEmpty()) {
        AppCard(padding = PaddingValues(20.dp)) {
            Text(
                "Пока пусто — добавьте первый метод работы",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            methods.forEachIndexed { index, m ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) {
                    Text(
                        m.title,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            "${m.deductionRate.toInt()}%",
                            Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = { Db.delete("methods/${m.id}") }) {
                        Icon(
                            Icons.Default.Delete,
                            "Удалить",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
