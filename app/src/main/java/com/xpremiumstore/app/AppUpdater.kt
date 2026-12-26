package com.xpremiumstore.app
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
data class UpdateInfo(val version: String, val notes: String, val downloadUrl: String)
object AppUpdater {
  const val CURRENT_VERSION = "2.2"
  private fun isNewer(latest: String, current: String): Boolean {
    val a = latest.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
    val b = current.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) { val av = a.getOrElse(i) { 0 }; val bv = b.getOrElse(i) { 0 }; if (av != bv) return av > bv }
    return false
  }
  suspend fun checkForUpdate(): Result<UpdateInfo?> = withContext(Dispatchers.IO) { runCatching {
    val conn = (URL("https://api.github.com/repos/Omegaohms/xpremiumstore-mobile/releases/latest").openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"; connectTimeout = 10000; readTimeout = 10000
      setRequestProperty("Accept", "application/vnd.github+json"); setRequestProperty("User-Agent", "XPremiumStore-Android")
    }
    if (conn.responseCode !in 200..299) return@runCatching null
    val d = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
    val tag = d.optString("tag_name", "").trim()
    if (tag.isEmpty() || !isNewer(tag, CURRENT_VERSION)) return@runCatching null
    val notes = d.optString("body", "").ifBlank { "A new version of X Premium Store is ready to install." }
    var dl = "https://github.com/Omegaohms/xpremiumstore-mobile/releases/latest/download/XPremiumstore.apk"
    val assets = d.optJSONArray("assets")
    if (assets != null) { for (i in 0 until assets.length()) { val a = assets.getJSONObject(i); if (a.optString("name").endsWith(".apk", true)) { dl = a.optString("browser_download_url", dl); break } } }
    UpdateInfo(tag, notes, dl)
  } }
}
@Composable fun UpdateDialog(info: UpdateInfo, onDismiss: () -> Unit, onUpdate: () -> Unit) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(shape = RoundedCornerShape(18.dp), color = CardBg, border = BorderStroke(1.dp, Gold.copy(0.5f))) {
      Column(Modifier.padding(20.dp)) {
        Text("🚀 Update Available (${info.version})", color = Gold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(10.dp)); Text(info.notes, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, BorderCol), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) { Text("Later", color = Muted) }
          Button(onClick = onUpdate, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) { Text("Update Now", fontWeight = FontWeight.Bold) }
        }
      }
    }
  }
}