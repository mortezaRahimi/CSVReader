package com.mortex.csvreader.data.csv

import java.io.BufferedReader
import java.io.Reader
import javax.inject.Inject

class CsvParser @Inject constructor() {

    fun parse(reader: Reader): CsvDocument {
        val input = reader as? BufferedReader ?: BufferedReader(reader)
        val delimiter = CsvDelimiterDetector.detect(input.peek(DELIMITER_SAMPLE_LENGTH))
        val recordReader = CsvRecordReader(input, delimiter)

        val header = recordReader.nextRecord()
            ?: return CsvDocument(header = emptyList(), rows = emptyList(), skippedLines = emptyList())
        if (recordReader.isMalformed) throw CsvParseException(recordReader.recordStartLine, "Malformed header")

        val rows = ArrayList<List<String>>()
        val skippedLines = ArrayList<Int>()
        while (true) {
            val record = recordReader.nextRecord() ?: break
            if (recordReader.isMalformed || record.size != header.size) {
                skippedLines += recordReader.recordStartLine
            } else {
                rows += record
            }
        }
        if (rows.isEmpty() && skippedLines.isNotEmpty()) {
            throw CsvParseException(skippedLines.first(), "No row matches the header")
        }
        return CsvDocument(header, rows, skippedLines)
    }

    private fun BufferedReader.peek(length: Int): String {
        mark(length)
        val sample = CharArray(length)
        var filled = 0
        while (filled < length) {
            val count = read(sample, filled, length - filled)
            if (count < 0) break
            filled += count
        }
        reset()
        return sample.concatToString(endIndex = filled)
    }

    private companion object {
        const val DELIMITER_SAMPLE_LENGTH = 8 * 1024
    }
}
