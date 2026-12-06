package com.mortex.csvreader.domain.model

data class CsvTable(
    val columns: List<Column>,
    val rows: List<List<CellValue>>,
    val skippedLines: List<Int> = emptyList()
)
