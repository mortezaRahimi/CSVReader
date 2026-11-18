package com.mortex.csvreader.domain

import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.domain.model.CellValue
import com.mortex.csvreader.domain.model.Column
import com.mortex.csvreader.domain.model.ColumnType
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CsvTypeConverterTest {

    private val converter = CsvTypeConverter(zone = ZoneOffset.UTC)

    @Test
    fun `converts the assignment sample columns`() = runTest {
        val table = converter.convert(
            header = listOf("First name", "Sur name", "Issue count", "Date of birth", "avatar"),
            rows = listOf(
                listOf(
                    "Theo",
                    "Jansen",
                    "5",
                    "1978-01-02T00:00:00",
                    "https://api.multiavatar.com/2cdf5db9b4dee297b7.png"
                ),
                listOf(
                    "Fiona",
                    "de Vries",
                    "7",
                    "1950-11-12T00:00:00",
                    "https://api.multiavatar.com/b9339cb9e7a833cd5e.png"
                )
            )
        )

        assertThat(table.columns).containsExactly(
            Column("First name", ColumnType.TEXT),
            Column("Sur name", ColumnType.TEXT),
            Column("Issue count", ColumnType.INTEGER),
            Column("Date of birth", ColumnType.DATE),
            Column("avatar", ColumnType.IMAGE_URL)
        ).inOrder()
        assertThat(table.rows.first()).containsExactly(
            CellValue.Text("Theo"),
            CellValue.Text("Jansen"),
            CellValue.Integer(5),
            CellValue.Date(LocalDateTime.of(1978, 1, 2, 0, 0)),
            CellValue.Text("https://api.multiavatar.com/2cdf5db9b4dee297b7.png")
        ).inOrder()
    }

    @Test
    fun `keeps row order and grid shape`() = runTest {
        val table = converter.convert(
            header = listOf("name", "count"),
            rows = listOf(listOf("a", "1"), listOf("b", "2"), listOf("c", "3"))
        )

        assertThat(table.rows.map { it[0] })
            .containsExactly(CellValue.Text("a"), CellValue.Text("b"), CellValue.Text("c")).inOrder()
        assertThat(table.rows.map { it[1] })
            .containsExactly(CellValue.Integer(1), CellValue.Integer(2), CellValue.Integer(3)).inOrder()
    }

    @Test
    fun `converts signed integers`() = runTest {
        assertThat(convertColumn("-3", "+4", "0")).isEqualTo(
            ColumnType.INTEGER to listOf(CellValue.Integer(-3), CellValue.Integer(4), CellValue.Integer(0))
        )
    }

    @Test
    fun `converts integers beyond int range`() = runTest {
        assertThat(convertColumn("9000000000")).isEqualTo(
            ColumnType.INTEGER to listOf(CellValue.Integer(9_000_000_000))
        )
    }

    @Test
    fun `trims whitespace around typed values`() = runTest {
        assertThat(convertColumn(" 5 ")).isEqualTo(ColumnType.INTEGER to listOf(CellValue.Integer(5)))
    }

    @Test
    fun `treats numbers with leading zeros as text`() = runTest {
        assertThat(convertColumn("007", "12").first).isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `treats numbers beyond long range as text`() = runTest {
        assertThat(convertColumn("99999999999999999999").first).isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `treats decimals as text`() = runTest {
        assertThat(convertColumn("1.5").first).isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `falls back to text with original values when one value is not an integer`() = runTest {
        assertThat(convertColumn("5", "five")).isEqualTo(
            ColumnType.TEXT to listOf(CellValue.Text("5"), CellValue.Text("five"))
        )
    }

    @Test
    fun `ignores empty cells when choosing the type`() = runTest {
        assertThat(convertColumn("5", "", "  ")).isEqualTo(
            ColumnType.INTEGER to listOf(CellValue.Integer(5), CellValue.Empty, CellValue.Empty)
        )
    }

    @Test
    fun `treats a column without values as text`() = runTest {
        assertThat(convertColumn("", "")).isEqualTo(ColumnType.TEXT to listOf(CellValue.Empty, CellValue.Empty))
    }

    @Test
    fun `treats columns as text when there are no rows`() = runTest {
        val table = converter.convert(header = listOf("a", "b"), rows = emptyList())

        assertThat(table.columns).containsExactly(Column("a", ColumnType.TEXT), Column("b", ColumnType.TEXT)).inOrder()
        assertThat(table.rows).isEmpty()
    }

    @Test
    fun `converts date only values to start of day`() = runTest {
        assertThat(convertColumn("2001-04-20")).isEqualTo(
            ColumnType.DATE to listOf(CellValue.Date(LocalDateTime.of(2001, 4, 20, 0, 0)))
        )
    }

    @Test
    fun `converts date time values with space separator`() = runTest {
        assertThat(convertColumn("2001-04-20 13:45:10")).isEqualTo(
            ColumnType.DATE to listOf(CellValue.Date(LocalDateTime.of(2001, 4, 20, 13, 45, 10)))
        )
    }

    @Test
    fun `converts offset date times into the given zone`() = runTest {
        assertThat(convertColumn("2020-01-01T10:00:00+02:00", "2020-01-01T10:00:00Z")).isEqualTo(
            ColumnType.DATE to listOf(
                CellValue.Date(LocalDateTime.of(2020, 1, 1, 8, 0)),
                CellValue.Date(LocalDateTime.of(2020, 1, 1, 10, 0))
            )
        )
    }

    @Test
    fun `treats impossible dates as text`() = runTest {
        assertThat(convertColumn("2001-02-30").first).isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `treats a column mixing integers and dates as text`() = runTest {
        assertThat(convertColumn("5", "2001-04-20").first).isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `detects image urls regardless of extension case and query string`() = runTest {
        assertThat(
            convertColumn("http://example.com/a.PNG", "https://example.com/b.jpeg?size=64", "https://x.nl/c.webp")
        ).isEqualTo(
            ColumnType.IMAGE_URL to listOf(
                CellValue.Text("http://example.com/a.PNG"),
                CellValue.Text("https://example.com/b.jpeg?size=64"),
                CellValue.Text("https://x.nl/c.webp")
            )
        )
    }

    @Test
    fun `treats urls that are not images as text`() = runTest {
        assertThat(convertColumn("https://example.com/a.png", "https://example.com/page").first)
            .isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `treats image paths without http scheme as text`() = runTest {
        assertThat(convertColumn("ftp://example.com/a.png").first).isEqualTo(ColumnType.TEXT)
        assertThat(convertColumn("a.png").first).isEqualTo(ColumnType.TEXT)
    }

    @Test
    fun `rejects rows that do not match the header size`() = runTest {
        val result = runCatching { converter.convert(header = listOf("a", "b"), rows = listOf(listOf("1"))) }

        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalArgumentException::class.java)
    }

    private suspend fun convertColumn(vararg values: String): Pair<ColumnType, List<CellValue>> {
        val table = converter.convert(header = listOf("column"), rows = values.map { listOf(it) })
        return table.columns.single().type to table.rows.map { it.single() }
    }
}
