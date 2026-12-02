package com.example.dapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.dapp.tx.TxState

/** A screen with a title and an optional back button. */
@Composable
fun Page(title: String, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (onBack != null) TextButton(onBack) { Text("Back") }
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
    }
}

@Composable
fun BigButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) { Text(text) }

@Composable
fun OutlineButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) { Text(text) }

/** Shows how a transaction is going, in plain words. */
@Composable
fun TxStatus(s: TxState?) {
    val (title, body) = when (s) {
        null -> return
        is TxState.Working -> s.text to null
        is TxState.Done -> "Done" to s.signature
        is TxState.Cancelled -> "Cancelled" to s.text
        is TxState.Failed -> "Didn't work" to s.text
        is TxState.Unsure -> "Check first" to s.text
    }
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(if (s is TxState.Failed) colors.errorContainer else colors.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (s is TxState.Working) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (body != null) Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

fun short(address: String) = if (address.length < 12) address else address.take(4) + "…" + address.takeLast(4)
