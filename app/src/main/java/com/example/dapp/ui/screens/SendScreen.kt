package com.example.dapp.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.dapp.AppState
import com.example.dapp.data.TokenBalance
import com.example.dapp.solana.Amount
import com.example.dapp.solana.Base58
import com.example.dapp.tx.TxState
import com.example.dapp.ui.*

/** [token] null = SOL. */
@Composable
fun SendScreen(app: AppState, token: TokenBalance?, onBack: () -> Unit) = Page(if (token == null) "Send SOL" else "Send ${short(token.mint)}", onBack) {
    var to by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val decimals = token?.decimals ?: 9
    val have = token?.raw ?: app.sol ?: 0
    val raw = Amount.parse(amount, decimals)
    val okTo = Base58.isAddress(to.trim()) && to.trim() != app.wallet.address
    OutlinedTextField(to, { to = it }, Modifier.fillMaxWidth(), label = { Text("To address") }, singleLine = true, isError = to.isNotBlank() && !okTo)
    OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), label = { Text("Amount (you have ${Amount.format(have, decimals)})") },
        singleLine = true, isError = amount.isNotBlank() && (raw == null || raw > have))
    Text(if (token == null) "You also pay a small network fee." else "You pay the network fee. If they've never held this token, you also pay to open their token account.")
    // Sent or unclear: the button stays off, so nobody pays twice by tapping again. Go back to start a new payment.
    val closed = app.tx is TxState.Done || app.tx is TxState.Unsure
    BigButton(if (app.tx is TxState.Done) "Sent" else "Review in wallet", !app.busy && okTo && raw != null && raw <= have && !closed) {
        if (token == null) app.sendSol(to.trim(), raw!!) else app.sendToken(token, to.trim(), raw!!)
    }
    TxStatus(app.tx)
}
