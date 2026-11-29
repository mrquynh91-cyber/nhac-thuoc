package com.medlens.ai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatientProfileAutoMergeTest {

    private val babySlipInfo = ExtractedPatientInfo(
        fullName = "Đinh Nhật An",
        dateOfBirth = "09/08/2025",
        gender = "Nữ",
        heightCm = "84",
        weightKg = "8.4",
        diagnosedConditions = "Bệnh tay chân miệng độ 1 ngày 2 - B08.4-1; Suy dinh dưỡng gầy còm mức độ nặng",
        drugAllergies = "Không",
        emergencyContact = "Lê Phước Thọ - 0344123572"
    )

    @Test
    fun updatesExistingMatchingProfileInPlace_overwritingYearOnlyDobAndMissingFields() {
        val conBong = FamilyProfile(
            id = "custom_bong",
            name = "con Bông",
            fullName = "Đinh Nhật An",
            relationship = "Con",
            dateOfBirth = "2025",
            birthYear = "2025",
            gender = ""
        )
        val profiles = FamilyProfile.defaultProfiles() + conBong

        val res = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = profiles,
            currentProfile = conBong,
            existingRecords = emptyList(),
            info = babySlipInfo
        )

        assertFalse(res.createdNewProfile)
        assertEquals("custom_bong", res.targetProfile.id)
        assertEquals("con Bông", res.targetProfile.name)
        assertEquals("Đinh Nhật An", res.targetProfile.fullName)
        assertEquals("09/08/2025", res.targetProfile.dateOfBirth)
        assertEquals("2025", res.targetProfile.birthYear)
        assertEquals("Nữ", res.targetProfile.gender)
        assertEquals("84", res.targetProfile.heightCm)
        assertEquals("8.4", res.targetProfile.weightKg)
        assertEquals("Lê Phước Thọ - 0344123572", res.targetProfile.emergencyContact)
        assertTrue(res.targetProfile.chronicConditions.contains("tay chân miệng"))
        assertEquals("", res.targetProfile.drugAllergies)
    }

    @Test
    fun prioritizesCurrentProfileOverEarlierDefaultProfileWithSameName() {
        val staleDefaultCon = FamilyProfile(
            id = FamilyProfile.DEFAULT_CHILD_ID,
            name = "Con",
            fullName = "Đinh Nhật An",
            relationship = "Con"
        )
        val conBong = FamilyProfile(
            id = "custom_bong",
            name = "con Bông",
            fullName = "Đinh Nhật An",
            relationship = "Con",
            dateOfBirth = "2025",
            birthYear = "2025"
        )
        val profiles = listOf(
            FamilyProfile(id = FamilyProfile.DEFAULT_SELF_ID, name = "Tôi", relationship = "Bản thân"),
            staleDefaultCon,
            conBong
        )

        // Even if scanning while on con Bông
        val resFromBong = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = profiles,
            currentProfile = conBong,
            existingRecords = emptyList(),
            info = babySlipInfo
        )
        assertEquals("custom_bong", resFromBong.targetProfile.id)
        assertEquals("09/08/2025", resFromBong.targetProfile.dateOfBirth)
        assertEquals("Nữ", resFromBong.targetProfile.gender)

        // Even if scanning while on Tôi, custom profile con Bông beats stale default Con
        val resFromSelf = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = profiles,
            currentProfile = profiles.first(),
            existingRecords = emptyList(),
            info = babySlipInfo
        )
        assertEquals("custom_bong", resFromSelf.targetProfile.id)
        assertEquals("09/08/2025", resFromSelf.targetProfile.dateOfBirth)
    }

    @Test
    fun accentInsensitiveMatchingMatchesAllCapsHospitalPrintout() {
        val conBong = FamilyProfile(
            id = "custom_bong",
            name = "con Bông",
            fullName = "Đinh Nhật An",
            relationship = "Con"
        )
        val accentlessInfo = babySlipInfo.copy(fullName = "DINH NHAT AN")

        val res = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = listOf(conBong),
            currentProfile = conBong,
            existingRecords = emptyList(),
            info = accentlessInfo
        )
        assertFalse(res.createdNewProfile)
        assertEquals("custom_bong", res.targetProfile.id)
        // Keeps accented fullName instead of downgrading to accentless
        assertEquals("Đinh Nhật An", res.targetProfile.fullName)
    }

    @Test
    fun surnameProfileNeverFalselyMatchesChildWithSameSurname() {
        val dad = FamilyProfile(
            id = FamilyProfile.DEFAULT_SELF_ID,
            name = "Đinh",
            fullName = "Đinh Văn Quỳnh",
            relationship = "Bản thân",
            birthYear = "1991",
            gender = "Nam"
        )
        assertFalse(dad.matchesPersonName("Đinh Nhật An"))

        val res = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = listOf(dad),
            currentProfile = dad,
            existingRecords = emptyList(),
            info = babySlipInfo
        )

        assertTrue(res.createdNewProfile)
        assertNotEquals(dad.id, res.targetProfile.id)
        assertEquals("Đinh Nhật An", res.targetProfile.name)
        assertEquals("Đinh Nhật An", res.targetProfile.fullName)
        assertEquals("09/08/2025", res.targetProfile.dateOfBirth)
        assertEquals("Nữ", res.targetProfile.gender)
        assertEquals("Con", res.targetProfile.relationship)
    }

    @Test
    fun adoptsUnnamedActiveProfileWhenBirthYearMatches() {
        val unnamedBong = FamilyProfile(
            id = "custom_bong",
            name = "con Bông",
            fullName = "",
            relationship = "Con",
            dateOfBirth = "2025",
            birthYear = "2025"
        )

        val res = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = listOf(unnamedBong),
            currentProfile = unnamedBong,
            existingRecords = emptyList(),
            info = babySlipInfo
        )

        assertFalse(res.createdNewProfile)
        assertEquals("custom_bong", res.targetProfile.id)
        assertEquals("con Bông", res.targetProfile.name)
        assertEquals("Đinh Nhật An", res.targetProfile.fullName)
        assertEquals("09/08/2025", res.targetProfile.dateOfBirth)
        assertEquals("Nữ", res.targetProfile.gender)
        assertEquals("84", res.targetProfile.heightCm)
        assertEquals("8.4", res.targetProfile.weightKg)
    }

    @Test
    fun autoCreatesNewPersonWhenNotPresentInAnyProfile() {
        val self = FamilyProfile(
            id = FamilyProfile.DEFAULT_SELF_ID,
            name = "Tôi",
            fullName = "Lê Phước Thọ",
            relationship = "Bản thân",
            birthYear = "1991",
            gender = "Nam"
        )
        val mom = FamilyProfile(
            id = "custom_mom",
            name = "Mẹ Dâu",
            fullName = "Nguyễn Thị Dâu",
            relationship = "Vợ",
            birthYear = "1993",
            gender = "Nữ"
        )

        val res = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = listOf(self, mom),
            currentProfile = self,
            existingRecords = emptyList(),
            info = babySlipInfo
        )

        assertTrue(res.createdNewProfile)
        assertEquals("Đinh Nhật An", res.targetProfile.name)
        assertEquals("Đinh Nhật An", res.targetProfile.fullName)
        assertEquals("09/08/2025", res.targetProfile.dateOfBirth)
        assertEquals("Nữ", res.targetProfile.gender)
        assertEquals("84", res.targetProfile.heightCm)
        assertEquals("8.4", res.targetProfile.weightKg)
    }

    @Test
    fun overwritesOldVitalsAndDobWithNewerScannedValues() {
        val existing = FamilyProfile(
            id = "custom_bong",
            name = "con Bông",
            fullName = "Đinh Nhật An",
            dateOfBirth = "01/01/2025",
            birthYear = "2025",
            gender = "Nam",
            heightCm = "78",
            weightKg = "7.5",
            emergencyContact = "0900000000"
        )

        val (merged, updated) = existing.mergeExtractedPatientInfo(babySlipInfo)

        assertEquals("09/08/2025", merged.dateOfBirth)
        assertEquals("Nữ", merged.gender)
        assertEquals("84", merged.heightCm)
        assertEquals("8.4", merged.weightKg)
        assertEquals("Lê Phước Thọ - 0344123572", merged.emergencyContact)
        assertTrue(updated.contains("Ngày sinh"))
        assertTrue(updated.contains("Giới tính"))
        assertTrue(updated.contains("Chiều cao"))
        assertTrue(updated.contains("Cân nặng"))
        assertTrue(updated.contains("Người thân/SĐT"))
    }

    @Test
    fun startupBackfillUpdatesExistingConBongFromPreviouslyScannedRecord() {
        val conBong = FamilyProfile(
            id = "custom_bong",
            name = "con Bông",
            fullName = "Đinh Nhật An",
            relationship = "Con",
            dateOfBirth = "2025",
            birthYear = "2025",
            gender = ""
        )
        val oldRecordOnWrongProfile = MedicalRecord(
            id = "rec_1",
            profileId = FamilyProfile.DEFAULT_SELF_ID,
            documentType = DocumentType.PRESCRIPTION,
            title = "Đơn thuốc điều trị Bệnh tay chân miệng",
            extractedPatientInfo = babySlipInfo
        )
        val result = FamilyProfile.backfillProfilesFromRecords(
            profiles = FamilyProfile.defaultProfiles() + conBong,
            records = listOf(oldRecordOnWrongProfile),
            overwriteExisting = false
        )

        assertTrue(result.hasChanges)
        assertEquals(1, result.updatedProfilesCount)
        assertEquals(0, result.createdProfilesCount)
        assertEquals(1, result.reassignedRecordsCount)

        val updatedBong = result.profiles.first { it.id == "custom_bong" }
        assertEquals("09/08/2025", updatedBong.dateOfBirth)
        assertEquals("Nữ", updatedBong.gender)
        assertEquals("84", updatedBong.heightCm)
        assertEquals("8.4", updatedBong.weightKg)
        assertEquals("Lê Phước Thọ - 0344123572", updatedBong.emergencyContact)
        assertEquals("custom_bong", result.records.first().profileId)
    }

    @Test
    fun startupBackfillAutoCreatesMissingPersonFromExistingScannedRecord() {
        val self = FamilyProfile(
            id = FamilyProfile.DEFAULT_SELF_ID,
            name = "Tôi",
            fullName = "Lê Phước Thọ",
            relationship = "Bản thân",
            birthYear = "1991",
            gender = "Nam"
        )
        val rec = MedicalRecord(
            id = "rec_2",
            profileId = self.id,
            documentType = DocumentType.PRESCRIPTION,
            title = "Đơn thuốc bé An",
            extractedPatientInfo = babySlipInfo
        )
        val result = FamilyProfile.backfillProfilesFromRecords(
            profiles = listOf(self),
            records = listOf(rec),
            overwriteExisting = false
        )

        assertTrue(result.hasChanges)
        assertEquals(1, result.createdProfilesCount)
        val created = result.profiles.first { it.fullName == "Đinh Nhật An" }
        assertEquals("Đinh Nhật An", created.name)
        assertEquals("09/08/2025", created.dateOfBirth)
        assertEquals("Nữ", created.gender)
        assertEquals("84", created.heightCm)
        assertEquals("8.4", created.weightKg)
        assertEquals(created.id, result.records.first().profileId)
    }

    @Test
    fun momAndDadTabsNeverStealUnrelatedPersonData() {
        val defaults = FamilyProfile.defaultProfiles()
        val mom = defaults.first { it.id == FamilyProfile.DEFAULT_MOM_ID }
        val dad = defaults.first { it.id == FamilyProfile.DEFAULT_DAD_ID }

        // Scanning a 1-year-old baby while on Mẹ tab MUST NOT overwrite Mẹ -> must auto-create baby profile
        val resBabyOnMom = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = defaults,
            currentProfile = mom,
            existingRecords = emptyList(),
            info = babySlipInfo
        )
        assertTrue(resBabyOnMom.createdNewProfile)
        assertNotEquals(mom.id, resBabyOnMom.targetProfile.id)
        assertEquals("Đinh Nhật An", resBabyOnMom.targetProfile.fullName)

        // Scanning a male adult while on Mẹ tab MUST NOT overwrite Mẹ
        val maleAdultInfo = ExtractedPatientInfo(
            fullName = "Nguyễn Văn Hùng",
            dateOfBirth = "10/05/1990",
            gender = "Nam"
        )
        val resMaleOnMom = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = defaults,
            currentProfile = mom,
            existingRecords = emptyList(),
            info = maleAdultInfo
        )
        assertTrue(resMaleOnMom.createdNewProfile)
        assertNotEquals(mom.id, resMaleOnMom.targetProfile.id)

        // Scanning a female adult while on Bố tab MUST NOT overwrite Bố
        val femaleAdultInfo = ExtractedPatientInfo(
            fullName = "Trần Thị Lan",
            dateOfBirth = "12/03/1988",
            gender = "Nữ"
        )
        val resFemaleOnDad = FamilyProfile.resolveTargetProfileForScan(
            allProfiles = defaults,
            currentProfile = dad,
            existingRecords = emptyList(),
            info = femaleAdultInfo
        )
        assertTrue(resFemaleOnDad.createdNewProfile)
        assertNotEquals(dad.id, resFemaleOnDad.targetProfile.id)
    }

    @Test
    fun syncSingleProfileOnlyUsesOwnRecordsNeverOtherFamilyMembers() {
        val defaults = FamilyProfile.defaultProfiles()
        val mom = defaults.first { it.id == FamilyProfile.DEFAULT_MOM_ID }
        val self = defaults.first { it.id == FamilyProfile.DEFAULT_SELF_ID }

        val selfRecord = MedicalRecord(
            id = "rec_self",
            profileId = self.id,
            documentType = DocumentType.LAB_RESULT,
            title = "Xét nghiệm gan của Tôi",
            extractedPatientInfo = ExtractedPatientInfo(
                fullName = "Đinh Văn Quỳnh",
                dateOfBirth = "01/01/1991",
                gender = "Nam",
                diagnosedConditions = "Viêm gan B"
            )
        )
        val babyRecord = MedicalRecord(
            id = "rec_baby",
            profileId = "custom_bong",
            documentType = DocumentType.PRESCRIPTION,
            title = "Đơn thuốc bé Bông",
            extractedPatientInfo = babySlipInfo
        )

        // Syncing Mẹ when Mẹ has no records of her own MUST return 0 matched records and leave Mẹ untouched
        val momSync = FamilyProfile.syncSingleProfileFromOwnRecords(
            targetProfile = mom,
            allRecords = listOf(selfRecord, babyRecord),
            overwriteExisting = true
        )
        assertEquals(0, momSync.matchedRecordsCount)
        assertTrue(momSync.updatedFields.isEmpty())
        assertEquals("", momSync.updatedProfile.fullName)
        assertEquals("", momSync.updatedProfile.chronicConditions)
    }
}
