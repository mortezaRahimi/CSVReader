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

    private val mapper = CsvListUiMapper(locale = Locale.US)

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

        val state = mapper.toUiState(table)

        assertThat(state).isEqualTo(
            CsvListUiState.Content(
                items = listOf(
                    CsvItemUi(
                        id = 0,
                        title = "Theo",
                        imageUrl = "https://api.multiavatar.com/2cdf5db9b4dee297b7.png",
                        fields = listOf(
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
            columns = listOf(Column("name", ColumnType.TEXT), Column("count", ColumnType.INTEGER)),
            rows = listOf(listOf(CellValue.Text("a"), CellValue.Integer(1_234_567)))
        )

        assertThat(items(table).single().fields.single().value).isEqualTo("1,234,567")
    }

    @Test
    fun `formats dates with time when the column has a time of day`() {
        val withTime = LocalDateTime.of(2001, 4, 20, 13, 45)
        val table = CsvTable(
            columns = listOf(Column("name", ColumnType.TEXT), Column("moment", ColumnType.DATE)),
            rows = listOf(
                listOf(CellValue.Text("a"), CellValue.Date(LocalDateTime.of(2001, 4, 19, 0, 0))),
                listOf(CellValue.Text("b"), CellValue.Date(withTime))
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
            columns = listOf(Column("name", ColumnType.TEXT), Column("born", ColumnType.DATE)),
            rows = listOf(
                listOf(CellValue.Text("a"), CellValue.Date(LocalDateTime.of(1978, 1, 2, 0, 0))),
                listOf(CellValue.Text("b"), CellValue.Empty)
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

        val item = items(table).single()

        assertThat(item.title).isEqualTo("—")
        assertThat(item.fields.single().value).isEqualTo("—")
    }

    @Test
    fun `uses first column as title when there is no text column`() {
        val table = CsvTable(
            columns = listOf(Column("id", ColumnType.INTEGER), Column("count", ColumnType.INTEGER)),
            rows = listOf(listOf(CellValue.Integer(42), CellValue.Integer(7)))
        )

        val item = items(table).single()

        assertThat(item.title).isEqualTo("42")
        assertThat(item.fields).containsExactly(CsvFieldUi(label = "count", value = "7"))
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
        assertThat(item.fields).isEmpty()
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
        assertThat(item.fields).containsExactly(CsvFieldUi(label = "banner", value = "https://x.nl/b.png"))
    }

    @Test
    fun `maps a table without rows to empty state`() {
        val table = CsvTable(columns = listOf(Column("name", ColumnType.TEXT)), rows = emptyList())

        assertThat(mapper.toUiState(table)).isEqualTo(CsvListUiState.Empty)
    }

    @Test
    fun `maps a table without columns to empty state`() {
        assertThat(mapper.toUiState(CsvTable(columns = emptyList(), rows = emptyList())))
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

    private fun items(table: CsvTable): List<CsvItemUi> = (mapper.toUiState(table) as CsvListUiState.Content).items
}
