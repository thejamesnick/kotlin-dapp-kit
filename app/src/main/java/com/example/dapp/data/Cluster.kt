package com.example.dapp.data

import com.example.dapp.BuildConfig

/** Which Solana network. Each keeps its own wallet login. */
enum class Cluster(val label: String, val chain: String, val rpc: String, val walletCanReach: Boolean) {
    /** A validator on your computer (tools/localnet.sh). Wallet apps can't send to it, so the app does. */
    LOCALNET("Localnet", "solana:localnet", "http://localhost:8899", false),
    DEVNET("Devnet", "solana:devnet", "https://api.devnet.solana.com", true),
    MAINNET("Mainnet", "solana:mainnet", BuildConfig.MAINNET_RPC, true);

    companion object {
        /** Store builds are mainnet only. Other builds can't touch real money. */
        val available: List<Cluster> get() = if (BuildConfig.STORE) listOf(MAINNET) else listOf(DEVNET, LOCALNET)
    }
}
