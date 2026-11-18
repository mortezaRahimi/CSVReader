package com.mortex.csvreader.data.csv

class CsvParseException(val line: Int, reason: String) : Exception("Line $line: $reason")
