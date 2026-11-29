package com.medlens.ai.data

import java.time.LocalDate
import java.time.ZoneOffset

object TrendAnalyzer {
    fun normalizeIndicatorKey(rawName: String): String {
        val clean = rawName.trim()
        val upper = clean.uppercase()
        return when {
            upper.contains("ALT") || upper.contains("GPT") -> "ALT (GPT)"
            upper.contains("AST") || upper.contains("GOT") -> "AST (GOT)"
            upper.contains("GGT") -> "GGT"
            upper.contains("TRIGLYCERIDE") || upper.contains("TRIGLYCERID") -> "Triglyceride"
            upper.contains("LDL") -> "LDL-Cholesterol"
            upper.contains("HDL") -> "HDL-Cholesterol"
            upper.contains("CHOLESTEROL") -> "Cholesterol toàn phần"
            upper.contains("HBA1C") -> "HbA1c"
            upper.contains("GLUCOSE") || upper.contains("ĐƯỜNG HUYẾT") -> "Glucose (Đường huyết)"
            upper.contains("CREATININE") || upper.contains("CREATININ") -> "Creatinine"
            upper.contains("URIC") -> "Acid Uric"
            upper.contains("APTT") || upper.contains("TCK") -> "APTT"
            upper == "INR" || Regex("\\bINR\\b").containsMatchIn(upper) -> "INR"
            upper.contains("PROTHROMBIN") || upper.contains("TỶ LỆ PT") || Regex("\\bPT\\b").containsMatchIn(upper) -> "Prothrombin (PT)"
            else -> clean
        }
    }

    fun classifyCategory(indicatorName: String): IndicatorCategory {
        val norm = FamilyProfile.stripVietnameseAccents(indicatorName).lowercase()
        return when {
            listOf(
                "alt", "gpt", "ast", "got", "ggt", "bilirubin", "albumin",
                "protein toan phan", "alp", "men gan", "gan", "ldh"
            ).any { tokenMatch(norm, it) } -> IndicatorCategory.LIVER

            listOf(
                "triglycerid", "cholesterol", "ldl", "hdl", "lipid", "mo mau", "vldl"
            ).any { norm.contains(it) } -> IndicatorCategory.LIPIDS

            listOf(
                "glucose", "hba1c", "duong huyet", "insulin", "fructosamin"
            ).any { norm.contains(it) } -> IndicatorCategory.GLUCOSE

            listOf(
                "creatinin", "urea", "ure", "egfr", "gfr", "uric", "bun", "microalbumin", "cystatin"
            ).any { tokenMatch(norm, it) } -> IndicatorCategory.KIDNEY

            listOf(
                "aptt", "inr", "prothrombin", "fibrinogen", "d-dimer", "ddimer",
                "dong mau", "tck", "thrombin", "pt"
            ).any { tokenMatch(norm, it) } -> IndicatorCategory.COAGULATION

            listOf(
                "wbc", "rbc", "hgb", "hb", "hemoglobin", "hct", "hematocrit", "plt",
                "tieu cau", "bach cau", "hong cau", "mcv", "mch", "mchc", "rdw",
                "mpv", "pct", "pdw", "neu", "lym", "mono", "eos", "baso", "ferritin", "sat huyet"
            ).any { tokenMatch(norm, it) } -> IndicatorCategory.BLOOD

            listOf(
                "tsh", "ft3", "ft4", "free t3", "free t4", "t3", "t4", "anti-tpo", "tuyen giap"
            ).any { tokenMatch(norm, it) } -> IndicatorCategory.THYROID

            listOf(
                "natri", "kali", "clo", "canxi", "calci", "magie", "phospho",
                "na+", "k+", "cl-", "ca++", "dien giai"
            ).any { tokenMatch(norm, it) } -> IndicatorCategory.ELECTROLYTE

            else -> IndicatorCategory.OTHER
        }
    }

    private fun tokenMatch(normalized: String, keyword: String): Boolean {
        return if (keyword.length <= 3 && !keyword.contains(" ") && !keyword.contains("+") && !keyword.contains("-")) {
            Regex("(^|[^a-z0-9])${Regex.escape(keyword)}([^a-z0-9]|$)").containsMatchIn(normalized)
        } else {
            normalized.contains(keyword)
        }
    }

    fun parseReferenceRange(raw: String): ParsedReferenceRange? {
        val cleaned = raw
            .replace(",", ".")
            .replace("–", "-")
            .replace("—", "-")
            .replace("−", "-")
            .replace("~", "-")
            .replace("≤", "<=")
            .replace("≥", ">=")
            .trim()
        if (cleaned.isBlank()) return null

        // Range pattern: "3.9 - 6.4" or "25-38 giây" or "(0.8 - 1.2)"
        val rangeMatch = Regex("(-?\\d+(?:\\.\\d+)?)\\s*-\\s*(-?\\d+(?:\\.\\d+)?)").find(cleaned)
        if (rangeMatch != null) {
            val a = rangeMatch.groupValues[1].toDoubleOrNull()
            val b = rangeMatch.groupValues[2].toDoubleOrNull()
            if (a != null && b != null && b >= a) {
                return ParsedReferenceRange(min = a, max = b)
            }
        }

        // Upper bound only: "< 40", "<= 5.2"
        val upperMatch = Regex("<=?\\s*(-?\\d+(?:\\.\\d+)?)").find(cleaned)
        if (upperMatch != null) {
            val max = upperMatch.groupValues[1].toDoubleOrNull()
            if (max != null) {
                return ParsedReferenceRange(min = 0.0.takeIf { max > 0.0 }, max = max)
            }
        }

        // Lower bound only: "> 1.0", ">= 60"
        val lowerMatch = Regex(">=?\\s*(-?\\d+(?:\\.\\d+)?)").find(cleaned)
        if (lowerMatch != null) {
            val min = lowerMatch.groupValues[1].toDoubleOrNull()
            if (min != null) {
                return ParsedReferenceRange(min = min, max = null)
            }
        }

        return null
    }

    fun parseRecordDateEpochMillis(recordDate: String): Long? {
        val clean = recordDate.trim()
        if (clean.isBlank()) return null
        val dmy = Regex("(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})").find(clean)
        if (dmy != null) {
            val d = dmy.groupValues[1].toIntOrNull() ?: return null
            val m = dmy.groupValues[2].toIntOrNull() ?: return null
            val y = dmy.groupValues[3].toIntOrNull() ?: return null
            return runCatching {
                LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        }
        val ymd = Regex("(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})").find(clean)
        if (ymd != null) {
            val y = ymd.groupValues[1].toIntOrNull() ?: return null
            val m = ymd.groupValues[2].toIntOrNull() ?: return null
            val d = ymd.groupValues[3].toIntOrNull() ?: return null
            return runCatching {
                LocalDate.of(y, m, d).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
        }
        return null
    }

    fun buildTrendSeries(records: List<MedicalRecord>): List<IndicatorTrendSeries> {
        val grouped = linkedMapOf<String, MutableList<Pair<Long, IndicatorTrendPoint>>>()

        records.sortedWith(
            compareBy<MedicalRecord>(
                { parseRecordDateEpochMillis(it.recordDate) ?: it.createdAt },
                { it.createdAt }
            )
        ).forEach { record ->
            val sortKey = parseRecordDateEpochMillis(record.recordDate) ?: record.createdAt
            record.labIndicators.forEach { indicator ->
                val num = indicator.parsedNumericValue() ?: return@forEach
                val key = normalizeIndicatorKey(indicator.name)
                val list = grouped.getOrPut(key) { mutableListOf() }
                list.add(
                    sortKey to IndicatorTrendPoint(
                        recordId = record.id,
                        dateLabel = record.recordDate.ifBlank { "Lần ${list.size + 1}" },
                        timestamp = record.createdAt,
                        value = num,
                        rawValue = indicator.value,
                        unit = indicator.unit,
                        status = indicator.status,
                        referenceRange = indicator.referenceRange,
                        facilityName = record.facilityName,
                        plainExplanation = indicator.plainExplanation,
                        dietAndLifestyleAdvice = indicator.dietAndLifestyleAdvice
                    )
                )
            }
        }

        return grouped.entries
            .map { (name, timedPoints) ->
                val sortedPoints = timedPoints
                    .sortedWith(compareBy<Pair<Long, IndicatorTrendPoint>>({ it.first }, { it.second.timestamp }))
                    .map { it.second }
                val latest = sortedPoints.last()
                val bestRef = sortedPoints.lastOrNull { it.referenceRange.isNotBlank() }?.referenceRange.orEmpty()
                val bestExplain = sortedPoints.lastOrNull { it.plainExplanation.isNotBlank() }?.plainExplanation.orEmpty()
                val bestAdvice = sortedPoints.lastOrNull { it.dietAndLifestyleAdvice.isNotBlank() }?.dietAndLifestyleAdvice.orEmpty()
                IndicatorTrendSeries(
                    indicatorName = name,
                    unit = latest.unit.ifBlank { sortedPoints.lastOrNull { it.unit.isNotBlank() }?.unit.orEmpty() },
                    points = sortedPoints,
                    category = classifyCategory(name),
                    referenceRange = bestRef,
                    latestExplanation = bestExplain,
                    latestAdvice = bestAdvice
                )
            }
            .sortedWith(
                compareByDescending<IndicatorTrendSeries> { it.points.size >= 2 }
                    .thenByDescending { it.isAbnormal }
                    .thenByDescending { it.points.size }
                    .thenBy { it.category.sortOrder }
                    .thenBy { it.indicatorName.lowercase() }
            )
    }
}
