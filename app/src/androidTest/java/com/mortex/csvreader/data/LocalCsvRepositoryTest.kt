package com.mortex.csvreader.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.data.csv.CsvParser
import com.mortex.csvreader.domain.model.LoadResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalCsvRepositoryTest {

    private val repository = LocalCsvRepository(
        context = InstrumentationRegistry.getInstrumentation().targetContext,
        parser = CsvParser(),
        ioDispatcher = Dispatchers.IO
    )

    @Test
    fun readsTheBundledFile() = runBlocking {
        val result = repository.loadCsv()

        assertThat(result).isInstanceOf(LoadResult.Success::class.java)
        val raw = (result as LoadResult.Success).value
        assertThat(raw.header)
            .containsExactly("First name", "Sur name", "Issue count", "Date of birth", "avatar").inOrder()
        assertThat(raw.rows.map { it.first() }).containsExactly("Theo", "Fiona", "Petra").inOrder()
        assertThat(raw.skippedLines).isEmpty()
    }
}
