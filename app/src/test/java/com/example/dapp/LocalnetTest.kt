package com.example.dapp

import com.example.dapp.data.Rpc
import com.example.dapp.solana.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeNotNull
import org.junit.Test

/** Real checks against tools/localnet.sh. Skipped unless KIT_OWNER is set (see docs/testing.md). */
class LocalnetTest {
    private val rpc = Rpc(System.getenv("KIT_RPC") ?: "http://localhost:8899")
    private val to = Base58.encode(ByteArray(32) { 9 })

    @Test fun networkAcceptsOurTransactions() = runBlocking {
        val me = System.getenv("KIT_OWNER"); assumeNotNull(me)
        assertTrue(rpc.balance(me!!) > 0)
        val sol = rpc.simulate(Transaction.build(me, listOf(Instructions.computeLimit(50_000), Instructions.transferSol(me, to, 10_000_000)), rpc.blockhash()))
        assertNull(sol.error, sol.error)
        assertNotNull("too much must fail", rpc.simulate(Transaction.build(me, listOf(Instructions.transferSol(me, to, Long.MAX_VALUE / 2)), rpc.blockhash())).error)
        rpc.tokens(me).forEach { t ->
            val ix = listOf(Instructions.createTokenAccount(me, to, t.mint, t.program),
                Instructions.transferToken(t.account, t.mint, Pda.tokenAccount(to, t.mint, t.program), me, 1, t.decimals, t.program))
            val r = rpc.simulate(Transaction.build(me, ix, rpc.blockhash()))
            assertNull("${t.program}: ${r.error}", r.error)
        }
        assertTrue("add a token of each kind first", rpc.tokens(me).map { it.program }.toSet().size == 2)
    }
}
