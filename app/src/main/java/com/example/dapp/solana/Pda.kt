package com.example.dapp.solana

import java.math.BigInteger
import java.security.MessageDigest

/** Program-derived addresses, including a wallet's token account address. */
object Pda {
    private val P = BigInteger.TWO.pow(255) - BigInteger.valueOf(19)
    private val D = (BigInteger.valueOf(-121665) * BigInteger.valueOf(121666).modInverse(P)).mod(P)

    /** Is this a point on the ed25519 curve? A PDA must NOT be. */
    fun onCurve(key: ByteArray): Boolean {
        val le = key.copyOf(); val sign = (le[31].toInt() and 0x80) != 0
        le[31] = (le[31].toInt() and 0x7f).toByte()
        val y = BigInteger(1, le.reversedArray())
        if (y >= P) return false
        val y2 = (y * y).mod(P)
        val x2 = ((y2 - BigInteger.ONE) * (D * y2 + BigInteger.ONE).modInverse(P)).mod(P)
        if (x2.signum() == 0) return !sign
        return x2.modPow((P - BigInteger.ONE) / BigInteger.TWO, P) == BigInteger.ONE
    }

    fun find(seeds: List<ByteArray>, program: String): String {
        for (bump in 255 downTo 0) {
            val h = MessageDigest.getInstance("SHA-256")
            seeds.forEach(h::update)
            h.update(bump.toByte()); h.update(Base58.decode(program)); h.update("ProgramDerivedAddress".toByteArray())
            val key = h.digest()
            if (!onCurve(key)) return Base58.encode(key)
        }
        error("No address found")
    }

    fun tokenAccount(owner: String, mint: String, tokenProgram: String) =
        find(listOf(owner, tokenProgram, mint).map(Base58::decode), Programs.ATA)
}
