package com.mypractice.patients.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ponytail: payment lives on the session, one payment per session; split into payments/ collection when partial payouts appear

data class Patient(
    val id: String,
    val lastName: String,
    val firstName: String,
    val middleName: String,
    val dob: String,
    val address: String,
    val methodIds: List<String>,
) {
    val fio get() = listOf(lastName, firstName, middleName).filter { it.isNotBlank() }.joinToString(" ")
}

data class Photo(val id: String, val url: String, val sort: Int)

data class ReqDict(val id: String, val title: String)

data class PatientReq(val id: String, val requestId: String, val date: String, val comment: String)

data class Method(val id: String, val title: String, val deductionRate: Double)

data class Session(
    val id: String,
    val patientId: String,
    val type: String,            // "session" | "consultation"
    val datetime: Long,          // epoch millis
    val durationMin: Int,
    val methodId: String,
    val status: String,          // "planned" | "done" | "canceled"
    val paymentAmount: Double,
    val paymentDate: String?,    // "YYYY-MM-DD"
    val deductionActual: Double?,
    val deductionPaidAt: String?,
    val comment: String,
) {
    val isSession get() = type == "session"

    /** plan = payment * method rate / 100, sessions only, never stored */
    fun plan(methods: List<Method>): Double =
        if (!isSession || paymentAmount <= 0) 0.0
        else paymentAmount * (methods.find { it.id == methodId }?.deductionRate ?: 50.0) / 100.0

    fun dateStr(): String = DATE.format(Instant.ofEpochMilli(datetime).atZone(ZoneId.systemDefault()))
    fun timeStr(): String = TIME.format(Instant.ofEpochMilli(datetime).atZone(ZoneId.systemDefault()))

    companion object {
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun now(): Long = System.currentTimeMillis()

        fun parseDateTime(s: String): Long = try {
            val ldt = LocalDateTime.parse(s.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }

        fun empty(patientId: String) = Session(
            id = "", patientId = patientId, type = "session", datetime = now(),
            durationMin = 60, methodId = "", status = "planned",
            paymentAmount = 0.0, paymentDate = null, deductionActual = null,
            deductionPaidAt = null, comment = "",
        )
    }
}

// ---- parsers from JSON maps ----

private fun s(m: Map<String, Any?>, k: String): String = m[k] as? String ?: ""
private fun d(m: Map<String, Any?>, k: String): Double = (m[k] as? Number)?.toDouble() ?: 0.0
private fun i(m: Map<String, Any?>, k: String): Int = (m[k] as? Number)?.toInt() ?: 0
private fun ds(m: Map<String, Any?>, k: String): String? = m[k] as? String

fun parsePatient(id: String, m: Map<String, Any?>) = Patient(
    id, s(m, "lastName"), s(m, "firstName"), s(m, "middleName"),
    s(m, "dob"), s(m, "address"), (m["methodIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
)

fun parsePhoto(id: String, m: Map<String, Any?>) = Photo(id, s(m, "url"), i(m, "sort"))

fun parseReq(id: String, m: Map<String, Any?>) = ReqDict(id, s(m, "title"))

fun parsePatientReq(id: String, m: Map<String, Any?>) =
    PatientReq(id, s(m, "requestId"), s(m, "date"), s(m, "comment"))

fun parseMethod(id: String, m: Map<String, Any?>) = Method(id, s(m, "title"), d(m, "deductionRate"))

fun parseSession(id: String, m: Map<String, Any?>) = Session(
    id = id,
    patientId = s(m, "patientId"),
    type = s(m, "type").ifBlank { "session" },
    datetime = (m["datetime"] as? Number)?.toLong() ?: Session.now(),
    durationMin = i(m, "durationMin").takeIf { it > 0 } ?: 60,
    methodId = s(m, "methodId"),
    status = s(m, "status").ifBlank { "planned" },
    paymentAmount = d(m, "paymentAmount"),
    paymentDate = ds(m, "paymentDate"),
    deductionActual = (m["deductionActual"] as? Number)?.toDouble(),
    deductionPaidAt = ds(m, "deductionPaidAt"),
    comment = s(m, "comment"),
)
