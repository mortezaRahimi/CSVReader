package com.mortex.csvreader.domain.model

import java.time.LocalDateTime

sealed interface CellValue {
    data class Text(val value: String) : CellValue

    data class Integer(val value: Long) : CellValue

    data class Date(val value: LocalDateTime) : CellValue

    data object Empty : CellValue
}
