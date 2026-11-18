package com.mortex.csvreader.ui.csvlist

data class CsvItemUi(val id: Int, val title: String, val imageUrl: String?, val fields: List<CsvFieldUi>)

data class CsvFieldUi(val label: String, val value: String)
