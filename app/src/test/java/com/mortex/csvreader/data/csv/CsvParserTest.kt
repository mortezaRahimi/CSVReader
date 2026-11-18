package com.mortex.csvreader.data.csv

import com.google.common.truth.Truth.assertThat
import java.io.StringReader
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvParserTest {

    private val parser = CsvParser()

    @Test
    fun `parses the sample file`() {
        val document = javaClass.classLoader!!.getResourceAsStream("issues.csv")!!
            .reader(Charsets.UTF_8)
            .use(parser::parse)

        assertThat(document.header)
            .containsExactly("First name", "Sur name", "Issue count", "Date of birth", "avatar").inOrder()
        assertThat(document.rows).containsExactly(
            listOf("Theo", "Jansen", "5", "1978-01-02T00:00:00", "https://api.multiavatar.com/2cdf5db9b4dee297b7.png"),
            listOf(
                "Fiona",
                "de Vries",
                "7",
                "1950-11-12T00:00:00",
                "https://api.multiavatar.com/b9339cb9e7a833cd5e.png"
            ),
            listOf(
                "Petra",
                "Boersma",
                "1",
                "2001-04-20T00:00:00",
                "https://api.multiavatar.com/2672c49d6099f87274.png"
            )
        ).inOrder()
    }

    @Test
    fun `detects semicolon delimiter`() {
        val document = parse("name;count\r\nTheo;5")

        assertThat(document.header).containsExactly("name", "count").inOrder()
        assertThat(document.rows).containsExactly(listOf("Theo", "5"))
    }

    @Test
    fun `detects tab delimiter`() {
        val document = parse("name\tcount\nTheo\t5")

        assertThat(document.rows).containsExactly(listOf("Theo", "5"))
    }

    @Test
    fun `strips byte order mark from first header`() {
        assertThat(parse("\uFEFF\"name\",\"count\"").header).containsExactly("name", "count").inOrder()
    }

    @Test
    fun `returns empty document for empty input`() {
        val document = parse("")

        assertThat(document.header).isEmpty()
        assertThat(document.rows).isEmpty()
    }

    @Test
    fun `returns no rows for header only input`() {
        val document = parse("a,b\r\n")

        assertThat(document.header).containsExactly("a", "b").inOrder()
        assertThat(document.rows).isEmpty()
    }

    @Test
    fun `parses input larger than the delimiter sample`() {
        val rowCount = 5_000
        val input = buildString {
            append("id;value\n")
            repeat(rowCount) { append(it).append(";value ").append(it).append('\n') }
        }

        val document = parse(input)

        assertThat(document.rows).hasSize(rowCount)
        assertThat(document.rows.last()).containsExactly("${rowCount - 1}", "value ${rowCount - 1}").inOrder()
    }

    @Test
    fun `fails when a row has fewer fields than the header`() {
        val exception = assertThrows(CsvParseException::class.java) {
            parse("a,b,c\n1,2,3\n4,5")
        }

        assertThat(exception.line).isEqualTo(3)
    }

    @Test
    fun `fails when a row has more fields than the header`() {
        val exception = assertThrows(CsvParseException::class.java) {
            parse("a,b\n1,2,3")
        }

        assertThat(exception.line).isEqualTo(2)
    }

    @Test
    fun `parses one hundred thousand rows quickly`() {
        val rowCount = 100_000
        val input = buildString {
            append("\"First name\",\"Sur name\",\"Issue count\",\"Date of birth\",\"avatar\"\r\n")
            repeat(rowCount) {
                append("\"Theo\",\"Jansen\",").append(it)
                append(",\"1978-01-02T00:00:00\",\"https://api.multiavatar.com/$it.png\"\r\n")
            }
        }

        val (document, duration) = measureTimedValue { parse(input) }

        assertThat(document.rows).hasSize(rowCount)
        assertThat(duration).isLessThan(2.seconds)
    }

    private fun parse(input: String): CsvDocument = parser.parse(StringReader(input))
}
