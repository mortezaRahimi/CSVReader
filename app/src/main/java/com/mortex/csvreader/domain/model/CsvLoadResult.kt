package com.mortex.csvreader.domain.model

sealed interface CsvLoadResult {
    data class Success(val table: CsvTable) : CsvLoadResult

    data object NetworkError : CsvLoadResult

    data class ServerError(val statusCode: Int) : CsvLoadResult

    data class MalformedFile(val line: Int) : CsvLoadResult
}
