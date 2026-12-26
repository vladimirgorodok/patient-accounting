package com.mypractice.patients.data

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---- UI formatting: dates as ДД.ММ.ГГГГ, money as whole rubles ----

/** "YYYY-MM-DD" (or any ISO datetime) → "ДД.ММ.ГГГГ" */
fun fmtDateRu(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    val s = iso.trim()
    if (Regex("""^\d{2}\.\d{2}\.\d{4}$""").matches(s)) return s
    val m = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(s) ?: return s
    return "${m.groupValues[3]}.${m.groupValues[2]}.${m.groupValues[1]}"
}

/** "ДД.ММ.ГГГГ" → "YYYY-MM-DD" (empty string when invalid) */
fun parseDateRu(text: String): String {
    val s = text.trim()
    val m = Regex("""^(\d{2})\.(\d{2})\.(\d{4})$""").find(s)
    if (m != null) {
        val dd = m.groupValues[1].toInt()
        val mm = m.groupValues[2].toInt()
        val yyyy = m.groupValues[3].toInt()
        return try {
            LocalDate.of(yyyy, mm, dd)
            "$yyyy-${m.groupValues[2]}-${m.groupValues[1]}"
        } catch (_: Exception) {
            ""
        }
    }
    if (Regex("""^\d{4}-\d{2}-\d{2}$""").matches(s)) return s
    return ""
}

fun maskDateRu(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(8)
    val sb = StringBuilder()
    for ((i, ch) in digits.withIndex()) {
        if (i == 2 || i == 4) sb.append('.')
        sb.append(ch)
    }
    return sb.toString()
}

/** epoch millis → "ДД.ММ.ГГГГ ЧЧ:ММ" */
fun fmtDateTimeRu(millis: Long): String =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

fun maskDateTimeRu(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(12)
    val date = maskDateRu(digits.take(8))
    if (digits.length <= 8) return date
    var out = date + " " + digits.substring(8, minOf(10, digits.length))
    if (digits.length > 10) out += ":" + digits.substring(10, 12)
    return out
}

/** "ДД.ММ.ГГГГ ЧЧ:ММ" (legacy "YYYY-MM-DD HH:mm" also accepted) → epoch millis */
fun parseDateTimeRu(text: String, fallback: Long = System.currentTimeMillis()): Long {
    val s = text.trim()
    val m = Regex("""^(\d{2})\.(\d{2})\.(\d{4}) (\d{2}):(\d{2})$""").find(s)
    if (m != null) {
        return try {
            LocalDateTime.of(
                m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt(),
                m.groupValues[4].toInt(), m.groupValues[5].toInt(),
            ).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (_: Exception) {
            fallback
        }
    }
    return try {
        LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } catch (_: Exception) {
        fallback
    }
}

private val MONEY_FORMAT: NumberFormat =
    NumberFormat.getIntegerInstance(Locale.forLanguageTag("ru-RU"))

/** Whole rubles with grouping: 1500.0 → "1 500" */
fun money(v: Double): String = MONEY_FORMAT.format(Math.round(v))

// Payments live in two places: payment fields on a session (paymentAmount/paymentDate)
// and standalone `payments` records (prepayment, package, other) not tied to a session.

data class Payment(
    val id: String,
    val patientId: String,
    val date: String,       // "YYYY-MM-DD"
    val amount: Double,
    val comment: String,
)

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
    fun dateRu(): String = fmtDateRu(dateStr())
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

fun parsePayment(id: String, m: Map<String, Any?>) = Payment(
    id = id,
    patientId = s(m, "patientId"),
    date = s(m, "date"),
    amount = d(m, "amount"),
    comment = s(m, "comment"),
)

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
