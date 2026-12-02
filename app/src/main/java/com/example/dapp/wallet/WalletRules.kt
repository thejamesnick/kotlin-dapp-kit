package com.example.dapp.wallet

/** Wallet decisions with no Android in them, so they can be tested. */
object WalletRules {
    const val METHOD_NOT_FOUND = -32601

    /** MWA 2.0 wallets must support sign-and-send. Only-sign is for localnet and for older wallets. */
    fun walletSends(canReach: Boolean, supportsSend: Boolean?, features: List<String>) =
        canReach && !(supportsSend == false && "solana:signTransactions" in features)

    fun pickAccount(chosen: String?, offered: List<String>) = chosen?.takeIf { it in offered } ?: offered.firstOrNull()

    /** A transaction may only be approved by the account it was built for. */
    fun canSign(owner: String?, offered: List<String>) = owner == null || owner in offered
}
