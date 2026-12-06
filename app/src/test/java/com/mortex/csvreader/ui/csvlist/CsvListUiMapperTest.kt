package com.mortex.csvreader.ui.csvlist

import com.google.common.truth.Truth.assertThat
import com.mortex.csvreader.R
import com.mortex.csvreader.domain.model.CellValue
import com.mortex.csvreader.domain.model.Column
import com.mortex.csvreader.domain.model.ColumnType
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.CsvTable
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.Test

class CsvListUiMapperTest {

    private val mapper = CsvListUiMapper()

    @Test
    fun `maps the assignment sample row to a card`() {
        val table = CsvTable(
            columns = listOf(
                Column("First name", ColumnType.TEXT),
                Column("Sur name", ColumnType.TEXT),
                Column("Issue count", ColumnType.INTEGER),
                Column("Date of birth", ColumnType.DATE),
                Column("avatar", ColumnType.IMAGE_URL)
            ),
            rows = listOf(
                listOf(
                    CellValue.Text("Theo"),
                    CellValue.Text("Jansen"),
                    CellValue.Integer(5),
                    CellValue.Date(LocalDateTime.of(1978, 1, 2, 0, 0)),
                    CellValue.Text("https://api.multiavatar.com/2cdf5db9b4dee297b7.png")
                )
            )
        )

        val state = mapper.toUiState(table, Locale.US)

        assertThat(state).isEqualTo(
            CsvListUiState.Content(
                items = listOf(
                    CsvItemUi(
                        id = 0,
                        imageUrl = "https://api.multiavatar.com/2cdf5db9b4dee297b7.png",
                        fields = listOf(
                            CsvFieldUi(label = "First name", value = "Theo"),
                            CsvFieldUi(label = "Sur name", value = "Jansen"),
                            CsvFieldUi(label = "Issue count", value = "5"),
                            CsvFieldUi(label = "Date of birth", value = "Jan 2, 1978")
                        )
                    )
                )
            )
        )
    }

    @Test
    fun `uses row index as stable item id`() {
        val table = CsvTable(
            columns = listOf(Column("name", ColumnType.TEXT)),
            rows = listOf(listOf(CellValue.Text("a")), listOf(CellValue.Text("b")))
        )

        assertThat(items(table).map { it.id }).containsExactly(0, 1).inOrder()
    }

    @Test
    fun `formats integers with locale grouping`() {
        val table = CsvTable(
            columns = listOf(Column("count", ColumnType.INTEGER)),
            rows = listOf(listOf(CellValue.Integer(1_234_567)))
        )

        assertThat(items(table).single().fields.single().value).isEqualTo("1,234,567")
    }

    @Test
    fun `formats dates with time when the column has a time of day`() {
        val withTime = LocalDateTime.of(2001, 4, 20, 13, 45)
        val table = CsvTable(
            columns = listOf(Column("moment", ColumnType.DATE)),
            rows = listOf(
                listOf(CellValue.Date(LocalDateTime.of(2001, 4, 19, 0, 0))),
                listOf(CellValue.Date(withTime))
            )
        )
        val dateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(Locale.US)

        assertThat(items(table).map { it.fields.single().value }).containsExactly(
            dateTimeFormatter.format(LocalDateTime.of(2001, 4, 19, 0, 0)),
            dateTimeFormatter.format(withTime)
        ).inOrder()
    }

    @Test
    fun `keeps date only format when the column also has empty cells`() {
        val table = CsvTable(
            columns = listOf(Column("born", ColumnType.DATE)),
            rows = listOf(
                listOf(CellValue.Date(LocalDateTime.of(1978, 1, 2, 0, 0))),
                listOf(CellValue.Empty)
            )
        )

        assertThat(items(table).map { it.fields.single().value }).containsExactly("Jan 2, 1978", "—").inOrder()
    }

    @Test
    fun `shows a dash for empty cells`() {
        val table = CsvTable(
            columns = listOf(Column("name", ColumnType.TEXT), Column("count", ColumnType.INTEGER)),
            rows = listOf(listOf(CellValue.Empty, CellValue.Empty))
        )

        assertThat(items(table).single().fields.map { it.value }).containsExactly("—", "—")
    }

    @Test
    fun `maps every column except the image to a field in column order`() {
        val table = CsvTable(
            columns = listOf(
                Column("id", ColumnType.INTEGER),
                Column("avatar", ColumnType.IMAGE_URL),
                Column("name", ColumnType.TEXT)
            ),
            rows = listOf(listOf(CellValue.Integer(42), CellValue.Text("https://x.nl/a.png"), CellValue.Text("Theo")))
        )

        assertThat(items(table).single().fields).containsExactly(
            CsvFieldUi(label = "id", value = "42"),
            CsvFieldUi(label = "name", value = "Theo")
        ).inOrder()
    }

    @Test
    fun `has no image when there is no image column`() {
        val table =
            CsvTable(columns = listOf(Column("name", ColumnType.TEXT)), rows = listOf(listOf(CellValue.Text("a"))))

        assertThat(items(table).single().imageUrl).isNull()
    }

    @Test
    fun `has no image when the image cell is empty`() {
        val table = CsvTable(
            columns = listOf(Column("name", ColumnType.TEXT), Column("avatar", ColumnType.IMAGE_URL)),
            rows = listOf(listOf(CellValue.Text("a"), CellValue.Empty))
        )

        val item = items(table).single()

        assertThat(item.imageUrl).isNull()
        assertThat(item.fields).containsExactly(CsvFieldUi(label = "name", value = "a"))
    }

    @Test
    fun `shows additional image columns as fields`() {
        val table = CsvTable(
            columns = listOf(
                Column("name", ColumnType.TEXT),
                Column("avatar", ColumnType.IMAGE_URL),
                Column("banner", ColumnType.IMAGE_URL)
            ),
            rows = listOf(
                listOf(
                    CellValue.Text("a"),
                    CellValue.Text("https://x.nl/a.png"),
                    CellValue.Text("https://x.nl/b.png")
                )
            )
        )

        val item = items(table).single()

        assertThat(item.imageUrl).isEqualTo("https://x.nl/a.png")
        assertThat(item.fields).containsExactly(
            CsvFieldUi(label = "name", value = "a"),
            CsvFieldUi(label = "banner", value = "https://x.nl/b.png")
        ).inOrder()
    }

    @Test
    fun `has no skipped rows notice when no rows were skipped`() {
        val table =
            CsvTable(columns = listOf(Column("name", ColumnType.TEXT)), rows = listOf(listOf(CellValue.Text("a"))))

        assertThat((mapper.toUiState(table, Locale.US) as CsvListUiState.Content).skippedRows).isNull()
    }

    @Test
    fun `lists the lines of skipped rows`() {
        val table = CsvTable(
            columns = listOf(Column("name", ColumnType.TEXT)),
            rows = listOf(listOf(CellValue.Text("a"))),
            skippedLines = listOf(3, 14)
        )

        assertThat((mapper.toUiState(table, Locale.US) as CsvListUiState.Content).skippedRows)
            .isEqualTo(SkippedRowsUi(count = 2, lines = "3, 14"))
    }

    @Test
    fun `lists only the first five lines when many rows were skipped`() {
        val table = CsvTable(
            columns = listOf(Column("name", ColumnType.TEXT)),
            rows = listOf(listOf(CellValue.Text("a"))),
            skippedLines = listOf(2, 3, 4, 5, 6, 7, 8)
        )

        assertThat((mapper.toUiState(table, Locale.US) as CsvListUiState.Content).skippedRows)
            .isEqualTo(SkippedRowsUi(count = 7, lines = "2, 3, 4, 5, 6, …"))
    }

    @Test
    fun `maps a table without rows to empty state`() {
        val table = CsvTable(columns = listOf(Column("name", ColumnType.TEXT)), rows = emptyList())

        assertThat(mapper.toUiState(table, Locale.US)).isEqualTo(CsvListUiState.Empty)
    }

    @Test
    fun `maps a table without columns to empty state`() {
        assertThat(mapper.toUiState(CsvTable(columns = emptyList(), rows = emptyList()), Locale.US))
            .isEqualTo(CsvListUiState.Empty)
    }

    @Test
    fun `maps network error to its message`() {
        assertThat(mapper.toErrorState(CsvLoadError.Network))
            .isEqualTo(CsvListUiState.Error(R.string.error_network))
    }

    @Test
    fun `maps server error to its message with status code`() {
        assertThat(mapper.toErrorState(CsvLoadError.Server(503)))
            .isEqualTo(CsvListUiState.Error(R.string.error_server, listOf(503)))
    }

    @Test
    fun `maps malformed file error to its message with line`() {
        assertThat(mapper.toErrorState(CsvLoadError.MalformedFile(line = 12)))
            .isEqualTo(CsvListUiState.Error(R.string.error_malformed_file, listOf(12)))
    }

    private fun items(table: CsvTable): List<CsvItemUi> =
        (mapper.toUiState(table, Locale.US) as CsvListUiState.Content).items
}
