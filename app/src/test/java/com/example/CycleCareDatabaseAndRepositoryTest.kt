package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.CycleCareDatabase
import com.example.data.repository.CycleCareRepository
import com.example.data.repository.OperationResult
import com.example.domain.model.AppetiteLevel
import com.example.domain.model.FlowIntensity
import com.example.domain.model.SymptomIntensity
import com.example.domain.model.SymptomType
import com.example.security.KeystoreCryptoManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CycleCareDatabaseAndRepositoryTest {

    private lateinit var database: CycleCareDatabase
    private lateinit var repository: CycleCareRepository
    private val cryptoManager = KeystoreCryptoManager()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, CycleCareDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CycleCareRepository(database, cryptoManager)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `insert update and delete period persists and decrypts notes`() = runTest {
        val today = LocalDate.of(2026, 6, 15)
        val insertRes = repository.addPeriod(
            startDate = LocalDate.of(2026, 6, 1),
            endDate = LocalDate.of(2026, 6, 5),
            flowIntensity = FlowIntensity.MEDIUM,
            notes = "Mild fatigue on day 1",
            today = today
        )
        assertTrue(insertRes is OperationResult.Success)
        val id = (insertRes as OperationResult.Success).data

        // Raw DAO stores encrypted note
        val rawStored = database.periodDao().getPeriodById(id)!!
        assertTrue(cryptoManager.isEncrypted(rawStored.notes))

        // Repository flow returns decrypted note
        val periods = repository.periodsFlow.first()
        assertEquals(1, periods.size)
        assertEquals("Mild fatigue on day 1", periods.first().notes)

        // Update period
        val updateRes = repository.updatePeriod(
            periods.first().copy(flowIntensity = FlowIntensity.HEAVY, notes = "Updated note"),
            today = today
        )
        assertTrue(updateRes is OperationResult.Success)
        val updated = repository.periodsFlow.first().first()
        assertEquals(FlowIntensity.HEAVY, updated.flowIntensity)
        assertEquals("Updated note", updated.notes)

        // Delete period
        repository.deletePeriod(id)
        assertEquals(0, repository.periodsFlow.first().size)
    }

    @Test
    fun `overlapping and invalid period dates are rejected`() = runTest {
        val today = LocalDate.of(2026, 6, 15)
        repository.addPeriod(
            startDate = LocalDate.of(2026, 6, 1),
            endDate = LocalDate.of(2026, 6, 5),
            flowIntensity = FlowIntensity.MEDIUM,
            notes = "",
            today = today
        )

        // Overlap
        val overlap = repository.addPeriod(
            startDate = LocalDate.of(2026, 6, 3),
            endDate = LocalDate.of(2026, 6, 7),
            flowIntensity = FlowIntensity.LIGHT,
            notes = "",
            today = today
        )
        assertTrue(overlap is OperationResult.Error)

        // End before start
        val reversed = repository.addPeriod(
            startDate = LocalDate.of(2026, 5, 10),
            endDate = LocalDate.of(2026, 5, 8),
            flowIntensity = FlowIntensity.LIGHT,
            notes = "",
            today = today
        )
        assertTrue(reversed is OperationResult.Error)

        // Future date
        val future = repository.addPeriod(
            startDate = LocalDate.of(2026, 6, 20),
            endDate = null,
            flowIntensity = FlowIntensity.LIGHT,
            notes = "",
            today = today
        )
        assertTrue(future is OperationResult.Error)
    }

    @Test
    fun `symptoms and daily wellness support upsert export import and wipe`() = runTest {
        val date = LocalDate.of(2026, 6, 2)
        repository.addPeriod(
            startDate = LocalDate.of(2026, 6, 1),
            endDate = LocalDate.of(2026, 6, 5),
            flowIntensity = FlowIntensity.MEDIUM,
            notes = "Cycle start",
            today = LocalDate.of(2026, 6, 15)
        )
        repository.upsertSymptom(date, SymptomType.CRAMPS, SymptomIntensity.MODERATE)
        repository.upsertSymptom(date, SymptomType.CRAMPS, SymptomIntensity.SEVERE) // replaces same date+type
        repository.upsertSymptom(date, SymptomType.CALM, SymptomIntensity.MILD)
        repository.upsertDailyWellness(
            date = date,
            sleepQuality = 4,
            energyLevel = 3,
            appetite = AppetiteLevel.NORMAL,
            flowIntensity = FlowIntensity.MEDIUM,
            notes = "Rested well"
        )

        val symptoms = repository.symptomsFlow.first()
        assertEquals(2, symptoms.size)
        assertEquals(
            SymptomIntensity.SEVERE,
            symptoms.first { it.symptomType == SymptomType.CRAMPS }.symptomIntensity
        )

        val csv = repository.exportAsCsv()
        assertTrue(csv.contains("PERIOD"))
        assertTrue(csv.contains("SYMPTOM"))
        assertTrue(csv.contains("DAILY_WELLNESS"))

        val json = repository.exportAsJson()
        assertTrue(json.contains("Rested well"))

        // Delete all records and verify empty
        repository.deleteAllHealthRecords()
        assertEquals(0, repository.periodsFlow.first().size)
        assertEquals(0, repository.symptomsFlow.first().size)
        assertEquals(0, repository.dailyWellnessFlow.first().size)

        // Restore from JSON
        val importRes = repository.importFromJson(json)
        assertTrue(importRes is OperationResult.Success)
        assertEquals(1, repository.periodsFlow.first().size)
        assertEquals(2, repository.symptomsFlow.first().size)
        assertEquals(1, repository.dailyWellnessFlow.first().size)
    }
}
