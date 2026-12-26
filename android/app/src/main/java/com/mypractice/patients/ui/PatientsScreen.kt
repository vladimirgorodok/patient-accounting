package com.mypractice.patients.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FieldValue
import com.mypractice.patients.data.Db
import com.mypractice.patients.data.Patient
import com.mypractice.patients.data.parsePatient
import com.mypractice.patients.data.useList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientsScreen(onOpen: (String) -> Unit) {
    val patients = useList("patients", ::parsePatient)
    var query by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }

    val filtered = patients.filter {
        query.isBlank() || it.fio.contains(query.trim(), ignoreCase = true)
    }.sortedBy { it.lastName }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Default.Add, "Добавить пациента") }
        },
    ) { pad ->
        Column(Modifier.padding(pad)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Поиск") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn {
                items(filtered, key = { it.id }) { p ->
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { onOpen(p.id) },
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(p.fio, style = MaterialTheme.typography.titleMedium)
                            val sub = listOfNotNull(
                                p.dob.takeIf { it.isNotBlank() }?.let { "Дата рождения: $it" },
                                p.address.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (adding) AddPatientDialog(
        onDismiss = { adding = false },
        onSave = { last, first, middle, dob, address ->
            val id = Db.newId("patients")
            Db.set(
                "patients/$id",
                mapOf(
                    "lastName" to last, "firstName" to first, "middleName" to middle,
                    "dob" to dob, "address" to address, "methodIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            adding = false
            onOpen(id)
        },
    )
}

@Composable
private fun AddPatientDialog(onDismiss: () -> Unit, onSave: (String, String, String, String, String) -> Unit) {
    var last by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var middle by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый пациент") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Фамилия", last, { last = it })
                Field("Имя", first, { first = it })
                Field("Отчество", middle, { middle = it })
                Field("Дата рождения (ГГГГ-ММ-ДД)", dob, { dob = it })
                Field("Адрес", address, { address = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (last.isNotBlank()) onSave(last.trim(), first.trim(), middle.trim(), dob.trim(), address.trim()) },
                enabled = last.isNotBlank(),
            ) { Text("Создать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
