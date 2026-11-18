package com.mortex.csvreader.data.csv

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CsvDelimiterDetectorTest {

    @Test
    fun `detects comma`() {
        assertThat(CsvDelimiterDetector.detect("\"a\",\"b\",\"c\"")).isEqualTo(',')
    }

    @Test
    fun `detects semicolon`() {
        assertThat(CsvDelimiterDetector.detect("a;b;c")).isEqualTo(';')
    }

    @Test
    fun `detects tab`() {
        assertThat(CsvDelimiterDetector.detect("a\tb\tc")).isEqualTo('\t')
    }

    @Test
    fun `ignores delimiters inside quoted header names`() {
        assertThat(CsvDelimiterDetector.detect("\"a;b;c\",\"d\"")).isEqualTo(',')
    }

    @Test
    fun `looks only at the first record`() {
        assertThat(CsvDelimiterDetector.detect("a,b\nc;d;e;f")).isEqualTo(',')
    }

    @Test
    fun `prefers comma on a tie`() {
        assertThat(CsvDelimiterDetector.detect("a;b,c")).isEqualTo(',')
    }

    @Test
    fun `falls back to comma for single column header`() {
        assertThat(CsvDelimiterDetector.detect("name\nTheo")).isEqualTo(',')
    }

    @Test
    fun `falls back to comma for empty sample`() {
        assertThat(CsvDelimiterDetector.detect("")).isEqualTo(',')
    }
}
