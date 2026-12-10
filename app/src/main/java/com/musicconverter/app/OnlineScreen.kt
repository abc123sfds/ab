package com.musicconverter.app

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val HOME = "https://music.youtube.com/"

/** Search tab: on-device search, YouTube Music (official site), and saved online songs. */
@Composable
fun SearchHub() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("online_saved", Context.MODE_PRIVATE) }
    var mode by rememberSaveable { mutableStateOf(0) }
    var url by rememberSaveable { mutableStateOf(HOME) }
    var saved by remember { mutableStateOf(prefs.all.mapValues { it.value.toString() }) }
    var web by remember { mutableStateOf<WebView?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth()) {
            listOf("On device", "YT Music", "Saved").forEachIndexed { i, label ->
                TextButton(onClick = { mode = i }, modifier = Modifier.weight(1f)) {
                    Text(label, color = if (mode == i) Crate.Amber else Crate.Muted)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (mode) {
                0 -> SearchScreen()
                1 -> Column {
                    TextButton(onClick = {
                        val page = web?.url
                        if (page != null && Uri.parse(page).getQueryParameter("v") != null) {
                            val title = web?.title ?: page
                            prefs.edit().putString(page, title).apply()
                            saved = saved + (page to title)
                        }
                    }) { Text("+ Save current song", color = Crate.Amber) }
                    // Don't let a local track play over the web player.
                    LaunchedEffect(Unit) {
                        if (AudioEngine.state.value.isPlaying) AudioEngine.togglePlay()
                    }
                    BackHandler(enabled = true) {
                        if (web?.canGoBack() == true) web?.goBack() else mode = 0
                    }
                    AndroidView(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = object : WebViewClient() {
                                    // Ignore app-launch links (intent://, market://).
                                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                                        request.url.scheme != "https"
                                }
                                loadUrl(url)
                                web = this
                            }
                        },
                        onRelease = {
                            url = it.url ?: HOME
                            web = null
                            it.destroy()
                        }
                    )
                }
                else -> LazyColumn {
                    items(saved.entries.toList(), key = { it.key }) { (link, title) ->
                        Row(Modifier.fillMaxWidth().clickable { url = link; mode = 1 }.padding(start = 16.dp)) {
                            Text(title, color = Crate.Text, maxLines = 1, modifier = Modifier.weight(1f).padding(vertical = 14.dp))
                            TextButton(onClick = {
                                prefs.edit().remove(link).apply()
                                saved = saved - link
                            }) { Text("Remove", color = Crate.Muted) }
                        }
                    }
                }
            }
        }
    }
}
