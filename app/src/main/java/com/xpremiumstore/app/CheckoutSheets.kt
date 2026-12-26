package com.xpremiumstore.app
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun OrderCheckoutSheet(product: ProductItem, onDismiss: () -> Unit, onOrderSaved: () -> Unit, onOpenCreds: (String, String) -> Unit) {
  val scope = rememberCoroutineScope(); val ctx = LocalContext.current; val clip = LocalClipboardManager.current
  var selectedPlan by remember { mutableStateOf(product.plans.first()) }
  var selectedNet by remember { mutableStateOf(ApiClient.NETWORKS.first().key) }
  var account by remember { mutableStateOf("") }; var refCode by remember { mutableStateOf("") }
  var loading by remember { mutableStateOf(false) }; var errorMsg by remember { mutableStateOf<String?>(null) }
  var created by remember { mutableStateOf<CreatedOrder?>(null) }; var txHash by remember { mutableStateOf("") }
  var copied by remember { mutableStateOf(false) }; var verifying by remember { mutableStateOf(false) }
  var verifyMsg by remember { mutableStateOf<String?>(null) }; var verifyOk by remember { mutableStateOf(false) }; var needCreds by remember { mutableStateOf(false) }
  val tfColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = BorderCol, focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = Gold, focusedContainerColor = BgDark, unfocusedContainerColor = BgDark)
  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = CardBg, contentColor = Ink) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(product.icon, fontSize = 26.sp); Spacer(Modifier.width(10.dp))
        Column { Text(product.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink); if (product.warranty.isNotBlank()) Text(product.warranty, fontSize = 12.sp, color = Gold) }
      }
      Spacer(Modifier.height(14.dp))
      AnimatedContent(targetState = created, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut() }, label = "step") { ord ->
        Column {
          if (ord == null) {
            Text("Select Plan", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              product.plans.forEach { pl -> val sel = pl.key == selectedPlan.key
                BubbleChip(selected = sel, onClick = { selectedPlan = pl }) { Text("${pl.label} · ${fmtPrice(pl.price)}", color = if (sel) Gold else Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) }
              }
            }
            Spacer(Modifier.height(14.dp))
            Text(if (product.cred) "Account Email" else "Username (without @)", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = account, onValueChange = { account = it; errorMsg = null }, placeholder = { Text(if (product.cred) "you@example.com" else "yourhandle", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            Text("Payment Network", fontSize = 13.sp, color = Muted, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              ApiClient.NETWORKS.forEach { n -> val sel = n.key == selectedNet
                BubbleChip(selected = sel, onClick = { selectedNet = n.key }) { Text("${n.icon} ${n.name}", color = if (sel) Gold else Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) }
              }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(value = refCode, onValueChange = { refCode = it }, placeholder = { Text("Referral code (optional)", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            if (errorMsg != null) { Spacer(Modifier.height(10.dp)); Text(errorMsg!!, color = RedErr, fontSize = 13.sp) }
            Spacer(Modifier.height(18.dp))
            Button(enabled = !loading, onClick = {
              val raw = account.trim().removePrefix("@")
              val ok = if (product.cred) Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(raw) else Regex("^[a-zA-Z0-9_]{1,50}$").matches(raw)
              if (!ok) { errorMsg = if (product.cred) "Enter a valid email address." else "Enter a valid username (letters, numbers, _)."; return@Button }
              loading = true; errorMsg = null
              scope.launch {
                ApiClient.createOrder(product, selectedPlan.key, selectedNet, raw, refCode.trim()).onSuccess { o -> created = o; ApiClient.saveOrder(ctx, SavedOrder(o.orderId, product.name, selectedPlan.label, o.amount)); onOrderSaved() }.onFailure { errorMsg = it.message ?: "Connection error. Please try again." }
                loading = false
              }
            }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text(if (loading) "Creating order…" else "Continue to Payment · ${fmtPrice(selectedPlan.price)}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
          } else {
            Surface(shape = RoundedCornerShape(14.dp), color = BgDark, border = BorderStroke(1.dp, BorderCol), modifier = Modifier.fillMaxWidth()) {
              Column(Modifier.padding(14.dp)) {
                Text("Order ${ord.orderId} · ${selectedPlan.label}", color = Gold, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp)); Text("Send ${ord.amount} on ${ord.network}", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp)); Text(ord.wallet, color = Ink, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { clip.setText(AnnotatedString(ord.wallet)); copied = true; scope.launch { delay(1800); copied = false } }, border = BorderStroke(1.dp, Gold), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                  Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, null, tint = Gold, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                  Text(if (copied) "Copied Wallet Address" else "Copy Wallet Address", color = Gold, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            Spacer(Modifier.height(8.dp)); Text("Sent on the wrong network = lost funds. Double-check before paying.", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(value = txHash, onValueChange = { txHash = it }, placeholder = { Text("Paste Transaction Hash (TXID)", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Button(enabled = !verifying && !verifyOk, onClick = {
              if (txHash.isBlank()) { verifyMsg = "Paste your transaction hash first."; return@Button }
              verifying = true; verifyMsg = "⏳ Checking blockchain for your payment…"
              scope.launch {
                val v = ApiClient.verifyPayment(ord.orderId, txHash.trim())
                if (v.isFailure) { verifyMsg = "❌ " + (v.exceptionOrNull()?.message ?: "Verification failed."); verifying = false; return@launch }
                repeat(20) {
                  delay(3000); val st = ApiClient.lookupOrder(ord.orderId).getOrNull()
                  val vs = st?.verifyStatus?.lowercase() ?: ""; val s = st?.status?.lowercase() ?: ""
                  if (vs == "verified" || s in listOf("confirmed","pending","completed","activated")) {
                    verifyOk = true; verifying = false
                    val isPlus = product.key == "premium_plus" || ord.product.contains("premium+", true)
                    if (isPlus && st?.credsSubmitted != true) { needCreds = true; verifyMsg = "✅ Payment confirmed! Submit your X login details below to start activation."; onOpenCreds(ord.orderId, ord.twitter) } else { verifyMsg = "✅ Payment confirmed! Order ${ord.orderId} is now being processed (<2hr delivery)." }
                    return@launch
                  }
                  if (vs == "failed") { verifyMsg = "❌ Payment could not be verified. Check hash/amount or contact support."; verifying = false; return@launch }
                }
                verifyMsg = "⏳ Still verifying. Track ${ord.orderId} in the Orders tab shortly."; verifying = false
              }
            }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(50.dp)) {
              Text(if (verifyOk) "✓ Payment Verified" else if (verifying) "Verifying On-Chain…" else "Verify Payment", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            if (verifyMsg != null) { Spacer(Modifier.height(12.dp)); Surface(shape = RoundedCornerShape(12.dp), color = if (verifyOk) Mint.copy(0.14f) else BgDark, border = BorderStroke(1.dp, if (verifyOk) Mint.copy(0.5f) else BorderCol), modifier = Modifier.fillMaxWidth()) { Text(verifyMsg!!, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) } }
            if (needCreds) { Spacer(Modifier.height(10.dp)); Button(onClick = { onOpenCreds(ord.orderId, ord.twitter) }, colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("🔐 Submit X Login Details", fontWeight = FontWeight.Bold) } }
          }
        }
      }
    }
  }
}