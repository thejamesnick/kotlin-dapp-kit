package com.example.dapp.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.dapp.AppState
import com.example.dapp.ui.*

@Composable
fun ConnectScreen(app: AppState) = Page("Connect your wallet") {
    Text("Network: ${app.wallet.cluster.label}. Your keys stay in your wallet.")
    BigButton(if (app.busy) "Opening your wallet…" else "Connect wallet", !app.busy) { app.connect() }
    app.note?.let { Text(it) }
    ClusterPicker(app)
}
