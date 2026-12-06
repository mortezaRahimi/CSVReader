package com.mortex.csvreader.ui.csvlist

data class CsvItemUi(val id: Int, val imageUrl: String?, val fields: List<CsvFieldUi>)

data class CsvFieldUi(val label: String, val value: String)

data class SkippedRowsUi(val count: Int, val lines: String)
