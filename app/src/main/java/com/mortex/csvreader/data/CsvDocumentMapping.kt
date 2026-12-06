package com.mortex.csvreader.data

import com.mortex.csvreader.data.csv.CsvDocument
import com.mortex.csvreader.domain.model.RawCsv

internal fun CsvDocument.toRawCsv() = RawCsv(header = header, rows = rows, skippedLines = skippedLines)
