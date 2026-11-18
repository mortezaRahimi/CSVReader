package com.mortex.csvreader.domain

import com.mortex.csvreader.domain.model.CsvLoadResult

interface CsvRepository {
    suspend fun loadTable(): CsvLoadResult
}
