package com.example.dapp.data

import com.example.dapp.solana.Programs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

/** [lost] = no clear answer came back, so a request may still have arrived. */
class RpcException(message: String, val lost: Boolean = false) : Exception(message)

data class TokenBalance(val account: String, val mint: String, val program: String, val raw: Long, val decimals: Int)

/** The Solana calls an app usually needs. No key or wallet code in here. */
class Rpc(private val url: String) {
    private suspend fun call(method: String, vararg params: Any): Any = withContext(Dispatchers.IO) {
        val c = try { URL(url).openConnection() as HttpURLConnection } catch (e: Exception) { throw RpcException("Bad RPC address") }
        try {
            c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 8_000; c.readTimeout = 15_000
            c.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", JSONArray(params.toList()))
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val text = (if (c.responseCode in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(text) }.getOrElse { throw RpcException("Network error ${c.responseCode}", lost = true) }
            json.optJSONObject("error")?.let { throw RpcException(it.optString("message", "RPC error")) }
            json.get("result")
        } catch (e: java.io.IOException) { throw RpcException("Can't reach the network", lost = true) } finally { c.disconnect() }
    }

    private fun confirmed() = JSONObject().put("commitment", "confirmed")
    private fun value(r: Any) = (r as JSONObject)

    suspend fun balance(owner: String): Long = value(call("getBalance", owner, confirmed())).getLong("value")
    suspend fun blockhash(): String = value(call("getLatestBlockhash", confirmed())).getJSONObject("value").getString("blockhash")
    suspend fun accountExists(key: String): Boolean = !value(call("getAccountInfo", key, confirmed().put("encoding", "base64"))).isNull("value")

    suspend fun tokens(owner: String): List<TokenBalance> = listOf(Programs.TOKEN, Programs.TOKEN_2022).flatMap { p ->
        val list = value(call("getTokenAccountsByOwner", owner, JSONObject().put("programId", p), confirmed().put("encoding", "jsonParsed"))).getJSONArray("value")
        (0 until list.length()).map { list.getJSONObject(it) }.mapNotNull { o ->
            val info = o.getJSONObject("account").getJSONObject("data").getJSONObject("parsed").getJSONObject("info")
            val amt = info.getJSONObject("tokenAmount")
            // Balances too big for a Long are left out rather than shown wrong.
            val raw = amt.getString("amount").toLongOrNull() ?: return@mapNotNull null
            TokenBalance(o.getString("pubkey"), info.getString("mint"), p, raw, amt.getInt("decimals")).takeIf { raw > 0 }
        }
    }

    class Simulation(val error: String?, val units: Long?)
    suspend fun simulate(tx: ByteArray): Simulation {
        val v = value(call("simulateTransaction", b64(tx), JSONObject().put("encoding", "base64").put("sigVerify", false)
            .put("replaceRecentBlockhash", true).put("commitment", "confirmed"))).getJSONObject("value")
        return Simulation(if (v.isNull("err")) null else v.get("err").toString(), v.optLong("unitsConsumed").takeIf { it > 0 })
    }

    suspend fun send(signed: ByteArray): String =
        call("sendTransaction", b64(signed), JSONObject().put("encoding", "base64").put("preflightCommitment", "confirmed")) as String

    enum class Landed { YES, FAILED, NOT_YET }
    suspend fun wait(signature: String, ms: Long): Landed {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) {
            // A failed check doesn't mean a failed transaction, so keep looking.
            val s = runCatching { value(call("getSignatureStatuses", JSONArray().put(signature))).getJSONArray("value").optJSONObject(0) }.getOrNull()
            if (s != null && !s.isNull("err")) return Landed.FAILED
            if (s != null && s.optString("confirmationStatus") in setOf("confirmed", "finalized")) return Landed.YES
            delay(700)
        }
        return Landed.NOT_YET
    }

    /** Localnet and devnet only. Devnet limits this a lot: faucet.solana.com is more reliable. */
    suspend fun airdrop(owner: String, lamports: Long): String = call("requestAirdrop", owner, lamports) as String

    private fun b64(b: ByteArray) = Base64.getEncoder().encodeToString(b)
}
