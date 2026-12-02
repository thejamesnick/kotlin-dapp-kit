package com.example.dapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.example.dapp.data.TokenBalance
import com.example.dapp.ui.DappTheme
import com.example.dapp.ui.screens.*
import com.example.dapp.wallet.Wallet

/** The app's pages. Add yours here, then handle it in the `when` below. */
sealed interface Screen {
    data object Home : Screen
    data class Send(val token: TokenBalance?) : Screen
    data object Sign : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = AppState(Wallet(this), lifecycleScope)
        setContent {
            DappTheme {
                Surface(Modifier.fillMaxSize()) {
                    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
                    val home = { app.tx = null; app.note = null; screen = Screen.Home }
                    LaunchedEffect(app.wallet.address, app.wallet.cluster) { app.refresh() }
                    BackHandler(screen != Screen.Home) { home() }
                    if (app.wallet.address == null) ConnectScreen(app)
                    else when (val s = screen) {
                        Screen.Home -> HomeScreen(app, { screen = Screen.Send(it) }, { screen = Screen.Sign }, { screen = Screen.Settings })
                        is Screen.Send -> SendScreen(app, s.token, home)
                        Screen.Sign -> SignScreen(app, home)
                        Screen.Settings -> SettingsScreen(app, home)
                    }
                }
            }
        }
    }
}
