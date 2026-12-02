package com.example.dapp.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.dapp.AppState
import com.example.dapp.BuildConfig
import com.example.dapp.data.TokenBalance
import com.example.dapp.solana.Amount
import com.example.dapp.ui.*

@Composable
fun HomeScreen(app: AppState, onSend: (TokenBalance?) -> Unit, onSign: () -> Unit, onSettings: () -> Unit) = Page(app.sol?.let { Amount.format(it, 9) + " SOL" } ?: "Loading…") {
    Text("${short(app.wallet.address.orEmpty())} · ${app.wallet.cluster.label}", color = MaterialTheme.colorScheme.onSurfaceVariant)
    app.note?.let { Text(it) }
    BigButton("Send SOL", app.sol != null) { onSend(null) }
    if (!BuildConfig.STORE) OutlineButton("Get 1 test SOL", !app.busy) { app.airdrop() }
    OutlineButton("Sign a message") { onSign() }
    OutlineButton("Settings") { onSettings() }
    Text("Tokens", style = MaterialTheme.typography.titleLarge)
    if (app.tokens.isEmpty()) Text("No tokens yet")
    app.tokens.forEach { t -> TextButton({ onSend(t) }) { Text("${short(t.mint)}   ${Amount.format(t.raw, t.decimals)}") } }
}
