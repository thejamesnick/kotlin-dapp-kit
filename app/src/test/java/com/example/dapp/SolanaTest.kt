package com.example.dapp

import com.example.dapp.solana.*
import org.junit.Assert.*
import org.junit.Test

class SolanaTest {
    private val me = "GjJyeC1r2RgkuoCWMyPYkCWSGSGLcz266EaAkLA27AhL"
    private val usdc = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    private val hash = Base58.encode(ByteArray(32) { 7 })

    @Test fun base58() {
        assertEquals(me, Base58.encode(Base58.decode(me)))
        assertEquals(Programs.SYSTEM, Base58.encode(ByteArray(32)))
        assertTrue(Base58.isAddress(me)); assertFalse(Base58.isAddress("0OIl")); assertFalse(Base58.isAddress(me.dropLast(6)))
    }

    /** Expected value comes from the Solana CLI. */
    @Test fun tokenAccountMatchesSolana() = assertEquals("6PzgjJsg9AobKikSyTbjM3HMDXX8gUMcLgpD5pEVSPqQ", Pda.tokenAccount(me, usdc, Programs.TOKEN))

    @Test fun amountsAreExact() {
        assertEquals(100_000_000L, Amount.parse("0.1", 9)); assertEquals(1L, Amount.parse("0.000000001", 9))
        listOf("0", "-1", "abc", "", "1e9", "1.2.3", "0.0000000001", "99999999999999").forEach { assertNull(it, Amount.parse(it, 9)) }
        assertEquals("1.5", Amount.format(1_500_000_000, 9)); assertEquals("0", Amount.format(0, 9)); assertEquals("10", Amount.format(10_000_000, 6))
    }

    @Test fun payerIsFirstAndOnlySigner() {
        val tx = Transaction.build(me, listOf(Instructions.transferSol(me, usdc, 5)), hash)
        assertEquals(1, tx[0].toInt()); assertEquals(0x80, tx[65].toInt() and 0xff); assertEquals(1, tx[66].toInt())
        assertEquals(me, Base58.encode(tx.copyOfRange(70, 102)))
    }

    @Test(expected = IllegalArgumentException::class) fun refusesASecondSigner() {
        Transaction.build(me, listOf(Instructions.transferSol(usdc, me, 5)), hash)
    }

    @Test(expected = IllegalArgumentException::class) fun refusesTooBig() {
        Transaction.build(me, listOf(Instructions.memo("x".repeat(1300), me)), hash)
    }
}
