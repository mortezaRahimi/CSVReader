package com.mortex.csvreader.data.csv

import com.google.common.truth.Truth.assertThat
import java.io.StringReader
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvRecordReaderTest {

    @Test
    fun `reads unquoted fields`() {
        assertThat(records("a,b,c")).containsExactly(listOf("a", "b", "c"))
    }

    @Test
    fun `reads quoted fields without the quotes`() {
        assertThat(records("\"a\",\"b\"")).containsExactly(listOf("a", "b"))
    }

    @Test
    fun `mixes quoted and unquoted fields`() {
        assertThat(records("\"Theo\",5,\"x\"")).containsExactly(listOf("Theo", "5", "x"))
    }

    @Test
    fun `unescapes doubled quotes inside quoted field`() {
        assertThat(records("\"say \"\"hi\"\"\"")).containsExactly(listOf("say \"hi\""))
    }

    @Test
    fun `keeps delimiter inside quoted field`() {
        assertThat(records("\"a,b\",c")).containsExactly(listOf("a,b", "c"))
    }

    @Test
    fun `keeps line feed inside quoted field`() {
        assertThat(records("\"a\nb\",c")).containsExactly(listOf("a\nb", "c"))
    }

    @Test
    fun `keeps carriage return line feed inside quoted field`() {
        assertThat(records("\"a\r\nb\",c")).containsExactly(listOf("a\r\nb", "c"))
    }

    @Test
    fun `splits records on line feed`() {
        assertThat(records("a,b\nc,d")).containsExactly(listOf("a", "b"), listOf("c", "d")).inOrder()
    }

    @Test
    fun `splits records on carriage return line feed`() {
        assertThat(records("a,b\r\nc,d\r\n")).containsExactly(listOf("a", "b"), listOf("c", "d")).inOrder()
    }

    @Test
    fun `splits records on lone carriage return`() {
        assertThat(records("a,b\rc,d")).containsExactly(listOf("a", "b"), listOf("c", "d")).inOrder()
    }

    @Test
    fun `splits records after quoted last field`() {
        assertThat(records("\"a\"\r\n\"b\"")).containsExactly(listOf("a"), listOf("b")).inOrder()
    }

    @Test
    fun `trailing line break does not create an extra record`() {
        assertThat(records("a\n")).containsExactly(listOf("a"))
    }

    @Test
    fun `reads empty fields between delimiters`() {
        assertThat(records(",,")).containsExactly(listOf("", "", ""))
    }

    @Test
    fun `reads empty last field after trailing delimiter`() {
        assertThat(records("a,\nb,")).containsExactly(listOf("a", ""), listOf("b", "")).inOrder()
    }

    @Test
    fun `reads quoted empty field as empty string`() {
        assertThat(records("\"\",a")).containsExactly(listOf("", "a"))
    }

    @Test
    fun `skips blank lines`() {
        assertThat(records("a\n\n\r\nb\n\n")).containsExactly(listOf("a"), listOf("b")).inOrder()
    }

    @Test
    fun `strips byte order mark at start of input`() {
        assertThat(records("\uFEFFa,b")).containsExactly(listOf("a", "b"))
    }

    @Test
    fun `preserves surrounding whitespace`() {
        assertThat(records(" a , b ")).containsExactly(listOf(" a ", " b "))
    }

    @Test
    fun `keeps stray quote inside unquoted field literally`() {
        assertThat(records("5\" screen,b")).containsExactly(listOf("5\" screen", "b"))
    }

    @Test
    fun `uses the given delimiter`() {
        assertThat(records("a,1;b", delimiter = ';')).containsExactly(listOf("a,1", "b"))
    }

    @Test
    fun `reads fields longer than the internal buffer`() {
        val longValue = "x".repeat(50_000)

        assertThat(records("\"$longValue\",$longValue")).containsExactly(listOf(longValue, longValue))
    }

    @Test
    fun `returns null for empty input`() {
        assertThat(CsvRecordReader(StringReader(""), ',').nextRecord()).isNull()
    }

    @Test
    fun `reports start line of each record`() {
        val recordReader = CsvRecordReader(StringReader("a\n\"b\nc\"\r\n\nd"), ',')

        val startLines = generateSequence { recordReader.nextRecord()?.let { recordReader.recordStartLine } }.toList()

        assertThat(startLines).containsExactly(1, 2, 5).inOrder()
    }

    @Test
    fun `fails on unterminated quoted field with its start line`() {
        val exception = assertThrows(CsvParseException::class.java) {
            records("a\n\"b,c\nd")
        }

        assertThat(exception.line).isEqualTo(2)
    }

    @Test
    fun `marks record with character after closing quote as malformed and continues on the next line`() {
        val recordReader = CsvRecordReader(StringReader("a\n\"b\"c,d\r\ne"), ',')

        assertThat(recordReader.nextRecord()).containsExactly("a")
        assertThat(recordReader.isMalformed).isFalse()

        recordReader.nextRecord()
        assertThat(recordReader.isMalformed).isTrue()
        assertThat(recordReader.recordStartLine).isEqualTo(2)

        assertThat(recordReader.nextRecord()).containsExactly("e")
        assertThat(recordReader.isMalformed).isFalse()
        assertThat(recordReader.recordStartLine).isEqualTo(3)
        assertThat(recordReader.nextRecord()).isNull()
    }

    @Test
    fun `marks malformed last record without line break`() {
        val recordReader = CsvRecordReader(StringReader("a\n\"b\"c"), ',')

        recordReader.nextRecord()
        recordReader.nextRecord()

        assertThat(recordReader.isMalformed).isTrue()
        assertThat(recordReader.nextRecord()).isNull()
    }

    private fun records(input: String, delimiter: Char = ','): List<List<String>> {
        val recordReader = CsvRecordReader(StringReader(input), delimiter)
        return generateSequence { recordReader.nextRecord() }.toList()
    }
}
