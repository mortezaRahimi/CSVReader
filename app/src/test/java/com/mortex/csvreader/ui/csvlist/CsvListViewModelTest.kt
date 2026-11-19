package com.mortex.csvreader.ui.csvlist

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.R
import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.CsvTypeConverter
import com.mortex.csvreader.domain.LoadCsvTableUseCase
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import com.mortex.csvreader.testing.MainDispatcherRule
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CsvListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = ControllableCsvRepository()

    @Test
    fun `starts loading as soon as it is created`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertThat(awaitItem()).isEqualTo(CsvListUiState.Loading)
            repository.complete(LoadResult.Success(SAMPLE))
            assertThat(awaitItem()).isInstanceOf(CsvListUiState.Content::class.java)
        }
        assertThat(repository.loadCount).isEqualTo(1)
    }

    @Test
    fun `shows the converted rows as items`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        repository.complete(LoadResult.Success(SAMPLE))
        advanceUntilIdle()

        val content = viewModel.uiState.value as CsvListUiState.Content
        assertThat(content.items.map { it.fields.first().value }).containsExactly("Theo", "Fiona").inOrder()
    }

    @Test
    fun `shows empty state for a file without rows`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        repository.complete(LoadResult.Success(RawCsv(header = listOf("name"), rows = emptyList())))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value).isEqualTo(CsvListUiState.Empty)
    }

    @Test
    fun `shows error state when loading fails`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        repository.complete(LoadResult.Failure(CsvLoadError.Server(500)))
        advanceUntilIdle()

        assertThat(viewModel.uiState.value).isEqualTo(CsvListUiState.Error(R.string.error_server, listOf(500)))
    }

    @Test
    fun `retry loads again after an error`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()

        viewModel.uiState.test {
            assertThat(awaitItem()).isEqualTo(CsvListUiState.Loading)
            repository.complete(LoadResult.Failure(CsvLoadError.Network))
            assertThat(awaitItem()).isEqualTo(CsvListUiState.Error(R.string.error_network))

            viewModel.retry()
            assertThat(awaitItem()).isEqualTo(CsvListUiState.Loading)

            repository.complete(LoadResult.Success(SAMPLE))
            assertThat(awaitItem()).isInstanceOf(CsvListUiState.Content::class.java)
        }
        assertThat(repository.loadCount).isEqualTo(2)
    }

    @Test
    fun `waits for the locale before showing the rows`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel(locale = null)
        repository.complete(LoadResult.Success(SAMPLE))
        advanceUntilIdle()
        assertThat(viewModel.uiState.value).isEqualTo(CsvListUiState.Loading)

        viewModel.onLocaleChanged(Locale.US)
        advanceUntilIdle()

        assertThat(viewModel.uiState.value).isInstanceOf(CsvListUiState.Content::class.java)
    }

    @Test
    fun `reformats the rows without loading again when the locale changes`() = runTest(
        mainDispatcherRule.dispatcher
    ) {
        val viewModel = viewModel()
        repository.complete(LoadResult.Success(LARGE_COUNT))
        advanceUntilIdle()
        assertThat(issueCount(viewModel)).isEqualTo("1,234")

        viewModel.onLocaleChanged(Locale.GERMANY)
        advanceUntilIdle()

        assertThat(issueCount(viewModel)).isEqualTo("1.234")
        assertThat(repository.loadCount).isEqualTo(1)
    }

    @Test
    fun `retry is ignored while loading`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = viewModel()
        runCurrent()

        viewModel.retry()
        runCurrent()

        assertThat(repository.loadCount).isEqualTo(1)
    }

    private fun viewModel(locale: Locale? = Locale.US) = CsvListViewModel(
        loadCsvTable = LoadCsvTableUseCase(
            repository = repository,
            converter = CsvTypeConverter(zone = ZoneOffset.UTC),
            conversionDispatcher = mainDispatcherRule.dispatcher
        ),
        mapper = CsvListUiMapper(),
        mappingDispatcher = mainDispatcherRule.dispatcher
    ).also { viewModel -> locale?.let(viewModel::onLocaleChanged) }

    private fun issueCount(viewModel: CsvListViewModel): String =
        (viewModel.uiState.value as CsvListUiState.Content).items.single().fields.last().value

    private class ControllableCsvRepository : CsvRepository {
        private var pending = CompletableDeferred<LoadResult<RawCsv>>()

        var loadCount = 0
            private set

        fun complete(result: LoadResult<RawCsv>) {
            pending.complete(result)
        }

        override suspend fun loadCsv(): LoadResult<RawCsv> {
            loadCount++
            return pending.await().also { pending = CompletableDeferred() }
        }
    }

    private companion object {
        val SAMPLE = RawCsv(
            header = listOf("First name", "Issue count"),
            rows = listOf(listOf("Theo", "5"), listOf("Fiona", "7"))
        )
        val LARGE_COUNT = RawCsv(header = listOf("First name", "Issue count"), rows = listOf(listOf("Theo", "1234")))
    }
}
