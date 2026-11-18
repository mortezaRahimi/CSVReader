package com.mortex.csvreader.testing

object TestCsvFiles {

    val issues: String by lazy {
        TestCsvFiles::class.java.classLoader!!.getResourceAsStream("issues.csv")!!.use {
            it.readBytes().decodeToString()
        }
    }

    const val SEMICOLON_WITH_LINE_BREAK_AND_EMPTY_CELLS =
        "Name;Note;Count\r\nAnna;\"first line\nsecond line\";7\r\nBram;;\r\n"

    const val MALFORMED = "a,b\n1,2\n3"
}
