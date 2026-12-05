package com.lyd.cockpitmobile

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private val bg = Color(0xFF0B1118)
private val panel = Color(0xFF15212D)
private val accent = Color(0xFF36C5A0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = ServerStore(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = bg, surface = panel)) {
                CockpitScreen(store)
            }
        }
    }
}

@Composable
private fun CockpitScreen(store: ServerStore) {
    val ctx = LocalContext.current
    var address by remember { mutableStateOf(store.address) }
    var user by remember { mutableStateOf(store.user) }
    var pass by remember { mutableStateOf(store.pass) }
    var connected by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("Cockpit WebUI") }
    var web by remember { mutableStateOf<WebView?>(null) }
    var keyboard by remember { mutableStateOf(false) }

    BackHandler(connected && web?.canGoBack() == true) { web?.goBack() }

    Column(Modifier.fillMaxSize().padding(0.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("LYD COCKPIT", color = accent, style = MaterialTheme.typography.labelMedium)
                Text(if (connected && !settings) title else "Server connection", style = MaterialTheme.typography.titleLarge)
            }
            Text(if (connected) "CONNECTED" else "OFFLINE", color = if (connected) accent else Color.LightGray)
            IconButton(onClick = { settings = !settings }) { Icon(Icons.Default.Settings, "Settings") }
        }
        if (!connected || settings) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Connect to your Cockpit server", style = MaterialTheme.typography.headlineSmall)
                Text("Credentials are saved in app-private preferences. Prefer HTTPS.", color = Color.LightGray)
                OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Server URL") }, placeholder = { Text("https://server:9090") }, singleLine = true)
                OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth(), label = { Text("Username") }, singleLine = true)
                OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                Button(onClick = {
                    val u = address.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }.trimEnd('/')
                    val parsed = android.net.Uri.parse(u)
                    if (parsed.host.isNullOrBlank()) Toast.makeText(ctx, "Enter a valid server address", Toast.LENGTH_LONG).show()
                    else { address = u; store.save(u, user, pass); connected = true; settings = false }
                }, Modifier.fillMaxWidth()) { Text("Save and connect") }
                OutlinedButton(onClick = { store.clear(); address = ""; user = ""; pass = "" }, Modifier.fillMaxWidth()) { Text("Forget saved credentials") }
            }
        } else {
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                factory = { c ->
                    WebView(c).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webChromeClient = object : WebChromeClient() {
                            override fun onReceivedTitle(view: WebView?, t: String?) { if (!t.isNullOrBlank()) title = t }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onReceivedHttpAuthRequest(view: WebView?, handler: HttpAuthHandler?, host: String?, realm: String?) {
                                if (user.isNotBlank()) handler?.proceed(user, pass) else handler?.cancel()
                            }
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val base = android.net.Uri.parse(address)
                                val target = request?.url ?: return false
                                val same = target.scheme == base.scheme && target.host == base.host && target.port == base.port
                                if (!same) Toast.makeText(ctx, "External link blocked", Toast.LENGTH_SHORT).show()
                                return !same
                            }
                        }
                        loadUrl(address)
                        web = this
                    }
                },
                update = { web = it }
            )
            Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { web?.goBack() }) { Icon(Icons.Default.ArrowBack, "Back") }
                IconButton(onClick = { web?.goForward() }) { Icon(Icons.Default.ArrowForward, "Forward") }
                IconButton(onClick = { web?.reload() }) { Icon(Icons.Default.Refresh, "Refresh") }
                Button(onClick = {
                    val w = web ?: return@Button
                    val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    if (keyboard) { imm.hideSoftInputFromWindow(w.windowToken, 0); keyboard = false }
                    else {
                        w.requestFocus()
                        w.evaluateJavascript("(function(){var e=document.activeElement;if(!e||!e.matches('input:not([type=hidden]),textarea,[contenteditable=true]'))e=document.querySelector('input:not([type=hidden]),textarea,[contenteditable=true]');if(e){e.focus();return 'ready'}return 'none'})()") { result ->
                            if (result == "\"ready\"") { imm.showSoftInput(w, InputMethodManager.SHOW_IMPLICIT); keyboard = true }
                            else Toast.makeText(ctx, "Tap a text field first", Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Icon(Icons.Default.Keyboard, null); Text(if (keyboard) "Hide" else "Keyboard") }
                TextButton(onClick = { web?.stopLoading(); connected = false; settings = true }) { Text("Disconnect") }
            }
        }
    }
}

private class ServerStore(context: Context) {
    private val prefs = context.getSharedPreferences("cockpit_server", Context.MODE_PRIVATE)
    var address: String = prefs.getString("address", "") ?: ""
    var user: String = prefs.getString("user", "") ?: ""
    var pass: String = prefs.getString("pass", "") ?: ""
    fun save(a: String, u: String, p: String) {
        address = a; user = u; pass = p
        prefs.edit().putString("address", a).putString("user", u).putString("pass", p).apply()
    }
    fun clear() { prefs.edit().clear().apply(); address = ""; user = ""; pass = "" }
}
