package com.edupath.app.hybrid

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray

@Composable
fun rememberConnected(): Boolean {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val main = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) {
                val ok = c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                main.post { connected = ok }
            }
            override fun onLost(n: Network) { main.post { connected = false } }
        }
        manager.registerDefaultNetworkCallback(callback)
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return connected
}

class PrefsQueue(context: Context) : QueueStore {
    private val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    override fun load(): List<String> {
        val a = JSONArray(prefs.getString("queue", "[]"))
        return (0 until a.length()).map { a.getString(it) }
    }
    override fun save(items: List<String>) {
        prefs.edit().putString("queue", JSONArray(items).toString()).apply()
    }
}
