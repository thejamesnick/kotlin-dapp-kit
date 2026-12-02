package com.example.dapp.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.dapp.AppState
import com.example.dapp.data.Cluster
import com.example.dapp.ui.*

@Composable
fun SettingsScreen(app: AppState, onBack: () -> Unit) = Page("Settings", onBack) {
    val w = app.wallet
    Text("Wallet", style = MaterialTheme.typography.titleLarge)
    Text(w.address.orEmpty())
    if (w.accounts.size > 1) w.accounts.forEach { a -> Choice("${a.label ?: "Account"}  ${short(a.address)}", a.address == w.address, !app.busy) { w.choose(a); app.clear() } }
    OutlineButton("Use another wallet or account", !app.busy) { app.switchWallet() }
    OutlineButton("Disconnect", !app.busy) { w.disconnect(); app.clear(); onBack() }
    app.note?.let { Text(it) }
    ClusterPicker(app)
}

@Composable
fun ClusterPicker(app: AppState) {
    if (Cluster.available.size < 2) return
    Text("Network", style = MaterialTheme.typography.titleLarge)
    Cluster.available.forEach { c -> Choice(c.label, c == app.wallet.cluster, !app.busy) { app.wallet.use(c); app.clear() } }
}

@Composable
private fun Choice(text: String, on: Boolean, enabled: Boolean, pick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(enabled, onClick = pick), verticalAlignment = Alignment.CenterVertically) { RadioButton(on, null); Text("  $text") }
