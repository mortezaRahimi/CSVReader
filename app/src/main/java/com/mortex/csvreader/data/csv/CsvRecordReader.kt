package com.mortex.csvreader.data.csv

import java.io.Reader

internal class CsvRecordReader(private val reader: Reader, private val delimiter: Char) {

    private enum class State { FIELD_START, UNQUOTED, QUOTED, AFTER_QUOTE }

    private val buffer = CharArray(BUFFER_SIZE)
    private var bufferLength = 0
    private var position = 0
    private var atStartOfInput = true
    private var previousWasCarriageReturn = false
    private var skipNextLineFeed = false
    private var line = 1
    private val field = StringBuilder()

    var recordStartLine = 1
        private set

    var isMalformed = false
        private set

    fun nextRecord(): List<String>? {
        val fields = ArrayList<String>()
        var state = State.FIELD_START
        var hasContent = false
        var quoteStartLine = line
        recordStartLine = line
        isMalformed = false

        while (true) {
            val code = read()
            if (code == END_OF_INPUT) {
                if (state == State.QUOTED) throw CsvParseException(quoteStartLine, "Unterminated quoted field")
                if (!hasContent) return null
                fields += takeField()
                return fields
            }
            val char = code.toChar()
            when (state) {
                State.FIELD_START -> when (char) {
                    QUOTE -> {
                        state = State.QUOTED
                        quoteStartLine = line
                        hasContent = true
                    }

                    delimiter -> {
                        fields += takeField()
                        hasContent = true
                    }

                    CARRIAGE_RETURN, LINE_FEED -> {
                        endLine(char)
                        if (hasContent) {
                            fields += takeField()
                            return fields
                        }
                        recordStartLine = line
                    }

                    else -> {
                        field.append(char)
                        state = State.UNQUOTED
                        hasContent = true
                    }
                }

                State.UNQUOTED -> when (char) {
                    delimiter -> {
                        fields += takeField()
                        state = State.FIELD_START
                    }

                    CARRIAGE_RETURN, LINE_FEED -> {
                        endLine(char)
                        fields += takeField()
                        return fields
                    }

                    else -> field.append(char)
                }

                State.QUOTED -> if (char == QUOTE) state = State.AFTER_QUOTE else field.append(char)

                State.AFTER_QUOTE -> when (char) {
                    QUOTE -> {
                        field.append(QUOTE)
                        state = State.QUOTED
                    }

                    delimiter -> {
                        fields += takeField()
                        state = State.FIELD_START
                    }

                    CARRIAGE_RETURN, LINE_FEED -> {
                        endLine(char)
                        fields += takeField()
                        return fields
                    }

                    else -> {
                        skipRestOfLine()
                        field.setLength(0)
                        isMalformed = true
                        return fields
                    }
                }
            }
        }
    }

    private fun read(): Int {
        while (true) {
            if (position == bufferLength) {
                bufferLength = reader.read(buffer).coerceAtLeast(0)
                position = 0
                if (bufferLength == 0) return END_OF_INPUT
            }
            val char = buffer[position++]
            val skip = skipNextLineFeed && char == LINE_FEED
            skipNextLineFeed = false
            trackLine(char)
            if (atStartOfInput) {
                atStartOfInput = false
                if (char == BYTE_ORDER_MARK) continue
            }
            if (!skip) return char.code
        }
    }

    private fun skipRestOfLine() {
        while (true) {
            val code = read()
            if (code == END_OF_INPUT) return
            val char = code.toChar()
            if (char == CARRIAGE_RETURN || char == LINE_FEED) {
                endLine(char)
                return
            }
        }
    }

    private fun trackLine(char: Char) {
        if (char == CARRIAGE_RETURN || (char == LINE_FEED && !previousWasCarriageReturn)) line++
        previousWasCarriageReturn = char == CARRIAGE_RETURN
    }

    private fun endLine(terminator: Char) {
        skipNextLineFeed = terminator == CARRIAGE_RETURN
    }

    private fun takeField(): String = field.toString().also { field.setLength(0) }

    private companion object {
        const val BUFFER_SIZE = 8 * 1024
        const val END_OF_INPUT = -1
        const val QUOTE = '"'
        const val CARRIAGE_RETURN = '\r'
        const val LINE_FEED = '\n'
        const val BYTE_ORDER_MARK = '\uFEFF'
    }
}
