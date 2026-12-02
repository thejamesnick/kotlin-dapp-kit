package com.example.dapp.tx

import com.example.dapp.data.Rpc
import com.example.dapp.data.RpcException
import com.example.dapp.solana.Instruction
import com.example.dapp.solana.Instructions
import com.example.dapp.solana.Transaction
import com.example.dapp.wallet.Wallet
import com.example.dapp.wallet.WalletException

sealed interface TxState {
    data class Working(val text: String) : TxState
    data class Done(val signature: String) : TxState
    data class Cancelled(val text: String = "You cancelled. Nothing was sent.") : TxState
    /** It definitely didn't happen. [signature] is set when it ran on chain and failed (the network fee was used). */
    data class Failed(val text: String, val signature: String? = null) : TxState
    /** We can't tell. Tell the user to check before trying again. */
    data class Unsure(val text: String, val signature: String? = null) : TxState
}

/** Every transaction takes the same safe path: build, dry run, approve, send, confirm. */
class Sender(private val wallet: Wallet) {
    suspend fun run(owner: String, instructions: List<Instruction>, onState: (TxState) -> Unit): TxState {
        val rpc = Rpc(wallet.cluster.rpc)
        var sent: String? = null
        var sending = false
        val end = try {
            onState(TxState.Working("Checking…"))
            val dry = rpc.simulate(Transaction.build(owner, instructions, rpc.blockhash()))
            if (dry.error != null) TxState.Failed(explain(dry.error) + " Nothing was sent.")
            else {
                val limit = dry.units?.let { listOf(Instructions.computeLimit((it * 12 / 10 + 1_000).coerceAtMost(1_400_000).toInt())) }.orEmpty()
                val tx = Transaction.build(owner, limit + instructions, rpc.blockhash())
                onState(TxState.Working("Approve in your wallet"))
                val ok = wallet.approve(owner, tx)
                onState(TxState.Working("Confirming…"))
                sending = true
                sent = ok.signature ?: rpc.send(ok.signed!!)
                when (rpc.wait(sent, 90_000)) {
                    Rpc.Landed.YES -> TxState.Done(sent)
                    Rpc.Landed.FAILED -> TxState.Failed("It failed on the network. Only the network fee was used.", sent)
                    Rpc.Landed.NOT_YET -> TxState.Unsure("It isn't confirmed yet. Check before trying again.", sent)
                }
            }
        } catch (e: WalletException) {
            when {
                e.declined -> TxState.Cancelled()
                e.unsure -> TxState.Unsure("${e.message}. It may have been sent: check your wallet before trying again.")
                else -> TxState.Failed("${e.message} Nothing was sent.")
            }
        } catch (e: RpcException) {
            // A lost connection while sending tells us nothing: it may have arrived.
            if (sending && e.lost) TxState.Unsure("The connection dropped while sending. Check your balance before trying again.", sent)
            else TxState.Failed((e.message ?: "Network error") + ". Nothing was sent.")
        } catch (e: IllegalArgumentException) {
            TxState.Failed(e.message ?: "Couldn't build it")
        }
        onState(end)
        return end
    }

    companion object {
        fun explain(raw: String) = when {
            raw.contains("AccountNotFound") || raw.contains("InsufficientFunds", true) || raw.contains("\"Custom\":1}") -> "Not enough balance."
            raw.contains("BlockhashNotFound") -> "It took too long."
            else -> "This transaction would fail."
        }
    }
}
