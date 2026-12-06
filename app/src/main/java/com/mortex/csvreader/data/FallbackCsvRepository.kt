package com.mortex.csvreader.data

import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv
import javax.inject.Inject

class FallbackCsvRepository @Inject constructor(
    @param:RemoteCsvSource private val remote: CsvRepository,
    @param:LocalCsvSource private val local: CsvRepository
) : CsvRepository {

    override suspend fun loadCsv(): LoadResult<RawCsv> {
        val result = remote.loadCsv()
        val isNetworkFailure = result is LoadResult.Failure && result.error == CsvLoadError.Network
        return if (isNetworkFailure) local.loadCsv() else result
    }
}
