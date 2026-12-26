package com.xpremiumstore.app
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
@Composable fun OrdersTab(saved: List<SavedOrder>, onOpenCreds: (String, String) -> Unit) {
  val scope = rememberCoroutineScope(); var query by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var result by remember { mutableStateOf<OrderLookup?>(null) }; var err by remember { mutableStateOf<String?>(null) }
  fun track(id: String) { if (id.isBlank()) return; query = id; busy = true; err = null; result = null; scope.launch { ApiClient.lookupOrder(id).onSuccess { result = it }.onFailure { err = "Connection error. Please try again." }; busy = false } }
  val tfColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = BorderCol, focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = Gold, focusedContainerColor = CardBg, unfocusedContainerColor = CardBg)
  LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    item { Text("Track Your Order", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold); Text("Check live activation status with your Order ID", color = Muted, fontSize = 13.sp) }
    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("Order ID (e.g. #1042)", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)); Button(enabled = !busy, onClick = { track(query) }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.height(54.dp)) { Text(if (busy) "…" else "Track", fontWeight = FontWeight.Bold) } } }
    if (err != null) item { Text(err!!, color = RedErr, fontSize = 13.sp) }
    result?.let { r -> item { if (!r.found) { Surface(shape = RoundedCornerShape(14.dp), color = RedErr.copy(0.12f), border = BorderStroke(1.dp, RedErr.copy(0.4f)), modifier = Modifier.fillMaxWidth()) { Text("❌ No order found for ${r.orderId}. Double-check your Order ID.", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(14.dp)) } } else { val st = r.status.lowercase(); val msg = when (st) { "pending" -> "⏳ Pending — payment received, activation in progress"; "completed" -> "✅ Completed — your subscription is live!"; "activated" -> "✅ Activated — enjoy your subscription!"; "unconfirmed" -> "🕐 Awaiting payment confirmation"; "failed" -> "❌ Failed — please contact support"; else -> "Status: ${r.status}" }; val accent = if (st == "completed" || st == "activated") Mint else if (st == "failed") RedErr else Gold; Surface(shape = RoundedCornerShape(14.dp), color = CardBg, border = BorderStroke(1.dp, accent.copy(0.5f)), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("${r.orderId} · ${r.product} ${r.plan}", color = Gold, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp); Spacer(Modifier.height(8.dp)); Text(msg, color = Ink, fontSize = 14.sp); Spacer(Modifier.height(6.dp)); Text("${r.network} · ${r.date}", color = Muted, fontSize = 12.sp); if (r.product.contains("premium+", true) && !r.credsSubmitted && st in listOf("pending","confirmed")) { Spacer(Modifier.height(12.dp)); Button(onClick = { onOpenCreds(r.orderId, r.twitter) }, colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = BgDark), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) { Text("🔐 Submit X Login Details", fontWeight = FontWeight.Bold) } } } } } } }
    if (saved.isNotEmpty()) { item { Spacer(Modifier.height(6.dp)); Text("Recent Orders on This Device", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }; items(saved) { s -> Surface(onClick = { track(s.orderId) }, shape = RoundedCornerShape(14.dp), color = CardBg, border = BorderStroke(1.dp, BorderCol), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Column { Text(s.orderId, color = Gold, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text("${s.product} · ${s.plan}", color = Ink, fontSize = 13.sp) }; Text(s.amount, color = Muted, fontFamily = FontFamily.Monospace, fontSize = 12.sp) } } } }
  }
}
@Composable fun EarnTab(onOpenBot: () -> Unit) {
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Affiliate Program", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
    Text("Share your referral link and earn instant crypto commissions on every completed order.", color = Muted, fontSize = 13.sp)
    listOf("1. Get Your Link" to "Open our Telegram bot and tap Affiliate to get your personal referral link & code.", "2. Share Anywhere" to "Post on X, Telegram, or WhatsApp. Anyone who orders with your code counts automatically.", "3. Cash Out in Crypto" to "Track live referrals and withdraw earnings directly to your USDT/USDC wallet.").forEach { (t, d) ->
      Surface(shape = RoundedCornerShape(14.dp), color = CardBg, border = BorderStroke(1.dp, BorderCol), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(t, color = Gold, fontWeight = FontWeight.Bold, fontSize = 15.sp); Spacer(Modifier.height(4.dp)); Text(d, color = Muted, fontSize = 13.sp) } }
    }
    Spacer(Modifier.height(6.dp))
    Button(onClick = onOpenBot, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Open Affiliate Dashboard on Telegram →", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
  }
}
@Composable fun SupportTab(onTg: () -> Unit, onWa: () -> Unit) {
  var openFaq by remember { mutableStateOf(0) }
  val faqs = listOf("Do you need my 𝕏 password?" to "Only for 𝕏 Premium+ direct activation — after payment, you submit your X password, a one-time backup code (expires after use), and your X Gmail (Gmail password is never needed), and you can change your X password right after activation. For standard 𝕏 Premium and Telegram Premium, username only. For ChatGPT Plus, Google AI, CapCut Pro, Canva Pro and YouTube Premium, email only — no password.", "How fast is delivery?" to "Most orders are activated in under 2 hours (and always within 24 hours). You can track progress anytime in the Orders tab.", "Which crypto networks are accepted?" to "USDT (BEP20/BSC, ERC20, Aptos, TON) and USDC (Solana). Always match the exact network shown at checkout.", "Is there a warranty?" to "Yes — every subscription comes with full warranty coverage for the duration of your plan. Reach out on 24/7 Telegram Support if you ever need help.")
  Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Support & FAQ", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(onClick = onTg, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("💬 24/7 Telegram", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
      OutlinedButton(onClick = onWa, border = BorderStroke(1.dp, Gold), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("📣 WhatsApp", color = Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
    Spacer(Modifier.height(4.dp))
    faqs.forEachIndexed { idx, (q, a) ->
      Surface(onClick = { openFaq = if (openFaq == idx) -1 else idx }, shape = RoundedCornerShape(14.dp), color = CardBg, border = BorderStroke(1.dp, BorderCol), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text(q, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f)); Icon(if (openFaq == idx) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = Gold) }
          AnimatedVisibility(visible = openFaq == idx, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column { Spacer(Modifier.height(8.dp)); Text(a, color = Muted, fontSize = 13.sp, lineHeight = 19.sp) } }
        }
      }
    }
  }
}