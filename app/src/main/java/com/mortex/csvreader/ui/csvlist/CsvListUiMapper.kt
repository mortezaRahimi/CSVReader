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

class CsvListUiMapper @Inject constructor() {

    fun toUiState(table: CsvTable, locale: Locale): CsvListUiState {
        if (table.columns.isEmpty() || table.rows.isEmpty()) return CsvListUiState.Empty

        val formats = LocaleFormats(locale)
        val imageIndex = table.columns.indexOfFirst { it.type == ColumnType.IMAGE_URL }
        val fieldIndices = table.columns.indices.filter { it != imageIndex }
        val formatters = table.columns.indices.map { index -> cellFormatter(table, index, formats) }

        val items = table.rows.mapIndexed { rowIndex, cells ->
            CsvItemUi(
                id = rowIndex,
                imageUrl = (cells.getOrNull(imageIndex) as? CellValue.Text)?.value,
                fields = fieldIndices.map { index ->
                    CsvFieldUi(label = table.columns[index].name, value = formatters[index](cells[index]))
                }
            )
        }
        return CsvListUiState.Content(items, skippedRows(table.skippedLines))
    }

    fun toErrorState(error: CsvLoadError): CsvListUiState.Error = when (error) {
        CsvLoadError.Network -> CsvListUiState.Error(R.string.error_network)
        is CsvLoadError.Server -> CsvListUiState.Error(R.string.error_server, listOf(error.statusCode))
        is CsvLoadError.MalformedFile -> CsvListUiState.Error(R.string.error_malformed_file, listOf(error.line))
    }

    private fun skippedRows(lines: List<Int>): SkippedRowsUi? {
        if (lines.isEmpty()) return null
        val listed = lines.take(MAX_LISTED_LINES).joinToString(separator = ", ")
        return SkippedRowsUi(
            count = lines.size,
            lines = if (lines.size > MAX_LISTED_LINES) "$listed, …" else listed
        )
    }

    private fun cellFormatter(table: CsvTable, columnIndex: Int, formats: LocaleFormats): (CellValue) -> String {
        val hasTimeOfDay = table.columns[columnIndex].type == ColumnType.DATE &&
            table.rows.any { row ->
                val cell = row[columnIndex]
                cell is CellValue.Date && cell.value.toLocalTime() != LocalTime.MIDNIGHT
            }
        val formatter = if (hasTimeOfDay) formats.dateTime else formats.date
        return { cell ->
            when (cell) {
                is CellValue.Text -> cell.value
                is CellValue.Integer -> formats.integer.format(cell.value)
                is CellValue.Date -> formatter.format(cell.value)
                CellValue.Empty -> EMPTY_VALUE
            }
        }
    }

    private class LocaleFormats(locale: Locale) {
        val integer: NumberFormat = NumberFormat.getIntegerInstance(locale)
        val date: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        val dateTime: DateTimeFormatter =
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
    }

    private companion object {
        const val EMPTY_VALUE = "—"
        const val MAX_LISTED_LINES = 5
    }
}
