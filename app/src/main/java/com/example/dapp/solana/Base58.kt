package com.example.dapp.solana

import java.math.BigInteger

object Base58 {
    private const val ABC = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private val B = BigInteger.valueOf(58)

    fun encode(bytes: ByteArray): String {
        var n = BigInteger(1, bytes)
        val out = StringBuilder()
        while (n.signum() > 0) { val (q, r) = n.divideAndRemainder(B); out.append(ABC[r.toInt()]); n = q }
        repeat(bytes.takeWhile { it == 0.toByte() }.size) { out.append('1') }
        return out.reverse().toString()
    }

    /** Throws IllegalArgumentException on a bad character. */
    fun decode(s: String): ByteArray {
        var n = BigInteger.ZERO
        for (c in s) { val i = ABC.indexOf(c); require(i >= 0) { "Not base58" }; n = n.multiply(B).add(BigInteger.valueOf(i.toLong())) }
        val body = if (n.signum() == 0) ByteArray(0) else n.toByteArray().let { if (it[0] == 0.toByte()) it.copyOfRange(1, it.size) else it }
        return ByteArray(s.takeWhile { it == '1' }.length) + body
    }

    fun isAddress(s: String) = s.length in 32..44 && runCatching { decode(s).size == 32 }.getOrDefault(false)
}
