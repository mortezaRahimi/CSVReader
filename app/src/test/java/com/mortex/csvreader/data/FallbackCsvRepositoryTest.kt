package com.mortex.csvreader.data

import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FallbackCsvRepositoryTest {

    private val local = FakeCsvRepository(LoadResult.Success(LOCAL_CSV))

    @Test
    fun `returns the downloaded file without reading the local file`() = runTest {
        val remote = FakeCsvRepository(LoadResult.Success(REMOTE_CSV))

        val result = FallbackCsvRepository(remote, local).loadCsv()

        assertThat(result).isEqualTo(LoadResult.Success(REMOTE_CSV))
        assertThat(local.loadCount).isEqualTo(0)
    }

    @Test
    fun `returns the local file when the network fails`() = runTest {
        val remote = FakeCsvRepository(LoadResult.Failure(CsvLoadError.Network))

        val result = FallbackCsvRepository(remote, local).loadCsv()

        assertThat(result).isEqualTo(LoadResult.Success(LOCAL_CSV))
        assertThat(remote.loadCount).isEqualTo(1)
        assertThat(local.loadCount).isEqualTo(1)
    }

    @Test
    fun `returns the server error without reading the local file`() = runTest {
        assertFailureIsKept(CsvLoadError.Server(500))
    }

    @Test
    fun `returns the malformed file error without reading the local file`() = runTest {
        assertFailureIsKept(CsvLoadError.MalformedFile(line = 3))
    }

    @Test
    fun `returns the local failure when both sources fail`() = runTest {
        val remote = FakeCsvRepository(LoadResult.Failure(CsvLoadError.Network))
        val brokenLocal = FakeCsvRepository(LoadResult.Failure(CsvLoadError.MalformedFile(line = 2)))

        val result = FallbackCsvRepository(remote, brokenLocal).loadCsv()

        assertThat(result).isEqualTo(LoadResult.Failure(CsvLoadError.MalformedFile(line = 2)))
    }

    private suspend fun assertFailureIsKept(error: CsvLoadError) {
        val remote = FakeCsvRepository(LoadResult.Failure(error))

        val result = FallbackCsvRepository(remote, local).loadCsv()

        assertThat(result).isEqualTo(LoadResult.Failure(error))
        assertThat(local.loadCount).isEqualTo(0)
    }

    private class FakeCsvRepository(private val result: LoadResult<RawCsv>) : CsvRepository {
        var loadCount = 0
            private set

        override suspend fun loadCsv(): LoadResult<RawCsv> {
            loadCount++
            return result
        }
    }

    private companion object {
        val REMOTE_CSV = RawCsv(header = listOf("name"), rows = listOf(listOf("Remote")))
        val LOCAL_CSV = RawCsv(header = listOf("name"), rows = listOf(listOf("Local")))
    }
}
