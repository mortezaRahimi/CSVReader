package com.mortex.csvreader.data

import android.content.Context
import com.mortex.csvreader.R
import com.mortex.csvreader.data.csv.CsvParseException
import com.mortex.csvreader.data.csv.CsvParser
import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class LocalCsvRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val parser: CsvParser,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : CsvRepository {

    override suspend fun loadCsv(): LoadResult<RawCsv> = withContext(ioDispatcher) {
        try {
            val document = context.resources.openRawResource(R.raw.issues)
                .reader(Charsets.UTF_8)
                .use(parser::parse)
            LoadResult.Success(document.toRawCsv())
        } catch (exception: CsvParseException) {
            LoadResult.Failure(CsvLoadError.MalformedFile(exception.line))
        }
    }
}
