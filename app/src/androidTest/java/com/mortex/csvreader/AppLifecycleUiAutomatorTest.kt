package com.mortex.csvreader

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.testing.CsvServerRule
import com.mortex.csvreader.testing.TestCsvFiles
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class AppLifecycleUiAutomatorTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val serverRule = CsvServerRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)

    @Before
    fun setUp() {
        serverRule.enqueueCsv(TestCsvFiles.issues)
    }

    @After
    fun tearDown() {
        instrumentation.runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            Stage.entries.flatMap(monitor::getActivitiesInStage).forEach { it.finish() }
        }
    }

    @Test
    fun opensFromTheHomeScreenAndShowsTheDownloadedRows() {
        device.pressHome()

        launchFromLauncher(clearTask = true)

        listOf("Theo", "Fiona", "Petra").forEach { assertThat(waitForText(it)).isTrue() }
    }

    @Test
    fun keepsTheRowsWithoutDownloadingAgainAfterRotation() {
        launchFromLauncher(clearTask = true)
        assertThat(waitForText("Theo")).isTrue()
        val autoRotate = device.executeShellCommand("settings get system accelerometer_rotation").trim()

        try {
            device.setOrientationLandscape()
            assertThat(device.isNaturalOrientation).isFalse()

            assertThat(waitForText("Theo")).isTrue()
            assertThat(serverRule.requestCount).isEqualTo(1)
        } finally {
            device.setOrientationNatural()
            device.unfreezeRotation()
            device.executeShellCommand("settings put system accelerometer_rotation $autoRotate")
        }
    }

    @Test
    fun keepsTheRowsWithoutDownloadingAgainWhenReturningFromBackground() {
        launchFromLauncher(clearTask = true)
        assertThat(waitForText("Theo")).isTrue()

        device.pressHome()
        assertThat(device.wait(Until.gone(By.pkg(context.packageName).depth(0)), TIMEOUT_MILLIS)).isTrue()
        launchFromLauncher(clearTask = false)

        assertThat(waitForText("Theo")).isTrue()
        assertThat(serverRule.requestCount).isEqualTo(1)
    }

    private fun launchFromLauncher(clearTask: Boolean) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (clearTask) intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        device.wait(Until.hasObject(By.pkg(context.packageName).depth(0)), TIMEOUT_MILLIS)
    }

    private fun waitForText(text: String): Boolean = device.wait(Until.hasObject(By.textContains(text)), TIMEOUT_MILLIS)

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
