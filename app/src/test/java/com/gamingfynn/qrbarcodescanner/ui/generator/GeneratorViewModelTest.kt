package com.gamingfynn.qrbarcodescanner.ui.generator

import android.graphics.Bitmap
import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import com.gamingfynn.qrbarcodescanner.util.QrCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GeneratorViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun generationResultUpdateDoesNotTriggerAnotherGeneration() = runTest(dispatcher) {
        var generationCalls = 0
        val viewModel = GeneratorViewModel(
            object : QrCodeGenerator {
                override suspend fun generate(qrType: QrType): Bitmap? {
                    generationCalls++
                    return null
                }
            }
        )

        viewModel.onTextChanged("hello")
        advanceTimeBy(401)
        runCurrent()

        assertEquals(1, generationCalls)
        assertNotNull(viewModel.uiState.value.generationError)
        assertNull(viewModel.uiState.value.qrBitmap)

        advanceUntilIdle()
        assertEquals(1, generationCalls)
    }

    @Test
    fun rapidInputChangesGenerateOnlyLatestContentOnce() = runTest(dispatcher) {
        val generated = mutableListOf<QrType>()
        val viewModel = GeneratorViewModel(
            object : QrCodeGenerator {
                override suspend fun generate(qrType: QrType): Bitmap? {
                    generated += qrType
                    return null
                }
            }
        )

        viewModel.onTextChanged("a")
        advanceTimeBy(200)
        viewModel.onTextChanged("ab")
        advanceTimeBy(200)
        viewModel.onTextChanged("abc")
        advanceTimeBy(401)
        runCurrent()

        assertEquals(listOf<QrType>(QrType.Text("abc")), generated)
    }

    @Test
    fun newInputAfterGenerationTriggersANewGeneration() = runTest(dispatcher) {
        var generationCalls = 0
        val viewModel = GeneratorViewModel(
            object : QrCodeGenerator {
                override suspend fun generate(qrType: QrType): Bitmap? {
                    generationCalls++
                    return null
                }
            }
        )

        viewModel.onTextChanged("first")
        advanceTimeBy(401)
        runCurrent()
        assertEquals(1, generationCalls)

        viewModel.onTextChanged("second")
        advanceTimeBy(401)
        runCurrent()
        assertEquals(2, generationCalls)
    }

    @Test
    fun invalidUrlShowsErrorAndDoesNotGenerate() = runTest(dispatcher) {
        var generationCalls = 0
        val viewModel = GeneratorViewModel(
            object : QrCodeGenerator {
                override suspend fun generate(qrType: QrType): Bitmap? {
                    generationCalls++
                    return null
                }
            }
        )

        viewModel.onTypeChanged(QrTypeEnum.URL)
        viewModel.onTextChanged("not a url")
        advanceUntilIdle()

        assertEquals(0, generationCalls)
        assertNotNull(viewModel.uiState.value.errors["url"])
        assertNull(viewModel.uiState.value.qrBitmap)
    }

    @Test
    fun wifiEncryptionChangeRequestsNewGeneration() = runTest(dispatcher) {
        val generated = mutableListOf<QrType>()
        val viewModel = GeneratorViewModel(
            object : QrCodeGenerator {
                override suspend fun generate(qrType: QrType): Bitmap? {
                    generated += qrType
                    return null
                }
            }
        )

        viewModel.onTypeChanged(QrTypeEnum.WIFI)
        viewModel.onWifiSsidChanged("Home")
        viewModel.onWifiPasswordChanged("secret")
        advanceTimeBy(401)
        runCurrent()

        viewModel.onWifiEncryptionChanged(WIFI_ENCRYPTION_OPEN)
        advanceTimeBy(401)
        runCurrent()

        assertEquals(2, generated.size)
        assertEquals(QrType.Wifi("Home", "secret", WIFI_ENCRYPTION_OPEN), generated.last())
    }
}
