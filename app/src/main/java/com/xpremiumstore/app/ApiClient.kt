package com.xpremiumstore.app
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
data class PlanItem(val key: String, val label: String, val price: Double)
data class ProductItem(val key: String, val name: String, val icon: String, val desc: String, val cred: Boolean, val badge: String, val category: String, val warranty: String, val plans: List<PlanItem>)
data class NetworkOption(val key: String, val icon: String, val name: String)
data class CreatedOrder(val orderId: String, val amount: String, val network: String, val wallet: String, val product: String, val plan: String, val twitter: String)
data class OrderLookup(val found: Boolean, val orderId: String, val product: String, val plan: String, val status: String, val verifyStatus: String, val network: String, val date: String, val twitter: String, val credsSubmitted: Boolean)
data class SavedOrder(val orderId: String, val product: String, val plan: String, val amount: String)
object ApiClient {
  const val BASE = "https://xpremiumbot-production.up.railway.app"
  const val TG_BOT = "https://t.me/xpremiumstore_bot"
  const val TG_SUPPORT = "https://t.me/XPremium_store_bot"
  const val WHATSAPP = "https://whatsapp.com/channel/0029VbCo9Nm7tkjHT1bSII0n"
  val NETWORKS = listOf(NetworkOption("USDT BEP20","🟡","BSC"), NetworkOption("USDT ERC20","🟣","Ethereum"), NetworkOption("USDT Aptos","🟢","Aptos"), NetworkOption("USDC SOL","🟠","Solana"), NetworkOption("USDT TON","💎","TON"))
  private val PLAN_LABELS = mapOf("act" to "Activation","1m" to "1 Month","3m" to "3 Months","6m" to "6 Months","12m" to "1 Year","18m" to "18 Months","36m" to "3 Years","1m_shared" to "1M Shared","1m_personal" to "1M Personal","1m_shared_1d" to "1M Shared (1 Device)","30d" to "30 Days","14d" to "14 Days","7d" to "7 Days","3d" to "3 Days","30dr" to "30 Days (Renewable)","std" to "Standard")
  private fun req(path: String, method: String = "GET", body: JSONObject? = null): JSONObject {
    val conn = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
      requestMethod = method; connectTimeout = 15000; readTimeout = 15000
      setRequestProperty("Accept", "application/json")
      if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
    }
    if (body != null) conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    val stream = if (conn.responseCode in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
    val txt = stream.bufferedReader().use { it.readText() }
    return JSONObject(txt.ifBlank { "{}" })
  }
  suspend fun fetchCatalogue(): Result<List<ProductItem>> = withContext(Dispatchers.IO) { runCatching {
    val d = req("/catalogue"); val arr = d.optJSONArray("products") ?: JSONArray(); val out = mutableListOf<ProductItem>()
    for (i in 0 until arr.length()) {
      val p = arr.getJSONObject(i); val key = p.optString("key").trim(); if (key.isEmpty()) continue
      val plArr = p.optJSONArray("plans") ?: JSONArray(); val plans = mutableListOf<PlanItem>()
      for (j in 0 until plArr.length()) {
        val pl = plArr.getJSONObject(j); val pk = pl.optString("key").trim()
        val pr = pl.optString("price", "0").replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: continue
        if (pk.isNotEmpty()) plans.add(PlanItem(pk, pl.optString("label").ifBlank { PLAN_LABELS[pk] ?: pk }, pr))
      }
      if (plans.isEmpty()) continue
      val cleanName = p.optString("name", key).replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim().ifEmpty { key }
      out.add(ProductItem(key, cleanName, p.optString("icon", "📦").ifBlank { "📦" }, p.optString("desc"), p.optBoolean("cred", false), p.optString("badge"), p.optString("category"), p.optString("warranty"), plans))
    }; out
  } }
  suspend fun createOrder(product: ProductItem, planKey: String, network: String, account: String, refCode: String): Result<CreatedOrder> = withContext(Dispatchers.IO) { runCatching {
    val body = JSONObject().put("product", product.key).put("plan", planKey).put("network", network).put("ref_code", refCode).put("twitter", account).put("source", "Android App").put("source", "Android App")
    if (product.cred) body.put("email", account)
    val d = req("/create-order", "POST", body)
    if (!d.optBoolean("ok", false)) error(d.optString("error", "Could not create order."))
    CreatedOrder(d.optString("order_id"), d.optString("amount"), d.optString("network", network), d.optString("wallet"), d.optString("product", product.name), d.optString("plan", planKey), account)
  } }
  suspend fun verifyPayment(orderId: String, txHash: String): Result<Unit> = withContext(Dispatchers.IO) { runCatching {
    val d = req("/verify-web-payment", "POST", JSONObject().put("order_id", orderId).put("tx_hash", txHash))
    if (!d.optBoolean("ok", false)) error(d.optString("error", "Verification failed."))
  } }
  suspend fun lookupOrder(orderId: String): Result<OrderLookup> = withContext(Dispatchers.IO) { runCatching {
    val clean = URLEncoder.encode(orderId.trim().removePrefix("#"), "UTF-8")
    val d = req("/orders/$clean")
    OrderLookup(d.optBoolean("found", false), d.optString("order_id", orderId), d.optString("product"), d.optString("plan"), d.optString("status"), d.optString("verify_status"), d.optString("network"), d.optString("date"), d.optString("twitter"), d.optBoolean("creds_submitted", false))
  } }
  suspend fun submitCredentials(orderId: String, twitter: String, password: String, backupCode: String, gmail: String): Result<Unit> = withContext(Dispatchers.IO) { runCatching {
    val d = req("/submit-credentials", "POST", JSONObject().put("order_id", orderId).put("twitter", twitter).put("password", password).put("backup_code", backupCode).put("gmail", gmail).put("source", "Android App"))
    if (!d.optBoolean("ok", false)) error(d.optString("error", "Could not submit login details."))
  } }
  fun saveOrder(ctx: Context, o: SavedOrder) {
    val sp = ctx.getSharedPreferences("xps_orders", Context.MODE_PRIVATE); val arr = JSONArray(sp.getString("list", "[]"))
    val next = JSONArray().put(JSONObject().put("id", o.orderId).put("p", o.product).put("pl", o.plan).put("a", o.amount))
    for (i in 0 until minOf(arr.length(), 19)) { val it = arr.getJSONObject(i); if (it.optString("id") != o.orderId) next.put(it) }
    sp.edit().putString("list", next.toString()).apply()
  }
  fun loadOrders(ctx: Context): List<SavedOrder> {
    val arr = JSONArray(ctx.getSharedPreferences("xps_orders", Context.MODE_PRIVATE).getString("list", "[]"))
    return (0 until arr.length()).map { val o = arr.getJSONObject(it); SavedOrder(o.optString("id"), o.optString("p"), o.optString("pl"), o.optString("a")) }
  }
}