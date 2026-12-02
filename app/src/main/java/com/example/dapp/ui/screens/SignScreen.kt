package com.example.dapp.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.dapp.AppState
import com.example.dapp.ui.*

@Composable
fun SignScreen(app: AppState, onBack: () -> Unit) = Page("Sign a message", onBack) {
    var text by remember { mutableStateOf("Hello Solana") }
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Message") })
    BigButton("Sign", !app.busy && text.isNotBlank()) { app.signMessage(text) }
    app.note?.let { Text(it) }
}
