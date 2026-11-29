package com.medlens.ai.data

import kotlinx.serialization.Serializable
import java.text.Normalizer
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

@Serializable
enum class DocumentType(val labelVi: String) {
    LAB_RESULT("Phiếu xét nghiệm"),
    PRESCRIPTION("Đơn thuốc"),
    MIXED("Hồ sơ khám tổng hợp")
}

@Serializable
enum class IndicatorStatus(val labelVi: String, val sortPriority: Int) {
    CRITICAL("Cần khám sớm", 0),
    HIGH("Cao hơn chuẩn", 1),
    LOW("Thấp hơn chuẩn", 1),
    BORDERLINE("Cận ngưỡng", 2),
    NORMAL("Bình thường", 3)
}

@Serializable
enum class MealTiming(val labelVi: String) {
    BEFORE_MEAL("Trước ăn 30 phút"),
    AFTER_MEAL("Sau ăn no"),
    WITH_MEAL("Trong bữa ăn"),
    ANYTIME("Lúc nào cũng được")
}

@Serializable
enum class DaySlot(val labelVi: String, val defaultTime: String) {
    MORNING("Sáng", "07:00"),
    NOON("Trưa", "12:00"),
    AFTERNOON("Chiều", "17:30"),
    EVENING("Tối", "19:30")
}

@Serializable
enum class IntakeStatus(val labelVi: String) {
    TAKEN("Đã uống"),
    SKIPPED("Bỏ qua")
}

@Serializable
data class ExtractedHospitalInfo(
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val website: String = "",
    val department: String = ""
) {
    val hasAnyInfo: Boolean
        get() = name.isNotBlank()
}

@Serializable
data class SavedHospital(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val address: String = "",
    val phone: String = "",
    val website: String = "",
    val departments: List<String> = emptyList(),
    val visitCount: Int = 1,
    val lastVisitDate: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ExtractedPatientInfo(
    val fullName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val heightCm: String = "",
    val weightKg: String = "",
    val bloodPressure: String = "",
    val bloodType: String = "",
    val diagnosedConditions: String = "",
    val drugAllergies: String = "",
    val bhytCardNumber: String = "",
    val emergencyContact: String = ""
) {
    val hasAnyInfo: Boolean
        get() = listOf(
            fullName, dateOfBirth, gender, heightCm, weightKg,
            bloodPressure, bloodType, diagnosedConditions, drugAllergies,
            bhytCardNumber, emergencyContact
        ).any { it.isNotBlank() }
}

@Serializable
data class FamilyProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val fullName: String = "",
    val relationship: String = "Bản thân",
    val birthYear: String = "",
    val dateOfBirth: String = "", // dd/MM/yyyy
    val gender: String = "", // Nam | Nữ | Khác
    val heightCm: String = "", // cm, vd: 168
    val weightKg: String = "", // kg, vd: 65
    val bloodPressure: String = "", // vd: 120/80 mmHg
    val bloodType: String = "",
    val drugAllergies: String = "",
    val chronicConditions: String = "",
    val bhytCardNumber: String = "",
    val emergencyContact: String = "",
    val bhytImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun resolvedBirthDate(): String = dateOfBirth.ifBlank { birthYear }

    fun calculatedAge(today: LocalDate = LocalDate.now()): Int? {
        val raw = dateOfBirth.trim().ifBlank { birthYear.trim() }
        if (raw.isBlank()) return null
        val dmyMatch = Regex("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})$").find(raw)
        if (dmyMatch != null) {
            val day = dmyMatch.groupValues[1].toIntOrNull() ?: return null
            val month = dmyMatch.groupValues[2].toIntOrNull() ?: return null
            val year = dmyMatch.groupValues[3].toIntOrNull() ?: return null
            return runCatching {
                val dob = LocalDate.of(year, month, day)
                ChronoUnit.YEARS.between(dob, today).toInt().takeIf { it in 0..130 }
            }.getOrNull()
        }
        val yearOnly = Regex("(\\d{4})").find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        val age = today.year - yearOnly
        return age.takeIf { it in 0..130 }
    }

    fun calculatedBmi(): Double? {
        val h = heightCm.replace(",", ".").trim().toDoubleOrNull() ?: return null
        val w = weightKg.replace(",", ".").trim().toDoubleOrNull() ?: return null
        if (h < 40.0 || h > 250.0 || w < 2.0 || w > 300.0) return null
        val meters = h / 100.0
        return w / (meters * meters)
    }

    fun bmiCategoryVi(): String? {
        val bmi = calculatedBmi() ?: return null
        return when {
            bmi < 18.5 -> "Thiếu cân"
            bmi < 23.0 -> "Bình thường"
            bmi < 25.0 -> "Thừa cân"
            else -> "Béo phì"
        }
    }

    fun aiContextSummary(): String {
        val parts = mutableListOf<String>()
        parts.add("${name} (${relationship})")
        gender.takeIf { it.isNotBlank() }?.let { parts.add("Giới tính: $it") }
        val age = calculatedAge()
        val dob = resolvedBirthDate()
        when {
            age != null && dob.isNotBlank() -> parts.add("Ngày sinh: $dob ($age tuổi)")
            age != null -> parts.add("$age tuổi")
            dob.isNotBlank() -> parts.add("Sinh: $dob")
        }
        if (heightCm.isNotBlank()) parts.add("Chiều cao: ${heightCm.trim()} cm")
        if (weightKg.isNotBlank()) parts.add("Cân nặng: ${weightKg.trim()} kg")
        calculatedBmi()?.let { bmi ->
            val cat = bmiCategoryVi().orEmpty()
            parts.add("BMI: ${"%.1f".format(bmi)} ($cat)")
        }
        bloodPressure.takeIf { it.isNotBlank() }?.let { parts.add("Huyết áp: $it") }
        bloodType.takeIf { it.isNotBlank() && it != "Chưa cập nhật" }?.let { parts.add("Nhóm máu: $it") }
        parts.add("Dị ứng thuốc/thực phẩm: ${drugAllergies.ifBlank { "chưa ghi nhận" }}")
        parts.add("Bệnh nền: ${chronicConditions.ifBlank { "chưa ghi nhận" }}")
        return parts.joinToString("; ")
    }

    /**
     * Merges patient info extracted from a scanned medical record into this profile.
     * Newer valid scanned values update/overwrite old values (e.g. year-only DOB -> full dd/MM/yyyy,
     * empty/old gender, height, weight, blood pressure, BHYT, emergency contact) while appending
     * unique diagnoses and drug allergies.
     */
    fun mergeExtractedPatientInfo(
        info: ExtractedPatientInfo?,
        overwriteExisting: Boolean = true
    ): Pair<FamilyProfile, List<String>> {
        if (info == null || !info.hasAnyInfo) return this to emptyList()
        val updatedLabels = mutableListOf<String>()
        var next = this

        fun appendUniqueCommaItems(existing: String, incoming: String): String? {
            val cleanIncoming = incoming.trim()
            if (cleanIncoming.isBlank()) return null
            val existingItems = existing.split(",", ";", "\n")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val existingLower = existingItems.map { stripVietnameseAccents(it) }
            val newItems = cleanIncoming.split(",", ";", "\n")
                .map { it.trim() }
                .filter { item ->
                    val norm = stripVietnameseAccents(item)
                    norm.isNotBlank() && existingLower.none { it.contains(norm) || norm.contains(it) }
                }
            if (newItems.isEmpty()) return null
            return (existingItems + newItems).joinToString(", ")
        }

        val cleanFullName = info.fullName.trim().replace(Regex("\\s+"), " ")
        if (cleanFullName.isNotBlank()) {
            val samePersonAccentUpgrade = next.fullName.isNotBlank() &&
                stripVietnameseAccents(next.fullName) == stripVietnameseAccents(cleanFullName) &&
                normalizePersonName(next.fullName) != normalizePersonName(cleanFullName) &&
                hasVietnameseDiacritics(cleanFullName) &&
                !hasVietnameseDiacritics(next.fullName)
            if (next.fullName.isBlank() || samePersonAccentUpgrade) {
                next = next.copy(fullName = cleanFullName)
                updatedLabels.add("Họ tên")
            }
        }

        val rawDob = info.dateOfBirth.trim()
        if (rawDob.isNotBlank()) {
            val fullDateMatch = Regex("(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})").find(rawDob)
            if (fullDateMatch != null) {
                val dd = fullDateMatch.groupValues[1].padStart(2, '0')
                val mm = fullDateMatch.groupValues[2].padStart(2, '0')
                val yyyy = fullDateMatch.groupValues[3]
                val formattedDate = "$dd/$mm/$yyyy"
                val existingHasFullDate = Regex("^\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{4}$")
                    .matches(next.dateOfBirth.trim())
                val shouldApplyDob = (overwriteExisting && (formattedDate != next.dateOfBirth.trim() || yyyy != next.birthYear.trim())) ||
                    (!existingHasFullDate && formattedDate != next.dateOfBirth.trim())
                if (shouldApplyDob) {
                    next = next.copy(
                        dateOfBirth = formattedDate,
                        birthYear = yyyy
                    )
                    updatedLabels.add("Ngày sinh")
                }
            } else {
                val yearOnly = Regex("\\b(19\\d{2}|20\\d{2})\\b").find(rawDob)?.groupValues?.get(1).orEmpty()
                if (yearOnly.isNotBlank() && next.dateOfBirth.isBlank() && yearOnly != next.birthYear.trim()) {
                    next = next.copy(birthYear = yearOnly)
                    updatedLabels.add("Năm sinh")
                }
            }
        }

        val normalizedGender = normalizeGenderValue(info.gender)
        if (normalizedGender.isNotBlank() && (next.gender.isBlank() || (overwriteExisting && normalizedGender != next.gender.trim()))) {
            next = next.copy(gender = normalizedGender)
            updatedLabels.add("Giới tính")
        }

        val cleanHeight = Regex("\\d{2,3}(\\.\\d)?").find(info.heightCm.replace(",", "."))?.value.orEmpty()
        if (cleanHeight.isNotBlank() && (next.heightCm.isBlank() || (overwriteExisting && cleanHeight != next.heightCm.trim()))) {
            val hVal = cleanHeight.toDoubleOrNull()
            if (hVal != null && hVal in 40.0..240.0) {
                next = next.copy(heightCm = cleanHeight)
                updatedLabels.add("Chiều cao")
            }
        }

        val cleanWeight = Regex("\\d{1,3}(\\.\\d{1,2})?").find(info.weightKg.replace(",", "."))?.value.orEmpty()
        if (cleanWeight.isNotBlank() && (next.weightKg.isBlank() || (overwriteExisting && cleanWeight != next.weightKg.trim()))) {
            val wVal = cleanWeight.toDoubleOrNull()
            if (wVal != null && wVal in 1.5..250.0) {
                next = next.copy(weightKg = cleanWeight)
                updatedLabels.add("Cân nặng")
            }
        }

        val cleanBp = info.bloodPressure.trim()
        if (cleanBp.isNotBlank() && cleanBp != "-" && (next.bloodPressure.isBlank() || (overwriteExisting && cleanBp != next.bloodPressure.trim()))) {
            next = next.copy(bloodPressure = cleanBp)
            updatedLabels.add("Huyết áp")
        }

        val cleanBloodType = info.bloodType.trim()
        val isPlaceholderBlood = cleanBloodType.isBlank() ||
            cleanBloodType.equals("chưa cập nhật", ignoreCase = true) ||
            cleanBloodType.equals("không rõ", ignoreCase = true) ||
            cleanBloodType == "-"
        val existingBloodBlank = next.bloodType.isBlank() || next.bloodType.equals("Chưa cập nhật", ignoreCase = true)
        if (!isPlaceholderBlood && (existingBloodBlank || (overwriteExisting && cleanBloodType != next.bloodType.trim()))) {
            next = next.copy(bloodType = cleanBloodType)
            updatedLabels.add("Nhóm máu")
        }

        val cleanBhyt = info.bhytCardNumber.trim()
        val isPlaceholderBhyt = cleanBhyt.isBlank() ||
            cleanBhyt.equals("không", ignoreCase = true) ||
            cleanBhyt.equals("không có", ignoreCase = true) ||
            cleanBhyt == "-"
        if (!isPlaceholderBhyt && (next.bhytCardNumber.isBlank() || (overwriteExisting && cleanBhyt != next.bhytCardNumber.trim()))) {
            next = next.copy(bhytCardNumber = cleanBhyt)
            updatedLabels.add("Số BHYT")
        }

        val cleanEmergency = info.emergencyContact.trim()
        if (cleanEmergency.isNotBlank() && cleanEmergency != "-" && (next.emergencyContact.isBlank() || (overwriteExisting && cleanEmergency != next.emergencyContact.trim()))) {
            next = next.copy(emergencyContact = cleanEmergency)
            updatedLabels.add("Người thân/SĐT")
        }

        appendUniqueCommaItems(next.chronicConditions, info.diagnosedConditions)?.let { merged ->
            next = next.copy(chronicConditions = merged)
            updatedLabels.add("Bệnh nền/Chẩn đoán")
        }

        val rawAllergy = info.drugAllergies.trim()
        val isNoAllergy = rawAllergy.equals("không", ignoreCase = true) ||
            rawAllergy.equals("khong", ignoreCase = true) ||
            rawAllergy.equals("không có", ignoreCase = true) ||
            rawAllergy.equals("chưa ghi nhận", ignoreCase = true) ||
            rawAllergy == "-"
        if (!isNoAllergy) {
            appendUniqueCommaItems(next.drugAllergies, rawAllergy)?.let { merged ->
                next = next.copy(drugAllergies = merged)
                updatedLabels.add("Dị ứng")
            }
        }

        return next to updatedLabels
    }

    /**
     * Exact accent-insensitive full-name matching against [fullName] or [name].
     * Never matches partial family surnames (e.g. "Đinh" will NOT falsely match "Đinh Nhật An").
     */
    fun matchesPersonName(candidateFullName: String): Boolean {
        val target = stripVietnameseAccents(candidateFullName)
        if (target.isBlank()) return false
        val ownFull = stripVietnameseAccents(fullName)
        val ownShort = stripVietnameseAccents(name)
        return (ownFull.isNotBlank() && ownFull == target) ||
            (ownShort.isNotBlank() && ownShort == target)
    }

    fun isEmptyDefaultProfile(): Boolean {
        return fullName.isBlank() &&
            dateOfBirth.isBlank() &&
            birthYear.isBlank() &&
            gender.isBlank() &&
            heightCm.isBlank() &&
            weightKg.isBlank() &&
            bhytCardNumber.isBlank()
    }

    /**
     * Returns true when this profile has not been assigned a [fullName] yet AND the scanned
     * patient's gender/age does not contradict this profile's role (e.g., "Mẹ" will NEVER adopt a
     * male or child patient, "Bố" will NEVER adopt a female or child patient, "Con" will NEVER adopt
     * an adult), AND either:
     * - this profile is completely blank with no existing records, OR
     * - this profile shares the exact same birth year as [info].
     */
    fun canAdoptUnnamedPatient(info: ExtractedPatientInfo, hasExistingRecords: Boolean): Boolean {
        if (fullName.isNotBlank()) return false

        val incomingGender = normalizeGenderValue(info.gender)
        val incomingYear = Regex("\\b(19\\d{2}|20\\d{2})\\b")
            .find(info.dateOfBirth)?.groupValues?.get(1)?.toIntOrNull()
        val incomingAge = incomingYear?.let { (LocalDate.now().year - it).coerceIn(0, 120) }

        val genderConflicts = gender.isNotBlank() &&
            incomingGender.isNotBlank() &&
            !gender.equals(incomingGender, ignoreCase = true)
        if (genderConflicts) return false

        // Enforce strict role/gender/age compatibility so Mẹ / Bố / Con never steal unrelated scans
        val relNorm = stripVietnameseAccents(relationship)
        val isFemaleAdultSlot = id == DEFAULT_MOM_ID || relNorm == "me" || relNorm == "ba" || relNorm == "vo"
        val isMaleAdultSlot = id == DEFAULT_DAD_ID || relNorm == "bo" || relNorm == "ong" || relNorm == "chong"
        val isChildSlot = id == DEFAULT_CHILD_ID || relNorm == "con" || relNorm == "be"

        if (isFemaleAdultSlot && (incomingGender == "Nam" || (incomingAge != null && incomingAge < 18))) {
            return false
        }
        if (isMaleAdultSlot && (incomingGender == "Nữ" || (incomingAge != null && incomingAge < 18))) {
            return false
        }
        if (isChildSlot && (incomingAge != null && incomingAge >= 25)) {
            return false
        }

        if (isEmptyDefaultProfile() && !hasExistingRecords) return true

        val ownYear = Regex("\\b(19\\d{2}|20\\d{2})\\b")
            .find(resolvedBirthDate())?.groupValues?.get(1).orEmpty()
        return ownYear.isNotBlank() && incomingYear != null && ownYear == incomingYear.toString()
    }

    companion object {
        fun normalizePersonName(raw: String): String =
            Normalizer.normalize(raw, Normalizer.Form.NFC)
                .trim()
                .lowercase()
                .replace(Regex("\\s+"), " ")

        fun stripVietnameseAccents(raw: String): String {
            val lowered = normalizePersonName(raw)
                .replace('đ', 'd')
                .replace('Đ', 'd')
            val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
            val stripped = buildString(decomposed.length) {
                for (ch in decomposed) {
                    if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                        append(ch)
                    }
                }
            }
            return stripped
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun hasVietnameseDiacritics(raw: String): Boolean =
            normalizePersonName(raw) != stripVietnameseAccents(raw)

        fun normalizeGenderValue(raw: String): String {
            val g = stripVietnameseAccents(raw)
            return when {
                g == "nam" || g == "male" || g == "m" -> "Nam"
                g == "nu" || g == "female" || g == "f" -> "Nữ"
                else -> ""
            }
        }

        fun isDefaultProfileId(id: String): Boolean =
            id == DEFAULT_SELF_ID || id == DEFAULT_MOM_ID || id == DEFAULT_DAD_ID || id == DEFAULT_CHILD_ID

        data class ScanProfileResolution(
            val targetProfile: FamilyProfile,
            val updatedFields: List<String>,
            val createdNewProfile: Boolean
        )

        /**
         * Resolves which family profile a scanned record belongs to:
         * 1. Prefer [currentProfile] if its fullName/name matches the extracted patient name.
         * 2. Otherwise search all existing profiles (preferring custom user profiles, exact fullName matches,
         *    and most recently updated profiles) and update the matched profile in-place.
         * 3. If no existing profile matches by name, check if [currentProfile] is an unnamed profile
         *    that clearly represents this patient (blank slot or matching birth year).
         * 4. Otherwise auto-create a brand new [FamilyProfile] (same as pressing "+ Thêm người").
         */
        fun resolveTargetProfileForScan(
            allProfiles: List<FamilyProfile>,
            currentProfile: FamilyProfile,
            existingRecords: List<MedicalRecord>,
            info: ExtractedPatientInfo?
        ): ScanProfileResolution {
            if (info == null || !info.hasAnyInfo) {
                return ScanProfileResolution(
                    targetProfile = currentProfile,
                    updatedFields = emptyList(),
                    createdNewProfile = false
                )
            }

            val extractedName = info.fullName.trim().replace(Regex("\\s+"), " ")
            if (extractedName.isBlank()) {
                val (merged, fields) = currentProfile.mergeExtractedPatientInfo(info)
                return ScanProfileResolution(
                    targetProfile = merged,
                    updatedFields = fields,
                    createdNewProfile = false
                )
            }

            // 1. Always prioritize the currently selected profile if its name matches!
            val matchedExisting: FamilyProfile? = if (currentProfile.matchesPersonName(extractedName)) {
                currentProfile
            } else {
                val targetKey = stripVietnameseAccents(extractedName)
                allProfiles
                    .filter { it.matchesPersonName(extractedName) }
                    .sortedWith(
                        compareByDescending<FamilyProfile> { !isDefaultProfileId(it.id) }
                            .thenByDescending { stripVietnameseAccents(it.fullName) == targetKey }
                            .thenByDescending { it.updatedAt }
                    )
                    .firstOrNull()
            }

            if (matchedExisting != null) {
                val (merged, fields) = matchedExisting.mergeExtractedPatientInfo(info)
                return ScanProfileResolution(
                    targetProfile = merged,
                    updatedFields = fields,
                    createdNewProfile = false
                )
            }

            // 2. If active profile has no fullName yet and is empty or shares birth year, adopt directly
            val hasRecordsForCurrent = existingRecords.any { it.profileId == currentProfile.id }
            if (currentProfile.canAdoptUnnamedPatient(info, hasRecordsForCurrent)) {
                val (merged, fields) = currentProfile.mergeExtractedPatientInfo(info)
                return ScanProfileResolution(
                    targetProfile = merged,
                    updatedFields = fields,
                    createdNewProfile = false
                )
            }

            // 3. No matching person exists -> automatically create a new profile!
            val tempProfile = FamilyProfile(
                name = extractedName,
                fullName = extractedName,
                relationship = "Người thân"
            )
            val (merged, fields) = tempProfile.mergeExtractedPatientInfo(info)
            val inferredRel = when {
                (merged.calculatedAge() ?: 99) < 15 -> "Con"
                else -> "Người thân"
            }
            val finalNewProfile = merged.copy(relationship = inferredRel)
            return ScanProfileResolution(
                targetProfile = finalNewProfile,
                updatedFields = (listOf("Họ tên") + fields).distinct(),
                createdNewProfile = true
            )
        }

        data class BackfillProfilesResult(
            val profiles: List<FamilyProfile>,
            val records: List<MedicalRecord>,
            val updatedProfilesCount: Int,
            val createdProfilesCount: Int,
            val reassignedRecordsCount: Int
        ) {
            val hasChanges: Boolean
                get() = updatedProfilesCount > 0 || createdProfilesCount > 0 || reassignedRecordsCount > 0
        }

        /**
         * Synchronizes existing profiles with patient info already extracted in saved [records]
         * (sorted oldest -> newest). When [overwriteExisting] is false (startup / cloud-sync backfill),
         * fills missing fields & upgrades year-only DOB to dd/MM/yyyy without clobbering manual edits.
         * When [overwriteExisting] is true (user-initiated sync button), applies latest scanned values too.
         */
        fun backfillProfilesFromRecords(
            profiles: List<FamilyProfile>,
            records: List<MedicalRecord>,
            overwriteExisting: Boolean = false
        ): BackfillProfilesResult {
            val mutableProfiles = profiles.ifEmpty { defaultProfiles() }.toMutableList()
            val recordMap = records.associateBy { it.id }.toMutableMap()
            val updatedProfileIds = mutableSetOf<String>()
            val createdProfileIds = mutableSetOf<String>()
            var reassignedRecords = 0

            records.sortedBy { it.createdAt }.forEach { rec ->
                val info = rec.extractedPatientInfo ?: return@forEach
                if (!info.hasAnyInfo) return@forEach

                val extractedName = info.fullName.trim().replace(Regex("\\s+"), " ")
                val recordOwner = mutableProfiles.firstOrNull { it.id == rec.profileId } ?: mutableProfiles.first()
                var targetIndex = -1

                if (extractedName.isNotBlank()) {
                    val targetKey = stripVietnameseAccents(extractedName)
                    val matched = if (recordOwner.matchesPersonName(extractedName)) {
                        recordOwner
                    } else {
                        mutableProfiles
                            .filter { it.matchesPersonName(extractedName) }
                            .sortedWith(
                                compareByDescending<FamilyProfile> { !isDefaultProfileId(it.id) }
                                    .thenByDescending { stripVietnameseAccents(it.fullName) == targetKey }
                                    .thenByDescending { it.updatedAt }
                            )
                            .firstOrNull()
                    }
                    if (matched != null) {
                        targetIndex = mutableProfiles.indexOfFirst { it.id == matched.id }
                    } else {
                        val otherNamedRecordsOnOwner = records.any { other ->
                            other.id != rec.id &&
                                other.profileId == recordOwner.id &&
                                !other.extractedPatientInfo?.fullName.isNullOrBlank() &&
                                stripVietnameseAccents(other.extractedPatientInfo?.fullName.orEmpty()) != targetKey
                        }
                        if (!otherNamedRecordsOnOwner &&
                            recordOwner.canAdoptUnnamedPatient(info, hasExistingRecords = false)
                        ) {
                            targetIndex = mutableProfiles.indexOfFirst { it.id == recordOwner.id }
                        } else {
                            val temp = FamilyProfile(
                                name = extractedName,
                                fullName = extractedName,
                                relationship = "Người thân"
                            )
                            val (mergedNew, _) = temp.mergeExtractedPatientInfo(info, overwriteExisting = true)
                            val inferredRel = if ((mergedNew.calculatedAge() ?: 99) < 15) "Con" else "Người thân"
                            val created = mergedNew.copy(
                                relationship = inferredRel,
                                updatedAt = System.currentTimeMillis()
                            )
                            mutableProfiles.add(created)
                            createdProfileIds.add(created.id)
                            targetIndex = mutableProfiles.lastIndex
                        }
                    }
                } else {
                    targetIndex = mutableProfiles.indexOfFirst { it.id == recordOwner.id }
                }

                if (targetIndex >= 0) {
                    val existing = mutableProfiles[targetIndex]
                    val (merged, changedFields) = existing.mergeExtractedPatientInfo(
                        info = info,
                        overwriteExisting = overwriteExisting
                    )
                    if (changedFields.isNotEmpty()) {
                        mutableProfiles[targetIndex] = merged.copy(
                            updatedAt = maxOf(existing.updatedAt + 1L, System.currentTimeMillis())
                        )
                        if (existing.id !in createdProfileIds) {
                            updatedProfileIds.add(existing.id)
                        }
                    }
                    val targetId = mutableProfiles[targetIndex].id
                    if (rec.profileId != targetId) {
                        recordMap[rec.id] = rec.copy(
                            profileId = targetId,
                            updatedAt = maxOf(rec.updatedAt + 1L, System.currentTimeMillis())
                        )
                        reassignedRecords++
                    }
                }
            }

            return BackfillProfilesResult(
                profiles = mutableProfiles,
                records = recordMap.values.sortedByDescending { it.createdAt },
                updatedProfilesCount = updatedProfileIds.size,
                createdProfilesCount = createdProfileIds.size,
                reassignedRecordsCount = reassignedRecords
            )
        }

        data class SingleProfileSyncResult(
            val updatedProfile: FamilyProfile,
            val updatedFields: List<String>,
            val matchedRecordsCount: Int
        )

        /**
         * Strictly syncs ONE specific profile ONLY from medical records that belong to this exact person:
         * - Records whose [MedicalRecord.extractedPatientInfo.fullName] matches [targetProfile], OR
         * - Records owned by [targetProfile.id] that have no conflicting person name.
         * Never pulls data from another family member's records or creates unrelated profiles.
         */
        fun syncSingleProfileFromOwnRecords(
            targetProfile: FamilyProfile,
            allRecords: List<MedicalRecord>,
            overwriteExisting: Boolean = true
        ): SingleProfileSyncResult {
            val ownRecords = allRecords
                .filter { rec ->
                    val info = rec.extractedPatientInfo ?: return@filter false
                    if (!info.hasAnyInfo) return@filter false
                    val extractedName = info.fullName.trim().replace(Regex("\\s+"), " ")
                    when {
                        extractedName.isNotBlank() && targetProfile.matchesPersonName(extractedName) -> true
                        extractedName.isBlank() && rec.profileId == targetProfile.id -> true
                        extractedName.isNotBlank() &&
                            rec.profileId == targetProfile.id &&
                            targetProfile.canAdoptUnnamedPatient(info, hasExistingRecords = false) -> true
                        else -> false
                    }
                }
                .sortedBy { it.createdAt }

            var current = targetProfile
            val changedLabels = linkedSetOf<String>()
            ownRecords.forEach { rec ->
                val (merged, fields) = current.mergeExtractedPatientInfo(
                    info = rec.extractedPatientInfo,
                    overwriteExisting = overwriteExisting
                )
                if (fields.isNotEmpty()) {
                    current = merged
                    changedLabels.addAll(fields)
                }
            }
            return SingleProfileSyncResult(
                updatedProfile = current,
                updatedFields = changedLabels.toList(),
                matchedRecordsCount = ownRecords.size
            )
        }

        const val DEFAULT_SELF_ID = "profile_self"
        const val DEFAULT_MOM_ID = "profile_mom"
        const val DEFAULT_DAD_ID = "profile_dad"
        const val DEFAULT_CHILD_ID = "profile_child"

        fun defaultProfiles(): List<FamilyProfile> = listOf(
            FamilyProfile(
                id = DEFAULT_SELF_ID,
                name = "Tôi",
                relationship = "Bản thân",
                bloodType = "Chưa cập nhật"
            ),
            FamilyProfile(
                id = DEFAULT_MOM_ID,
                name = "Mẹ",
                relationship = "Mẹ",
                bloodType = "Chưa cập nhật"
            ),
            FamilyProfile(
                id = DEFAULT_DAD_ID,
                name = "Bố",
                relationship = "Bố",
                bloodType = "Chưa cập nhật"
            ),
            FamilyProfile(
                id = DEFAULT_CHILD_ID,
                name = "Con",
                relationship = "Con",
                bloodType = "Chưa cập nhật"
            )
        )
    }
}

@Serializable
data class LabIndicator(
    val name: String,
    val value: String,
    val numericValue: Double? = null,
    val unit: String = "",
    val referenceRange: String = "",
    val status: IndicatorStatus = IndicatorStatus.NORMAL,
    val plainExplanation: String = "",
    val dietAndLifestyleAdvice: String = ""
) {
    fun parsedNumericValue(): Double? {
        if (numericValue != null) return numericValue
        val cleaned = value.replace(",", ".").trim()
        return Regex("-?\\d+(\\.\\d+)?").find(cleaned)?.value?.toDoubleOrNull()
    }
}

@Serializable
data class MedicationItem(
    val name: String,
    val activeIngredient: String = "",
    val categoryShort: String = "", // vd: Giảm đau hạ sốt, Kháng sinh, Bảo vệ dạ dày
    val dosage: String = "",
    val frequency: String = "",
    val mealTiming: MealTiming = MealTiming.AFTER_MEAL,
    val daySlots: List<DaySlot> = listOf(DaySlot.MORNING, DaySlot.EVENING),
    val durationDays: Int = 7,
    val totalQuantity: String = "", // vd: 30 viên (1 lọ) — uống 30 ngày là hết lọ
    val purposePlainVietnamese: String = "",
    val sideEffectsWarning: String = "",
    val suggestedReminderTimes: List<String> = listOf("07:00", "19:30")
)

@Serializable
data class RecordChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val imagePath: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class SavedAiChatSession(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String = FamilyProfile.DEFAULT_SELF_ID,
    val title: String,
    val focusedRecordTitle: String = "",
    val messages: List<RecordChatMessage> = emptyList(),
    val savedAt: Long = System.currentTimeMillis()
)

@Serializable
data class MedicalRecord(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String = FamilyProfile.DEFAULT_SELF_ID,
    val title: String,
    val documentType: DocumentType = DocumentType.LAB_RESULT,
    val facilityName: String = "",
    val recordDate: String = "",
    val overallSummary: String = "",
    val summaryBullets: List<String> = emptyList(),
    val labIndicators: List<LabIndicator> = emptyList(),
    val medications: List<MedicationItem> = emptyList(),
    val generalDietAdvice: List<String> = emptyList(),
    val suggestedDoctorQuestions: List<String> = emptyList(),
    val redFlags: List<String> = emptyList(),
    val medicalDisclaimer: String = DEFAULT_MEDICAL_DISCLAIMER,
    val extractedPatientInfo: ExtractedPatientInfo? = null,
    val extractedHospitalInfo: ExtractedHospitalInfo? = null,
    val chatHistory: List<RecordChatMessage> = emptyList(),
    val localImagePath: String? = null,
    val localAttachmentPaths: List<String> = emptyList(),
    val cloudImageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
) {
    companion object {
        const val DEFAULT_MEDICAL_DISCLAIMER =
            "Lưu ý y khoa: Nội dung giải thích do AI tạo ra chỉ mang tính tham khảo giúp bạn dễ hiểu hơn, KHÔNG thay thế chẩn đoán hay chỉ định của bác sĩ và dược sĩ. Tuyệt đối không tự ý ngưng hoặc thay đổi liều thuốc khi chưa hỏi ý kiến bác sĩ."
    }
}

@Serializable
data class MedicationReminder(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String = FamilyProfile.DEFAULT_SELF_ID,
    val medicationName: String,
    val dosage: String,
    val frequency: String = "",
    val mealTiming: MealTiming = MealTiming.AFTER_MEAL,
    val times: List<String> = listOf("07:00", "19:30"),
    val durationDays: Int = 0, // 0 = không giới hạn số ngày
    val totalQuantity: String = "", // vd: 30 viên (1 lọ)
    val startDateKey: String = "", // yyyy-MM-dd
    val notifyTelegram: Boolean = true,
    val courseCompletedNotified: Boolean = false,
    val note: String = "",
    val sourceRecordId: String? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun isCourseExpired(today: LocalDate = LocalDate.now()): Boolean {
        if (durationDays <= 0 || startDateKey.isBlank()) return false
        val start = runCatching { LocalDate.parse(startDateKey) }.getOrNull() ?: return false
        val elapsedDays = ChronoUnit.DAYS.between(start, today)
        return elapsedDays >= durationDays.toLong()
    }

    fun isOnFinalDay(today: LocalDate = LocalDate.now()): Boolean {
        if (durationDays <= 0 || startDateKey.isBlank()) return false
        val start = runCatching { LocalDate.parse(startDateKey) }.getOrNull() ?: return false
        val elapsedDays = ChronoUnit.DAYS.between(start, today)
        return elapsedDays == (durationDays - 1).toLong()
    }

    fun courseProgressSummary(today: LocalDate = LocalDate.now()): String? {
        val qty = totalQuantity.trim()
        if (durationDays <= 0) {
            return qty.takeIf { it.isNotBlank() }?.let { "Quy cách: $it" }
        }
        val start = runCatching {
            if (startDateKey.isNotBlank()) LocalDate.parse(startDateKey) else today
        }.getOrDefault(today)
        val elapsedDays = ChronoUnit.DAYS.between(start, today).toInt().coerceAtLeast(0)
        val currentDay = (elapsedDays + 1).coerceAtMost(durationDays)
        val remaining = (durationDays - elapsedDays).coerceAtLeast(0)
        val qtySuffix = if (qty.isNotBlank()) " • $qty" else ""
        return when {
            courseCompletedNotified || remaining <= 0 -> "🎉 Đã hoàn thành liệu trình $durationDays ngày$qtySuffix"
            remaining <= 3 -> "⚠️ Sắp hết thuốc (còn $remaining/$durationDays ngày)$qtySuffix"
            else -> "Ngày $currentDay/$durationDays (còn $remaining ngày)$qtySuffix"
        }
    }
}

@Serializable
data class MedicationIntakeLog(
    val id: String = UUID.randomUUID().toString(),
    val profileId: String = FamilyProfile.DEFAULT_SELF_ID,
    val reminderId: String,
    val medicationName: String,
    val dateKey: String, // yyyy-MM-dd
    val scheduledTime: String, // HH:mm
    val status: IntakeStatus,
    val loggedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val geminiApiKey: String = "",
    val geminiProxyUrl: String = "",
    val geminiProxyToken: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val githubOtaRepo: String = "",
    val githubOtaToken: String = "",
    val morningTime: String = "07:00",
    val noonTime: String = "12:00",
    val afternoonTime: String = "17:30",
    val eveningTime: String = "19:30",
    val telegramEnabled: Boolean = false,
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val telegramGroupName: String = "",
    val telegramNotifyOnDue: Boolean = true,
    val telegramNotifyOnTaken: Boolean = true,
    val telegramNotifyOnSnoozeOrSkip: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val autoCheckOta: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val activeProfileId: String = FamilyProfile.DEFAULT_SELF_ID
) {
    val hasAiReady: Boolean
        get() = geminiProxyUrl.isNotBlank() || geminiApiKey.isNotBlank()

    val isUsingProxy: Boolean
        get() = geminiApiKey.isBlank() && geminiProxyUrl.isNotBlank()

    val hasTelegramConfigured: Boolean
        get() = telegramBotToken.isNotBlank() && telegramChatId.isNotBlank()

    fun timeForSlot(slot: DaySlot): String = when (slot) {
        DaySlot.MORNING -> morningTime
        DaySlot.NOON -> noonTime
        DaySlot.AFTERNOON -> afternoonTime
        DaySlot.EVENING -> eveningTime
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-4-hydrogen"
        val SUPPORTED_MODELS = listOf(
            "gemini-4-hydrogen",
            "gemini-4-neon",
            "gemini-4-argon",
            "gemini-4-carbon",
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite"
        )
    }
}

@Serializable
data class PatientDietPlan(
    val conditionKey: String = "custom",
    val conditionTitle: String = "",
    val summary: String = "",
    val shouldEat: List<String> = emptyList(),
    val shouldAvoid: List<String> = emptyList(),
    val medicationFoodNotes: List<String> = emptyList(),
    val sampleDayMenu: List<String> = emptyList(),
    val generatedByAi: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class LocalDatabaseSnapshot(
    val profiles: List<FamilyProfile> = emptyList(),
    val records: List<MedicalRecord> = emptyList(),
    val reminders: List<MedicationReminder> = emptyList(),
    val intakeLogs: List<MedicationIntakeLog> = emptyList(),
    val assistantChats: Map<String, List<RecordChatMessage>> = emptyMap(),
    val savedAiChats: List<SavedAiChatSession> = emptyList(),
    val dietPlans: Map<String, PatientDietPlan> = emptyMap(),
    val hospitals: List<SavedHospital> = emptyList(),
    val deletedProfileIds: Map<String, Long> = emptyMap(),
    val deletedRecordIds: Map<String, Long> = emptyMap(),
    val deletedReminderIds: Map<String, Long> = emptyMap()
)

@Serializable
data class BackupBundle(
    val schemaVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0.0",
    val profiles: List<FamilyProfile> = emptyList(),
    val records: List<MedicalRecord> = emptyList(),
    val reminders: List<MedicationReminder> = emptyList(),
    val intakeLogs: List<MedicationIntakeLog> = emptyList(),
    val assistantChats: Map<String, List<RecordChatMessage>> = emptyMap()
)

enum class IndicatorCategory(val labelVi: String, val sortOrder: Int) {
    LIVER("Gan", 0),
    LIPIDS("Mỡ máu", 1),
    GLUCOSE("Đường huyết", 2),
    KIDNEY("Thận & Gout", 3),
    COAGULATION("Đông máu", 4),
    BLOOD("Huyết học", 5),
    THYROID("Tuyến giáp", 6),
    ELECTROLYTE("Điện giải", 7),
    OTHER("Khác", 8)
}

data class ParsedReferenceRange(
    val min: Double? = null,
    val max: Double? = null
) {
    val hasBounds: Boolean get() = min != null || max != null

    fun isInRange(value: Double): Boolean {
        val aboveMin = min == null || value >= min - 1e-6
        val belowMax = max == null || value <= max + 1e-6
        return aboveMin && belowMax
    }
}

data class IndicatorTrendPoint(
    val recordId: String,
    val dateLabel: String,
    val timestamp: Long,
    val value: Double,
    val rawValue: String,
    val unit: String,
    val status: IndicatorStatus,
    val referenceRange: String = "",
    val facilityName: String = "",
    val plainExplanation: String = "",
    val dietAndLifestyleAdvice: String = ""
)

data class IndicatorTrendSeries(
    val indicatorName: String,
    val unit: String,
    val points: List<IndicatorTrendPoint>,
    val category: IndicatorCategory = IndicatorCategory.OTHER,
    val referenceRange: String = "",
    val latestExplanation: String = "",
    val latestAdvice: String = ""
) {
    val latestPoint: IndicatorTrendPoint get() = points.last()
    val previousPoint: IndicatorTrendPoint? get() = if (points.size >= 2) points[points.size - 2] else null
    val isAbnormal: Boolean get() = latestPoint.status != IndicatorStatus.NORMAL
    val hasTrend: Boolean get() = points.size >= 2
    val minPoint: IndicatorTrendPoint get() = points.minBy { it.value }
    val maxPoint: IndicatorTrendPoint get() = points.maxBy { it.value }
    val averageValue: Double get() = points.map { it.value }.average()

    fun parsedRefRange(): ParsedReferenceRange? {
        val raw = referenceRange.ifBlank { latestPoint.referenceRange }
        return TrendAnalyzer.parseReferenceRange(raw)
    }

    fun deltaPercent(): Double? {
        val prev = previousPoint ?: return null
        if (kotlin.math.abs(prev.value) < 1e-9) return null
        return ((latestPoint.value - prev.value) / prev.value) * 100.0
    }

    fun overallDeltaPercent(): Double? {
        if (points.size < 2) return null
        val first = points.first()
        if (kotlin.math.abs(first.value) < 1e-9) return null
        return ((latestPoint.value - first.value) / first.value) * 100.0
    }

    fun compactDeltaBadge(): String? {
        val prev = previousPoint ?: return null
        val diff = latestPoint.value - prev.value
        val pct = deltaPercent()
        return when {
            kotlin.math.abs(diff) <= 0.001 -> "= 0%"
            diff > 0 -> if (pct != null) "↑ +%.1f%%".format(kotlin.math.abs(pct)) else "↑"
            else -> if (pct != null) "↓ -%.1f%%".format(kotlin.math.abs(pct)) else "↓"
        }
    }

    fun referenceComparisonVi(point: IndicatorTrendPoint = latestPoint): String? {
        val ref = TrendAnalyzer.parseReferenceRange(point.referenceRange.ifBlank { referenceRange }) ?: return null
        val unitSuffix = point.unit.ifBlank { unit }.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
        return when {
            ref.max != null && point.value > ref.max + 1e-6 -> {
                val excess = point.value - ref.max
                "Cao hơn ngưỡng trên +${formatCompactNumber(excess)}$unitSuffix"
            }
            ref.min != null && point.value < ref.min - 1e-6 -> {
                val deficit = ref.min - point.value
                "Thấp hơn ngưỡng dưới -${formatCompactNumber(deficit)}$unitSuffix"
            }
            else -> "Nằm trong ngưỡng bình thường"
        }
    }

    fun deltaSummaryVi(): String {
        val prev = previousPoint ?: return "Cần ít nhất 2 lần xét nghiệm để so sánh xu hướng."
        val curr = latestPoint
        val diff = curr.value - prev.value
        val pct = if (prev.value != 0.0) (diff / prev.value) * 100.0 else 0.0
        val direction = when {
            diff > 0.001 -> "tăng"
            diff < -0.001 -> "giảm"
            else -> "giữ nguyên"
        }
        return if (direction == "giữ nguyên") {
            "Giữ nguyên ở mức ${curr.rawValue} ${curr.unit} so với ngày ${prev.dateLabel}."
        } else {
            val formattedPct = "%.1f".format(kotlin.math.abs(pct))
            "Đã $direction từ ${prev.rawValue} → ${curr.rawValue} ${curr.unit} ($formattedPct%) so với ngày ${prev.dateLabel}."
        }
    }

    private fun formatCompactNumber(v: Double): String {
        return if (kotlin.math.abs(v - kotlin.math.round(v)) < 0.01) {
            kotlin.math.round(v).toLong().toString()
        } else {
            "%.2f".format(v).trimEnd('0').trimEnd('.')
        }
    }
}
