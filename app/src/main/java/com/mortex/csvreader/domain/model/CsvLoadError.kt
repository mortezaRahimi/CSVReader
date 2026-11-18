package com.mortex.csvreader.domain.model

sealed interface CsvLoadError {
    data object Network : CsvLoadError

    data class Server(val statusCode: Int) : CsvLoadError

    data class MalformedFile(val line: Int) : CsvLoadError
}
