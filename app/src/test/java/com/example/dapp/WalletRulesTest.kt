package com.example.dapp

import com.example.dapp.wallet.WalletRules
import org.junit.Assert.*
import org.junit.Test

class WalletRulesTest {
    private val sign = listOf("solana:signTransactions")

    @Test fun walletSendsWhenItCan() { assertTrue(WalletRules.walletSends(true, true, sign)); assertTrue(WalletRules.walletSends(true, null, emptyList())) }
    @Test fun olderWalletsOnlySign() = assertFalse(WalletRules.walletSends(true, false, sign))
    @Test fun localnetOnlySigns() = assertFalse(WalletRules.walletSends(false, true, emptyList()))
    @Test fun keepsTheChosenAccount() { assertEquals("B", WalletRules.pickAccount("B", listOf("A", "B"))); assertEquals("A", WalletRules.pickAccount("Z", listOf("A"))); assertNull(WalletRules.pickAccount("A", emptyList())) }
    @Test fun neverSignsWithAnotherAccount() { assertFalse(WalletRules.canSign("B", listOf("A"))); assertTrue(WalletRules.canSign("A", listOf("A"))) }
}
