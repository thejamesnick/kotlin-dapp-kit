package com.example.dapp.wallet

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.dapp.BuildConfig
import com.example.dapp.R
import com.example.dapp.data.Cluster
import com.example.dapp.solana.Base58
import com.solana.mobilewalletadapter.clientlib.protocol.JsonRpc20Client
import com.solana.mobilewalletadapter.clientlib.protocol.MobileWalletAdapterClient
import com.solana.mobilewalletadapter.clientlib.scenario.LocalAssociationIntentCreator
import com.solana.mobilewalletadapter.clientlib.scenario.LocalAssociationScenario
import com.solana.mobilewalletadapter.clientlib.scenario.Scenario
import com.solana.mobilewalletadapter.common.ProtocolContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** [unsure] = it failed while the wallet was sending, so it may still land. Never say "nothing was spent" then. */
class WalletException(message: String, val declined: Boolean = false, val unsure: Boolean = false) : Exception(message)

data class WalletAccount(val address: String, val label: String?)

/** Talks to any wallet app that supports Mobile Wallet Adapter. Keys never leave the wallet. */
class Wallet(private val activity: Activity) {
    private val prefs = activity.getSharedPreferences("wallet", Context.MODE_PRIVATE)
    private val one = Mutex()   // one wallet screen at a time

    var cluster by mutableStateOf(Cluster.available.firstOrNull { it.name == prefs.getString("cluster", null) } ?: Cluster.available.first()); private set
    var address by mutableStateOf<String?>(null); private set
    var accounts by mutableStateOf<List<WalletAccount>>(emptyList()); private set
    private var token: String? = null

    init { load() }

    private fun load() {
        address = prefs.getString("address_$cluster", null)
        token = prefs.getString("token_$cluster", null)
        val a = JSONArray(prefs.getString("accounts_$cluster", "[]"))
        accounts = (0 until a.length()).map { a.getJSONObject(it) }.map { WalletAccount(it.getString("a"), it.optString("l").ifBlank { null }) }
    }

    fun use(c: Cluster) { cluster = c; prefs.edit().putString("cluster", c.name).apply(); load() }

    fun choose(account: WalletAccount) {
        if (account !in accounts) return
        address = account.address
        prefs.edit().putString("address_$cluster", account.address).apply()
    }

    suspend fun connect() = session(owner = null, fresh = false) { }
    /** Pick another wallet or account. Backing out keeps the current one. */
    suspend fun switch() = session(owner = null, fresh = true) { }

    fun disconnect() {
        prefs.edit().remove("address_$cluster").remove("token_$cluster").remove("accounts_$cluster").apply()
        load()
    }

    /** Exactly one is set: [signed] means the app must send it, [signature] means the wallet already did. */
    class Approved(val signed: ByteArray?, val signature: String?)

    /** Ask the wallet to approve one transaction that was built for [owner]. */
    suspend fun approve(owner: String, tx: ByteArray): Approved = session(owner, fresh = false) { client ->
        val caps = runCatching { client.capabilities.get(10, TimeUnit.SECONDS) }.getOrNull()
        val sendFirst = WalletRules.walletSends(cluster.walletCanReach, caps?.supportsSignAndSendTransactions, caps?.supportedOptionalFeatures?.toList().orEmpty())
        fun ask(send: Boolean): Approved = try {
            if (!send) Approved(client.signTransactions(arrayOf(tx)).get().signedPayloads.first(), null)
            else Approved(null, Base58.encode(client.signAndSendTransactions(arrayOf(tx), null).get().signatures.first()))
        } catch (e: ExecutionException) {
            // Signed but the wallet couldn't send it: keep the signature and look it up on chain.
            val sig = (e.cause as? MobileWalletAdapterClient.NotSubmittedException)?.signatures?.firstOrNull()
            if (sig != null) Approved(null, Base58.encode(sig)) else throw e
        }
        try { ask(sendFirst) } catch (e: ExecutionException) {
            // Try the other way ONLY when the wallet says it lacks this method, so nothing is ever sent twice.
            val lacksIt = code(e) == WalletRules.METHOD_NOT_FOUND && cluster.walletCanReach
            if (!lacksIt) throw explain(e, sendFirst)
            try { ask(!sendFirst) } catch (e2: ExecutionException) { throw explain(e2, !sendFirst) }
        }
    }

    /** Signs plain text. Check the signature on your server before trusting it as a login. */
    suspend fun signMessage(owner: String, text: String): ByteArray = session(owner, fresh = false) { client ->
        try { client.signMessagesDetached(arrayOf(text.toByteArray()), arrayOf(Base58.decode(owner))).get().messages.first().signatures.first() }
        catch (e: ExecutionException) { throw explain(e, false) }
    }

    private suspend fun <T> session(owner: String?, fresh: Boolean, block: (MobileWalletAdapterClient) -> T): T = one.withLock {
        val c = cluster
        val saved = if (fresh) null else token
        withContext(Dispatchers.IO) {
            val scenario = LocalAssociationScenario(Scenario.DEFAULT_CLIENT_TIMEOUT_MS)
            val intent = LocalAssociationIntentCreator.createAssociationIntent(null, scenario.port, scenario.session)
            withContext(Dispatchers.Main) {
                try { activity.startActivity(if (fresh) Intent.createChooser(intent, "Choose a wallet") else intent) }
                catch (e: ActivityNotFoundException) { scenario.close(); throw WalletException("No Solana wallet is installed") }
            }
            try {
                val client = scenario.start().get(30, TimeUnit.SECONDS)
                fun login(t: String?) = client.authorize(Uri.parse(BuildConfig.WEBSITE), Uri.parse("favicon.ico"), activity.getString(R.string.app_name), c.chain, t, null, null, null).get()
                val auth = try {
                    // An expired login is refused with the same code as a "no", so ask once more without it.
                    try { login(saved) } catch (e: ExecutionException) { if (saved == null || code(e) == null) throw e; login(null) }
                } catch (e: ExecutionException) { throw explain(e, false) }
                val offered = auth.accounts?.map { WalletAccount(Base58.encode(it.publicKey), it.accountLabel) }?.takeIf { it.isNotEmpty() }
                    ?: listOf(WalletAccount(Base58.encode(auth.publicKey), auth.accountLabel))
                val keys = offered.map { it.address }
                if (!WalletRules.canSign(owner, keys)) throw WalletException("Your wallet is on a different account. Switch accounts and try again.")
                val pick = owner ?: WalletRules.pickAccount(if (fresh) null else address, keys)
                val json = JSONArray().apply { offered.forEach { put(JSONObject().put("a", it.address).put("l", it.label ?: "")) } }
                prefs.edit().putString("address_$c", pick).putString("token_$c", auth.authToken).putString("accounts_$c", json.toString()).apply()
                withContext(Dispatchers.Main) { load() }
                block(client)
            } catch (e: TimeoutException) { throw WalletException("The wallet didn't answer") }
            catch (e: ExecutionException) { throw explain(e, false) }
            finally { runCatching { scenario.close().get(3, TimeUnit.SECONDS) } }
        }
    }

    private fun code(e: ExecutionException) = (e.cause as? JsonRpc20Client.JsonRpc20RemoteException)?.code
    private fun explain(e: ExecutionException, sending: Boolean) = when (code(e)) {
        ProtocolContract.ERROR_NOT_SIGNED, ProtocolContract.ERROR_AUTHORIZATION_FAILED -> WalletException("You cancelled in your wallet", declined = true)
        ProtocolContract.ERROR_INVALID_PAYLOADS -> WalletException("Your wallet rejected this transaction")
        else -> if (e.cause is TimeoutException) WalletException("Your wallet took too long to answer. Try again and approve it within about a minute", unsure = sending)
            else WalletException(e.cause?.message ?: "Wallet error", unsure = sending)
    }
}
