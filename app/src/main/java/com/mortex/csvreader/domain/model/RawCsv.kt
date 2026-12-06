package com.mortex.csvreader.domain.model

data class RawCsv(val header: List<String>, val rows: List<List<String>>, val skippedLines: List<Int> = emptyList())
