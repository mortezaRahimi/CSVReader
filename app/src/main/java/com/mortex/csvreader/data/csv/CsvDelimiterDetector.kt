package com.mortex.csvreader.data.csv

internal object CsvDelimiterDetector {

    private const val DEFAULT_DELIMITER = ','
    private val candidates = charArrayOf(DEFAULT_DELIMITER, ';', '\t')

    fun detect(sample: CharSequence): Char {
        val counts = IntArray(candidates.size)
        var insideQuotes = false
        for (char in sample) {
            when {
                char == '"' -> insideQuotes = !insideQuotes

                insideQuotes -> Unit

                char == '\n' || char == '\r' -> break

                else -> {
                    val index = candidates.indexOf(char)
                    if (index >= 0) counts[index]++
                }
            }
        }
        val bestIndex = counts.indices.maxBy { counts[it] }
        return if (counts[bestIndex] == 0) DEFAULT_DELIMITER else candidates[bestIndex]
    }
}
