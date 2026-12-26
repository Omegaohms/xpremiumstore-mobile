package com.xpremiumstore.app
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
@Composable fun XpCredsDialog(orderId: String, initialTwitter: String, onDismiss: () -> Unit) {
  val scope = rememberCoroutineScope()
  var tw by remember { mutableStateOf(initialTwitter.removePrefix("@")) }
  var pw by remember { mutableStateOf("") }
  var showPw by remember { mutableStateOf(false) }
  var backup by remember { mutableStateOf("") }
  var gmail by remember { mutableStateOf("") }
  var sending by remember { mutableStateOf(false) }
  var err by remember { mutableStateOf<String?>(null) }
  var done by remember { mutableStateOf(false) }
  val tfColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = BorderCol, focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = Gold, focusedContainerColor = BgDark, unfocusedContainerColor = BgDark)
  Dialog(onDismissRequest = onDismiss) {
    Surface(shape = RoundedCornerShape(18.dp), color = CardBg, border = BorderStroke(1.dp, BorderCol)) {
      Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
        Text("🔐 𝕏 Premium+ Login Details", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Gold)
        Spacer(Modifier.height(6.dp))
        Text("Order $orderId · Sent securely to our activation team. You can change your X password right after activation.", fontSize = 12.sp, color = Muted)
        Spacer(Modifier.height(14.dp))
        if (done) {
          Surface(shape = RoundedCornerShape(12.dp), color = Mint.copy(0.14f), border = BorderStroke(1.dp, Mint.copy(0.4f))) {
            Text("✅ Login details received for @$tw! Our team is activating your 𝕏 Premium+ now.", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
          }
          Spacer(Modifier.height(14.dp))
          Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) { Text("Done", fontWeight = FontWeight.Bold) }
        } else {
          OutlinedTextField(value = tw, onValueChange = { tw = it }, label = { Text("X Username", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(value = pw, onValueChange = { pw = it }, label = { Text("X Password", color = Muted) }, singleLine = true, visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { IconButton(onClick = { showPw = !showPw }) { Icon(if (showPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, tint = Muted) } }, colors = tfColors, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(value = backup, onValueChange = { backup = it }, label = { Text("One-Time Backup Code", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(value = gmail, onValueChange = { gmail = it }, label = { Text("X Gmail (no Gmail password needed)", color = Muted) }, singleLine = true, colors = tfColors, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth())
          if (err != null) { Spacer(Modifier.height(8.dp)); Text(err!!, color = RedErr, fontSize = 12.sp) }
          Spacer(Modifier.height(14.dp))
          Button(enabled = !sending, onClick = {
            if (tw.isBlank() || pw.isBlank() || backup.isBlank() || gmail.isBlank()) { err = "Please fill in all 4 fields."; return@Button }
            sending = true; err = null
            scope.launch {
              ApiClient.submitCredentials(orderId, tw.trim().removePrefix("@"), pw.trim(), backup.trim(), gmail.trim()).onSuccess { done = true }.onFailure { err = it.message ?: "Submission failed." }
              sending = false
            }
          }, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = BgDark), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(if (sending) "Submitting securely…" else "🔐 Submit Login Details", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}