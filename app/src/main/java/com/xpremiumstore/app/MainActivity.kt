package com.xpremiumstore.app
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Gold, background = BgDark, surface = CardBg, onBackground = Ink, onSurface = Ink)) { XPremiumApp() } }
  }
}
private data class NavTab(val label: String, val icon: ImageVector)
@Composable fun XPremiumApp() {
  val ctx = LocalContext.current; val scope = rememberCoroutineScope()
  var tab by remember { mutableStateOf(0) }; var products by remember { mutableStateOf<List<ProductItem>>(emptyList()) }
  var loading by remember { mutableStateOf(true) }; var loadErr by remember { mutableStateOf<String?>(null) }
  var selectedProduct by remember { mutableStateOf<ProductItem?>(null) }; var credsPrompt by remember { mutableStateOf<Pair<String, String>?>(null) }
  var savedOrders by remember { mutableStateOf(ApiClient.loadOrders(ctx)) }
  fun refreshCatalogue() { loading = true; loadErr = null; scope.launch { ApiClient.fetchCatalogue().onSuccess { products = it }.onFailure { loadErr = "Could not reach store server. Tap retry." }; loading = false } }
  var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
  LaunchedEffect(Unit) { refreshCatalogue(); AppUpdater.checkForUpdate().onSuccess { if (it != null) updateInfo = it } }
  val tabs = listOf(NavTab("Store", Icons.Rounded.Storefront), NavTab("Orders", Icons.Rounded.ReceiptLong), NavTab("Earn", Icons.Rounded.MonetizationOn), NavTab("Support", Icons.Rounded.SupportAgent))
  Scaffold(containerColor = BgDark, bottomBar = { NavigationBar(containerColor = NavBg, tonalElevation = 0.dp) { tabs.forEachIndexed { idx, t -> NavigationBarItem(selected = tab == idx, onClick = { tab = idx }, icon = { Icon(t.icon, t.label) }, label = { Text(t.label, fontSize = 11.sp, fontWeight = if (tab == idx) FontWeight.Bold else FontWeight.Medium) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, unselectedIconColor = Muted, unselectedTextColor = Muted, indicatorColor = Gold.copy(0.14f))) } } }) { pad ->
    Box(Modifier.fillMaxSize().padding(pad)) {
      when (tab) { 0 -> StoreTab(products, loading, loadErr, onRefresh = { refreshCatalogue() }, onSelect = { selectedProduct = it }); 1 -> OrdersTab(savedOrders, onOpenCreds = { id, tw -> credsPrompt = id to tw }); 2 -> EarnTab { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ApiClient.TG_BOT))) }; 3 -> SupportTab(onTg = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ApiClient.TG_SUPPORT))) }, onWa = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ApiClient.WHATSAPP))) }) }
    }
  }
  selectedProduct?.let { prod -> OrderCheckoutSheet(product = prod, onDismiss = { selectedProduct = null }, onOrderSaved = { savedOrders = ApiClient.loadOrders(ctx) }, onOpenCreds = { id, tw -> credsPrompt = id to tw }) }
  credsPrompt?.let { (oid, tw) -> XpCredsDialog(orderId = oid, initialTwitter = tw, onDismiss = { credsPrompt = null }) }
  updateInfo?.let { u -> UpdateDialog(u, onDismiss = { updateInfo = null }, onUpdate = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.downloadUrl))) }) }
}
@Composable fun StoreTab(products: List<ProductItem>, loading: Boolean, error: String?, onRefresh: () -> Unit, onSelect: (ProductItem) -> Unit) {
  var activeCat by remember { mutableStateOf("All") }
  val categories = remember(products) { listOf("All") + products.map { it.category }.filter { it.isNotBlank() }.distinct() }
  val featured = remember(products) { products.firstOrNull { it.key == "premium_plus" } ?: products.firstOrNull() }
  val filtered = remember(products, activeCat) { if (activeCat == "All") products else products.filter { it.category == activeCat } }
  LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) { Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(38.dp).clip(CircleShape).background(Gold.copy(0.15f)).border(1.dp, Gold.copy(0.5f), CircleShape), contentAlignment = Alignment.Center) { Text("𝕏", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Black) }; Spacer(Modifier.width(10.dp)); Column { Text("X Premium Store", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold); Text("Crypto-secured · <2hr delivery", color = Muted, fontSize = 11.sp) } }; IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Refresh", tint = Gold) } } }
    if (featured != null && activeCat == "All") { item { val minP = featured.plans.minOf { it.price }; BubbleTapBox(onClick = { onSelect(featured) }, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) { Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF1E1B12), Color(0xFF141824)))).border(1.dp, Gold.copy(0.45f), RoundedCornerShape(18.dp)).padding(18.dp)) { Column { Surface(color = Gold.copy(0.18f), shape = RoundedCornerShape(50)) { Text("⚡ FEATURED", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }; Spacer(Modifier.height(10.dp)); Text("${featured.icon} ${featured.name}", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold); if (featured.desc.isNotBlank()) { Spacer(Modifier.height(4.dp)); Text(featured.desc, color = Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }; Spacer(Modifier.height(14.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("From ${fmtPrice(minP)}", color = Gold, fontFamily = FontFamily.Monospace, fontSize = 18.sp, fontWeight = FontWeight.Bold); Surface(color = Gold, shape = RoundedCornerShape(10.dp)) { Text("Order Now →", color = BgDark, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) } } } } } } }
    if (categories.size > 2) { item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(categories) { c -> val sel = c == activeCat; BubbleChip(selected = sel, onClick = { activeCat = c }, shape = RoundedCornerShape(50), selectedBg = Gold, unselectedBg = CardBg) { Text(c, color = if (sel) BgDark else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) } } } } }
    if (loading && products.isEmpty()) { item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) } } } else if (error != null && products.isEmpty()) { item { Surface(shape = RoundedCornerShape(14.dp), color = CardBg, border = BorderStroke(1.dp, BorderCol), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(error, color = Muted, fontSize = 13.sp); Spacer(Modifier.height(12.dp)); Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark)) { Text("Retry", fontWeight = FontWeight.Bold) } } } } } else { items(filtered, key = { it.key }) { p -> val minP = p.plans.minOf { it.price }; BubbleTapBox(onClick = { onSelect(p) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) { Surface(shape = RoundedCornerShape(16.dp), color = CardBg, border = BorderStroke(1.dp, BorderCol), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(BgDark).border(1.dp, BorderCol, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text(p.icon, fontSize = 22.sp) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Row(verticalAlignment = Alignment.CenterVertically) { Text(p.name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); if (p.badge.isNotBlank()) { Spacer(Modifier.width(6.dp)); Surface(color = Gold.copy(0.15f), shape = RoundedCornerShape(6.dp)) { Text(p.badge, color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) } } }; if (p.desc.isNotBlank()) Text(p.desc, color = Muted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); Spacer(Modifier.height(4.dp)); Text("${p.plans.size} plan${if (p.plans.size > 1) "s" else ""} · From ${fmtPrice(minP)}", color = Gold, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }; Spacer(Modifier.width(8.dp)); Icon(Icons.Rounded.ChevronRight, null, tint = Muted) } } } } }
  }
}