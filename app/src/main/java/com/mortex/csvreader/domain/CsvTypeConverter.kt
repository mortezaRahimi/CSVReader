package com.mortex.csvreader.domain

import com.mortex.csvreader.domain.model.CellValue
import com.mortex.csvreader.domain.model.Column
import com.mortex.csvreader.domain.model.ColumnType
import com.mortex.csvreader.domain.model.CsvTable
import java.net.URI
import java.net.URISyntaxException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.TemporalQuery
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class CsvTypeConverter @Inject constructor(private val zone: ZoneId) {

    suspend fun convert(header: List<String>, rows: List<List<String>>): CsvTable {
        require(rows.all { it.size == header.size }) { "Every row must have ${header.size} fields" }

        val convertedColumns = header.indices.map { index ->
            currentCoroutineContext().ensureActive()
            convertColumn(rows.map { it[index] })
        }
        val columns = header.zip(convertedColumns) { name, converted -> Column(name, converted.type) }
        val tableRows = rows.indices.map { rowIndex -> convertedColumns.map { it.cells[rowIndex] } }
        return CsvTable(columns, tableRows)
    }

    private fun convertColumn(values: List<String>): ConvertedColumn {
        if (values.all(String::isBlank)) return ConvertedColumn(ColumnType.TEXT, values.map { CellValue.Empty })

        return convertAll(values, ColumnType.INTEGER) { parseInteger(it)?.let(CellValue::Integer) }
            ?: convertAll(values, ColumnType.DATE) { parseDate(it)?.let(CellValue::Date) }
            ?: convertAll(values, ColumnType.IMAGE_URL) { value -> value.takeIf(::isImageUrl)?.let(CellValue::Text) }
            ?: ConvertedColumn(
                ColumnType.TEXT,
                values.map {
                    if (it.isBlank()) CellValue.Empty else CellValue.Text(it)
                }
            )
    }

    private inline fun convertAll(
        values: List<String>,
        type: ColumnType,
        convert: (String) -> CellValue?
    ): ConvertedColumn? {
        val cells = ArrayList<CellValue>(values.size)
        for (value in values) {
            cells += if (value.isBlank()) CellValue.Empty else convert(value.trim()) ?: return null
        }
        return ConvertedColumn(type, cells)
    }

    private fun parseInteger(value: String): Long? {
        val digits = value.removePrefix("-").removePrefix("+")
        if (digits.length > 1 && digits.first() == '0') return null
        return value.toLongOrNull()
    }

    private fun parseDate(value: String): LocalDateTime? {
        if (value.length < ISO_DATE_LENGTH || !value.first().isDigit()) return null
        val isoValue = if (value.length > ISO_DATE_LENGTH && value[ISO_DATE_LENGTH] == ' ') {
            value.replaceRange(ISO_DATE_LENGTH, ISO_DATE_LENGTH + 1, "T")
        } else {
            value
        }
        val parsed = try {
            ISO_DATE_OR_DATE_TIME.parseBest(isoValue, OFFSET_DATE_TIME, LOCAL_DATE_TIME, LOCAL_DATE)
        } catch (_: DateTimeParseException) {
            return null
        }
        return when (parsed) {
            is OffsetDateTime -> parsed.atZoneSameInstant(zone).toLocalDateTime()
            is LocalDateTime -> parsed
            is LocalDate -> parsed.atStartOfDay()
            else -> null
        }
    }

    private fun isImageUrl(value: String): Boolean {
        val uri = try {
            URI(value)
        } catch (_: URISyntaxException) {
            return false
        }
        val hasWebScheme = uri.scheme?.lowercase() in WEB_SCHEMES && !uri.host.isNullOrEmpty()
        val extension = uri.path.orEmpty().substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return hasWebScheme && extension in IMAGE_EXTENSIONS
    }

    private class ConvertedColumn(val type: ColumnType, val cells: List<CellValue>)

    private companion object {
        const val ISO_DATE_LENGTH = 10
        val WEB_SCHEMES = setOf("http", "https")
        val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp")
        val OFFSET_DATE_TIME = TemporalQuery(OffsetDateTime::from)
        val LOCAL_DATE_TIME = TemporalQuery(LocalDateTime::from)
        val LOCAL_DATE = TemporalQuery(LocalDate::from)
        val ISO_DATE_OR_DATE_TIME: DateTimeFormatter = DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .append(DateTimeFormatter.ISO_LOCAL_DATE)
            .optionalStart()
            .appendLiteral('T')
            .append(DateTimeFormatter.ISO_LOCAL_TIME)
            .optionalStart()
            .parseLenient()
            .appendOffsetId()
            .toFormatter()
            .withResolverStyle(ResolverStyle.STRICT)
            .withChronology(IsoChronology.INSTANCE)
    }
}
