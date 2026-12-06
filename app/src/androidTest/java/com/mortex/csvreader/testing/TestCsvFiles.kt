package com.mortex.csvreader.testing

object TestCsvFiles {

    val issues: String by lazy {
        TestCsvFiles::class.java.classLoader!!.getResourceAsStream("issues.csv")!!.use {
            it.readBytes().decodeToString()
        }
    }

    const val SEMICOLON_WITH_LINE_BREAK_AND_EMPTY_CELLS =
        "Name;Note;Count\r\nAnna;\"first line\nsecond line\";7\r\nBram;;\r\n"

    const val WITH_MALFORMED_ROW = "Name,City\nAnna,Utrecht\nBroken\nBram,Delft"

    const val WITHOUT_VALID_ROWS = "a,b\n1\n2,3,4"
}
