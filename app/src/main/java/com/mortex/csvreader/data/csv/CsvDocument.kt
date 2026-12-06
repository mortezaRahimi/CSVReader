package com.mortex.csvreader.data.csv

data class CsvDocument(val header: List<String>, val rows: List<List<String>>, val skippedLines: List<Int>)
