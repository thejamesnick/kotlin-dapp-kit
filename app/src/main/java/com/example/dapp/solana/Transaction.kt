package com.example.dapp.solana

import java.io.ByteArrayOutputStream

object Programs {
    const val SYSTEM = "11111111111111111111111111111111"
    const val TOKEN = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"
    const val TOKEN_2022 = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb"
    const val ATA = "ATokenGPvbdGVxr1b2hvZbsiqW5xWH25efTNsLJA8knL"
    const val COMPUTE_BUDGET = "ComputeBudget111111111111111111111111111111"
    const val MEMO = "MemoSq4gqABAXKb96qnH8TysNcWxMyWCqXgDLGmfcHr"
}

data class Account(val key: String, val signer: Boolean = false, val writable: Boolean = false)
class Instruction(val program: String, val accounts: List<Account>, val data: ByteArray)

/** Ready-made instructions. Add your own program's here. */
object Instructions {
    fun transferSol(from: String, to: String, lamports: Long) = Instruction(
        Programs.SYSTEM, listOf(Account(from, true, true), Account(to, writable = true)), le(2, 4) + le(lamports, 8))

    /** Makes the receiver's token account if it doesn't exist yet. The payer pays its rent. */
    fun createTokenAccount(payer: String, owner: String, mint: String, tokenProgram: String) = Instruction(
        Programs.ATA,
        listOf(Account(payer, true, true), Account(Pda.tokenAccount(owner, mint, tokenProgram), writable = true),
            Account(owner), Account(mint), Account(Programs.SYSTEM), Account(tokenProgram)),
        byteArrayOf(1))

    fun transferToken(source: String, mint: String, dest: String, owner: String, amount: Long, decimals: Int, tokenProgram: String) = Instruction(
        tokenProgram, listOf(Account(source, writable = true), Account(mint), Account(dest, writable = true), Account(owner, signer = true)),
        byteArrayOf(12) + le(amount, 8) + decimals.toByte())

    fun memo(text: String, signer: String) = Instruction(Programs.MEMO, listOf(Account(signer, signer = true)), text.toByteArray())
    fun computeLimit(units: Int) = Instruction(Programs.COMPUTE_BUDGET, emptyList(), byteArrayOf(2) + le(units.toLong(), 4))

    private fun le(v: Long, n: Int) = ByteArray(n) { (v ushr (8 * it)).toByte() }
}

object Transaction {
    const val MAX_BYTES = 1232

    /** An unsigned version-0 transaction paid for, and signed only, by [payer]. */
    fun build(payer: String, instructions: List<Instruction>, blockhash: String): ByteArray {
        val all = LinkedHashMap<String, Account>()
        fun add(a: Account) { val o = all[a.key]; all[a.key] = Account(a.key, a.signer || o?.signer == true, a.writable || o?.writable == true) }
        add(Account(payer, true, true))
        instructions.forEach { i -> i.accounts.forEach(::add); add(Account(i.program)) }
        val keys = all.values.sortedWith(compareBy({ it.key != payer }, { !it.signer }, { !it.writable }))
        require(keys.count { it.signer } == 1) { "Only the wallet may sign" }
        val at = keys.withIndex().associate { it.value.key to it.index }

        val m = ByteArrayOutputStream()
        m.write(0x80); m.write(1); m.write(0); m.write(keys.count { !it.signer && !it.writable })
        m.compact(keys.size); keys.forEach { m.write(Base58.decode(it.key)) }
        m.write(Base58.decode(blockhash))
        m.compact(instructions.size)
        instructions.forEach { i ->
            m.write(at.getValue(i.program))
            m.compact(i.accounts.size); i.accounts.forEach { m.write(at.getValue(it.key)) }
            m.compact(i.data.size); m.write(i.data)
        }
        m.compact(0)   // no address lookup tables
        val tx = byteArrayOf(1) + ByteArray(64) + m.toByteArray()
        require(tx.size <= MAX_BYTES) { "Transaction is too big" }
        return tx
    }

    private fun ByteArrayOutputStream.compact(v: Int) {
        var n = v
        while (n >= 0x80) { write((n and 0x7f) or 0x80); n = n ushr 7 }
        write(n)
    }
}
