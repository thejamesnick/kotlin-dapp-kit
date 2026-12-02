package com.example.dapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.dapp.data.Rpc
import com.example.dapp.data.RpcException
import com.example.dapp.data.TokenBalance
import com.example.dapp.solana.*
import com.example.dapp.tx.Sender
import com.example.dapp.tx.TxState
import com.example.dapp.wallet.Wallet
import com.example.dapp.wallet.WalletException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Everything the screens share. [scope] outlives a screen, so closing one never loses a transaction. */
class AppState(val wallet: Wallet, private val scope: CoroutineScope) {
    var sol by mutableStateOf<Long?>(null); private set
    var tokens by mutableStateOf<List<TokenBalance>>(emptyList()); private set
    var tx by mutableStateOf<TxState?>(null)
    var busy by mutableStateOf(false); private set
    var note by mutableStateOf<String?>(null)
    private val sender = Sender(wallet)
    private val rpc get() = Rpc(wallet.cluster.rpc)

    suspend fun refresh() {
        val who = wallet.address ?: run { sol = null; tokens = emptyList(); return }
        val where = wallet.cluster
        try {
            val s = rpc.balance(who); val t = rpc.tokens(who)
            // The user may have switched while we were loading.
            if (who == wallet.address && where == wallet.cluster) { sol = s; tokens = t; note = null }
        } catch (e: RpcException) { note = e.message }
    }

    fun clear() { sol = null; tokens = emptyList(); tx = null; note = null }

    private fun work(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch { try { block() } catch (e: WalletException) { note = e.message } catch (e: RpcException) { note = e.message } finally { busy = false } }
    }

    fun connect() = work { wallet.connect(); clear(); refresh() }
    fun switchWallet() = work { wallet.switch(); clear(); refresh() }

    fun sendSol(to: String, lamports: Long) = transact { me -> listOf(Instructions.transferSol(me, to, lamports)) }

    fun sendToken(t: TokenBalance, to: String, raw: Long) = transact { me ->
        val dest = Pda.tokenAccount(to, t.mint, t.program)
        // Makes the receiver's token account when it's missing. The sender pays for that.
        listOf(Instructions.createTokenAccount(me, to, t.mint, t.program), Instructions.transferToken(t.account, t.mint, dest, me, raw, t.decimals, t.program))
    }

    private fun transact(build: (String) -> List<Instruction>) = work {
        val me = wallet.address ?: return@work
        sender.run(me, build(me)) { tx = it }
        refresh()
    }

    fun airdrop() = work {
        val sig = rpc.airdrop(wallet.address ?: return@work, 1_000_000_000)
        note = if (rpc.wait(sig, 30_000) == Rpc.Landed.YES) "1 test SOL arrived" else "The faucet didn't confirm. Try faucet.solana.com"
        val n = note; refresh(); note = n
    }

    fun signMessage(text: String) = work { note = "Signature: " + Base58.encode(wallet.signMessage(wallet.address ?: return@work, text)) }
}
