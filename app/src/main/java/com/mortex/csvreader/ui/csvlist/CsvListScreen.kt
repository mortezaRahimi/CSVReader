package com.mortex.csvreader.ui.csvlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mortex.csvreader.R
import com.mortex.csvreader.ui.theme.CsvReaderTheme

@Composable
fun CsvListRoute(viewModel: CsvListViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    LaunchedEffect(viewModel, locale) { viewModel.onLocaleChanged(locale) }
    CsvListScreen(state = state, onRetry = viewModel::retry)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvListScreen(state: CsvListUiState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }
    ) { innerPadding ->
        when (state) {
            CsvListUiState.Loading -> CenteredBox(innerPadding) {
                CircularProgressIndicator(modifier = Modifier.testTag(CsvListTestTags.LOADING))
            }

            CsvListUiState.Empty -> CenteredBox(innerPadding) {
                Text(text = stringResource(R.string.empty_file), textAlign = TextAlign.Center)
            }

            is CsvListUiState.Error -> CenteredBox(innerPadding) {
                ErrorContent(state = state, onRetry = onRetry)
            }

            is CsvListUiState.Content -> CsvItemList(
                items = state.items,
                skippedRows = state.skippedRows,
                contentPadding = innerPadding
            )
        }
    }
}

@Composable
private fun CsvItemList(items: List<CsvItemUi>, skippedRows: SkippedRowsUi?, contentPadding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(CsvListTestTags.LIST),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (skippedRows != null) {
            item(key = SKIPPED_ROWS_KEY) { SkippedRowsNotice(skippedRows) }
        }
        items(items = items, key = CsvItemUi::id) { item -> CsvItemCard(item) }
    }
}

@Composable
private fun SkippedRowsNotice(skippedRows: SkippedRowsUi) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag(CsvListTestTags.SKIPPED_ROWS),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Text(
            text = pluralStringResource(
                R.plurals.skipped_rows,
                skippedRows.count,
                skippedRows.count,
                skippedRows.lines
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
    }
}

private const val SKIPPED_ROWS_KEY = "skipped_rows"

@Composable
private fun ErrorContent(state: CsvListUiState.Error, onRetry: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(state.messageRes, *state.messageArgs.toTypedArray()),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
private fun CenteredBox(contentPadding: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Preview
@Composable
private fun CsvListScreenErrorPreview() {
    CsvReaderTheme {
        CsvListScreen(state = CsvListUiState.Error(R.string.error_server, listOf(503)), onRetry = {})
    }
}
