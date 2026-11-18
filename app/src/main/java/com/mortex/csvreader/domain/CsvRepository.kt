package com.mortex.csvreader.domain

import com.mortex.csvreader.domain.model.LoadResult
import com.mortex.csvreader.domain.model.RawCsv

interface CsvRepository {
    suspend fun loadCsv(): LoadResult<RawCsv>
}
