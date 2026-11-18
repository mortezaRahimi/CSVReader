package com.mortex.csvreader

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.testing.CsvServerRule
import com.mortex.csvreader.testing.TestCsvFiles
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.After
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class CsvListEndToEndTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val serverRule = CsvServerRule()

    @get:Rule(order = 2)
    val composeRule = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
    }

    @Test
    fun downloadsTheFileAndShowsEveryRowWithConvertedValues() {
        serverRule.enqueueCsv(TestCsvFiles.issues)

        launchApp()

        composeRule.onAllNodesWithText(label("First name")).assertCountEquals(3)
        listOf("Theo", "Fiona", "Petra").forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
        composeRule.onNodeWithText(localizedDate(1978, 1, 2)).assertIsDisplayed()
        assertThat(serverRule.takeRequestPath()).isEqualTo("/issues.csv")
    }

    @Test
    fun showsSemicolonFileWithLineBreakInsideQuotesAndEmptyCells() {
        serverRule.enqueueCsv(TestCsvFiles.SEMICOLON_WITH_LINE_BREAK_AND_EMPTY_CELLS)

        launchApp()

        composeRule.onNodeWithText("first line\nsecond line").assertIsDisplayed()
        composeRule.onNodeWithText("Bram").assertIsDisplayed()
        composeRule.onAllNodesWithText("—", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun showsServerErrorAndLoadsTheFileOnRetry() {
        serverRule.enqueueError(500)
        serverRule.enqueueCsv(TestCsvFiles.issues)

        launchApp()
        composeRule.onNodeWithText(context.getString(R.string.error_server, 500)).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.retry)).performClick()

        composeRule.onNodeWithText("Theo").assertIsDisplayed()
        assertThat(serverRule.requestCount).isEqualTo(2)
    }

    @Test
    fun showsTheLineOfAMalformedFile() {
        serverRule.enqueueCsv(TestCsvFiles.MALFORMED)

        launchApp()

        composeRule.onNodeWithText(context.getString(R.string.error_malformed_file, 3)).assertIsDisplayed()
    }

    private fun launchApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun label(name: String) = context.getString(R.string.field_label, name)

    private fun localizedDate(year: Int, month: Int, day: Int): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(Locale.getDefault())
            .format(LocalDate.of(year, month, day))
}
