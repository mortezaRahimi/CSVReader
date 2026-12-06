package com.mortex.csvreader.domain

import com.mortex.csvreader.domain.model.CsvTable
import com.mortex.csvreader.domain.model.LoadResult
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class LoadCsvTableUseCase @Inject constructor(
    private val repository: CsvRepository,
    private val converter: CsvTypeConverter,
    @param:DefaultDispatcher private val conversionDispatcher: CoroutineDispatcher
) {

    suspend operator fun invoke(): LoadResult<CsvTable> = when (val result = repository.loadCsv()) {
        is LoadResult.Success -> {
            val raw = result.value
            val table = withContext(conversionDispatcher) { converter.convert(raw.header, raw.rows) }
            LoadResult.Success(table.copy(skippedLines = raw.skippedLines))
        }

        is LoadResult.Failure -> result
    }
}
