package com.mortex.csvreader.ui.csvlist

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mortex.csvreader.R
import com.mortex.csvreader.ui.theme.CsvReaderTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CsvListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun showsProgressIndicatorWhileLoading() {
        setScreen(CsvListUiState.Loading)

        composeRule.onNodeWithTag(CsvListTestTags.LOADING).assertIsDisplayed()
    }

    @Test
    fun showsMessageForEmptyFile() {
        setScreen(CsvListUiState.Empty)

        composeRule.onNodeWithText(context.getString(R.string.empty_file)).assertIsDisplayed()
    }

    @Test
    fun showsErrorMessageWithItsArgument() {
        setScreen(CsvListUiState.Error(R.string.error_server, listOf(503)))

        composeRule.onNodeWithText(context.getString(R.string.error_server, 503)).assertIsDisplayed()
    }

    @Test
    fun retryButtonInvokesCallback() {
        var retryCount = 0
        setScreen(CsvListUiState.Error(R.string.error_network), onRetry = { retryCount++ })

        composeRule.onNodeWithText(context.getString(R.string.retry)).performClick()

        assertEquals(1, retryCount)
    }

    @Test
    fun showsLabelledFieldsOfEachItem() {
        setScreen(CsvListUiState.Content(listOf(theo, fiona)))

        composeRule.onNodeWithText("Theo").assertIsDisplayed()
        composeRule.onNodeWithText("Fiona").assertIsDisplayed()
        composeRule.onAllNodesWithText("First name:").assertCountEquals(2)
        composeRule.onAllNodesWithText("Sur name:").assertCountEquals(2)
        composeRule.onNodeWithText("Jansen").assertIsDisplayed()
        composeRule.onNodeWithText("Jan 2, 1978").assertIsDisplayed()
        composeRule.onAllNodesWithTag(CsvListTestTags.AVATAR, useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun showsSkippedRowsNoticeAboveTheItems() {
        setScreen(CsvListUiState.Content(listOf(theo), skippedRows = SkippedRowsUi(count = 2, lines = "3, 14")))

        val notice = context.resources.getQuantityString(R.plurals.skipped_rows, 2, 2, "3, 14")
        composeRule.onNodeWithText(notice).assertIsDisplayed()
        composeRule.onNodeWithText("Theo").assertIsDisplayed()
    }

    @Test
    fun hidesSkippedRowsNoticeWhenNoRowsWereSkipped() {
        setScreen(CsvListUiState.Content(listOf(theo)))

        composeRule.onNodeWithTag(CsvListTestTags.SKIPPED_ROWS).assertDoesNotExist()
    }

    @Test
    fun keepsEmptyAvatarWhenImageFailsToLoad() {
        setScreen(CsvListUiState.Content(listOf(theo.copy(imageUrl = "https://unreachable.invalid/avatar.png"))))

        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CsvListTestTags.EMPTY_AVATAR, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun scrollsToTheLastItemOfALongList() {
        val items = List(100) { index ->
            CsvItemUi(id = index, imageUrl = null, fields = listOf(CsvFieldUi(label = "Name", value = "Person $index")))
        }
        setScreen(CsvListUiState.Content(items))

        composeRule.onNodeWithTag(CsvListTestTags.LIST).performScrollToNode(hasText("Person 99"))

        composeRule.onNodeWithText("Person 99").assertIsDisplayed()
    }

    private fun setScreen(state: CsvListUiState, onRetry: () -> Unit = {}) {
        composeRule.setContent {
            CsvReaderTheme {
                CsvListScreen(state = state, onRetry = onRetry)
            }
        }
    }

    private companion object {
        val theo = CsvItemUi(
            id = 0,
            imageUrl = "https://api.multiavatar.com/2cdf5db9b4dee297b7.png",
            fields = listOf(
                CsvFieldUi(label = "First name", value = "Theo"),
                CsvFieldUi(label = "Sur name", value = "Jansen"),
                CsvFieldUi(label = "Date of birth", value = "Jan 2, 1978")
            )
        )
        val fiona = CsvItemUi(
            id = 1,
            imageUrl = null,
            fields = listOf(
                CsvFieldUi(label = "First name", value = "Fiona"),
                CsvFieldUi(label = "Sur name", value = "de Vries")
            )
        )
    }
}
