package com.mortex.csvreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mortex.csvreader.ui.csvlist.CsvListRoute
import com.mortex.csvreader.ui.theme.CsvReaderTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CsvReaderTheme {
                CsvListRoute()
            }
        }
    }
}
