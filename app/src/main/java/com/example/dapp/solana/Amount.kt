package com.example.dapp.solana

import java.math.BigDecimal

/** Money as whole base units (lamports for SOL). Never do money maths with Double. */
object Amount {
    /** "0.1" with 9 decimals becomes 100000000. Null when it isn't a valid positive amount. */
    fun parse(text: String, decimals: Int): Long? = runCatching {
        if (!Regex("""\d{1,18}(\.\d{0,18})?|\.\d{1,18}""").matches(text.trim())) return null
        BigDecimal(text.trim()).movePointRight(decimals).longValueExact().takeIf { it > 0 }
    }.getOrNull()

    fun format(raw: Long, decimals: Int): String = BigDecimal.valueOf(raw, decimals).stripTrailingZeros().toPlainString()
}
