package com.mortex.csvreader.ui.csvlist

import com.mortex.csvreader.R
import com.mortex.csvreader.domain.model.CellValue
import com.mortex.csvreader.domain.model.ColumnType
import com.mortex.csvreader.domain.model.CsvLoadError
import com.mortex.csvreader.domain.model.CsvTable
import java.text.NumberFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

class CsvListUiMapper @Inject constructor(private val locale: Locale) {

    private val integerFormat = NumberFormat.getIntegerInstance(locale)
    private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    private val dateTimeFormatter =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)

    fun toUiState(table: CsvTable): CsvListUiState {
        if (table.columns.isEmpty() || table.rows.isEmpty()) return CsvListUiState.Empty

        val titleIndex = table.columns.indexOfFirst { it.type == ColumnType.TEXT }.coerceAtLeast(0)
        val imageIndex = table.columns.indexOfFirst { it.type == ColumnType.IMAGE_URL }
        val fieldIndices = table.columns.indices.filter { it != titleIndex && it != imageIndex }
        val formatters = table.columns.indices.map { index -> cellFormatter(table, index) }

        val items = table.rows.mapIndexed { rowIndex, cells ->
            CsvItemUi(
                id = rowIndex,
                title = formatters[titleIndex](cells[titleIndex]),
                imageUrl = (cells.getOrNull(imageIndex) as? CellValue.Text)?.value,
                fields = fieldIndices.map { index ->
                    CsvFieldUi(label = table.columns[index].name, value = formatters[index](cells[index]))
                }
            )
        }
        return CsvListUiState.Content(items)
    }

    fun toErrorState(error: CsvLoadError): CsvListUiState.Error = when (error) {
        CsvLoadError.Network -> CsvListUiState.Error(R.string.error_network)
        is CsvLoadError.Server -> CsvListUiState.Error(R.string.error_server, listOf(error.statusCode))
        is CsvLoadError.MalformedFile -> CsvListUiState.Error(R.string.error_malformed_file, listOf(error.line))
    }

    private fun cellFormatter(table: CsvTable, columnIndex: Int): (CellValue) -> String {
        val hasTimeOfDay = table.columns[columnIndex].type == ColumnType.DATE &&
            table.rows.any { row ->
                val cell = row[columnIndex]
                cell is CellValue.Date && cell.value.toLocalTime() != LocalTime.MIDNIGHT
            }
        val formatter = if (hasTimeOfDay) dateTimeFormatter else dateFormatter
        return { cell ->
            when (cell) {
                is CellValue.Text -> cell.value
                is CellValue.Integer -> integerFormat.format(cell.value)
                is CellValue.Date -> formatter.format(cell.value)
                CellValue.Empty -> EMPTY_VALUE
            }
        }
    }

    private companion object {
        const val EMPTY_VALUE = "—"
    }
}
