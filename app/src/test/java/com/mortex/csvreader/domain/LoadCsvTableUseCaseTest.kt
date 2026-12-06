package com.mortex.csvreader.domain

import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.domain.model.CellValue
import com.mortex.csvreader.domain.model.Column
import com.mortex.csvreader.domain.model.ColumnType
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.CsvTable
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test

class LoadCsvTableUseCaseTest {

    private val testScope = TestScope()

    @Test
    fun `converts the raw csv into a typed table`() = testScope.runTest {
        val repository = FakeCsvRepository(
            LoadResult.Success(
                RawCsv(
                    header = listOf("name", "count", "born"),
                    rows = listOf(listOf("Theo", "5", "1978-01-02T00:00:00"))
                )
            )
        )

        val result = useCase(repository).invoke()

        assertThat(result).isEqualTo(
            LoadResult.Success(
                CsvTable(
                    columns = listOf(
                        Column("name", ColumnType.TEXT),
                        Column("count", ColumnType.INTEGER),
                        Column("born", ColumnType.DATE)
                    ),
                    rows = listOf(
                        listOf(
                            CellValue.Text("Theo"),
                            CellValue.Integer(5),
                            CellValue.Date(LocalDateTime.of(1978, 1, 2, 0, 0))
                        )
                    )
                )
            )
        )
    }

    @Test
    fun `keeps the lines of skipped rows`() = testScope.runTest {
        val repository = FakeCsvRepository(
            LoadResult.Success(
                RawCsv(header = listOf("name"), rows = listOf(listOf("Theo")), skippedLines = listOf(3, 8))
            )
        )

        val result = useCase(repository).invoke() as LoadResult.Success

        assertThat(result.value.skippedLines).containsExactly(3, 8).inOrder()
    }

    @Test
    fun `passes network error through unchanged`() = testScope.runTest {
        assertFailurePassesThrough(CsvLoadError.Network)
    }

    @Test
    fun `passes server error through unchanged`() = testScope.runTest {
        assertFailurePassesThrough(CsvLoadError.Server(503))
    }

    @Test
    fun `passes malformed file error through unchanged`() = testScope.runTest {
        assertFailurePassesThrough(CsvLoadError.MalformedFile(line = 7))
    }

    @Test
    fun `loads from the repository on every invocation`() = testScope.runTest {
        val repository = FakeCsvRepository(LoadResult.Failure(CsvLoadError.Network))
        val useCase = useCase(repository)

        useCase()
        useCase()

        assertThat(repository.loadCount).isEqualTo(2)
    }

    private suspend fun assertFailurePassesThrough(error: CsvLoadError) {
        val result = useCase(FakeCsvRepository(LoadResult.Failure(error))).invoke()

        assertThat(result).isEqualTo(LoadResult.Failure(error))
    }

    private fun useCase(repository: CsvRepository) = LoadCsvTableUseCase(
        repository = repository,
        converter = CsvTypeConverter(zone = ZoneOffset.UTC),
        conversionDispatcher = StandardTestDispatcher(testScope.testScheduler)
    )

    private class FakeCsvRepository(private val result: LoadResult<RawCsv>) : CsvRepository {
        var loadCount = 0
            private set

        override suspend fun loadCsv(): LoadResult<RawCsv> {
            loadCount++
            return result
        }
    }
}
