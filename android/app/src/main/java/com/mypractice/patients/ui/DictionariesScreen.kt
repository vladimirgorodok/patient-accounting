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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.mypractice.patients.data.parseMethod
import com.mypractice.patients.data.parseReq
import com.mypractice.patients.data.useList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionariesScreen() {
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize(),
        ) {
            TabRow(selectedTabIndex = tab) {
                Tab(tab == 0, onClick = { tab = 0 }, text = { Text("Запросы") })
                Tab(tab == 1, onClick = { tab = 1 }, text = { Text("Методы") })
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (tab == 0) RequestsDict() else MethodsDict()
            }
        }
    }
}

@Composable
private fun RequestsDict() {
    val requests = useList("requests", ::parseReq)
    var title by remember { mutableStateOf("") }

    SectionTitle("Все запросы")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box1(Modifier.weight(1f)) {
            Field("Название запроса", title, { title = it })
        }
        Button(
            onClick = {
                if (title.isBlank()) return@Button
                Db.set("requests/${Db.newId("requests")}", mapOf("title" to title.trim()))
                title = ""
            },
            enabled = title.isNotBlank(),
        ) { Text("Добавить") }
    }
    requests.sortedBy { it.title }.forEach { r ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(r.title, Modifier.weight(1f))
            IconButton(onClick = { Db.delete("requests/${r.id}") }) { Icon(Icons.Default.Delete, "Удалить") }
        }
    }
    if (requests.isEmpty()) Text("Пока пусто", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun MethodsDict() {
    val methods = useList("methods", ::parseMethod)
    var title by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("50") }

    SectionTitle("Все методы")
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box1(Modifier.weight(1.5f)) { Field("Название метода", title, { title = it }) }
        Box1(Modifier.weight(0.7f)) {
            Field("Ставка %", rate, { rate = it }, keyboardType = KeyboardType.Number)
        }
        Button(
            onClick = {
                if (title.isBlank()) return@Button
                Db.set(
                    "methods/${Db.newId("methods")}",
                    mapOf("title" to title.trim(), "deductionRate" to (rate.toDoubleOrNull() ?: 50.0).let { Math.round(it).toDouble() }),
                )
                title = ""; rate = "50"
            },
            enabled = title.isNotBlank(),
        ) { Text("+") }
    }
    methods.forEach { m ->
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                Text("${m.title} — ${m.deductionRate.toInt()}%", Modifier.weight(1f))
                IconButton(onClick = { Db.delete("methods/${m.id}") }) { Icon(Icons.Default.Delete, "Удалить") }
            }
        }
    }
    if (methods.isEmpty()) Text("Пока пусто", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Box1(modifier: Modifier, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(modifier, contentAlignment = Alignment.CenterStart) { content() }
}
