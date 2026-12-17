package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.GameEntity
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.theme.LocalStrings
import com.example.ui.viewmodel.ActivePlayTimerState

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppGamePlayerScreen(
    game: GameEntity?,
    timerState: ActivePlayTimerState,
    onStartTimer: (GameEntity) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopAndExit: () -> Unit
) {
    val palette = LocalGameVaultPalette.current
    val strings = LocalStrings.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(game?.id) {
        if (game != null) onStartTimer(game)
    }

    // إيقاف المؤقت مؤقتاً عند إخفاء التطبيق واستئنافه عند العودة
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> onPauseTimer()
                Lifecycle.Event.ON_RESUME -> onResumeTimer()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    BackHandler {
        onStopAndExit()
    }

    val mins = timerState.elapsedSeconds / 60L
    val secs = timerState.elapsedSeconds % 60L
    val formatted = String.format("%02d:%02d", mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07050F))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (game != null) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()

                        val src = game.sourceValue.trim()
                        if (src.startsWith("builtin://") || src.isBlank()) {
                            loadDataWithBaseURL(null, buildMiniGameHtml(src, game.title), "text/html", "UTF-8", null)
                        } else if (src.startsWith("http://") || src.startsWith("https://") || src.startsWith("content://") || src.startsWith("file://")) {
                            loadUrl(src)
                        } else {
                            loadUrl("https://$src")
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // شريط تحكم عائم علوي
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface.copy(alpha = 0.88f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = game?.title ?: "",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = formatted,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.accentPrimary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (timerState.isRunning) onPauseTimer() else onResumeTimer() }
                ) {
                    Icon(
                        if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Pause/Resume",
                        tint = palette.yellow
                    )
                }
                IconButton(onClick = onStopAndExit) {
                    Icon(
                        Icons.Rounded.Stop,
                        contentDescription = strings.stopAndSaveSession,
                        tint = palette.pink
                    )
                }
            }
        }
    }
}

// ألعاب HTML5 مدمجة تعمل أوفلاين بالكامل للتجربة الفورية داخل التطبيق
private fun buildMiniGameHtml(builtinKey: String, title: String): String {
    val mode = builtinKey.removePrefix("builtin://")
    val safeTitle = title.replace("<", "").replace(">", "")
    return when (mode) {
        "neon_pong", "snake_neon", "neon_dodge" -> """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<style>
  body{margin:0;background:#07050F;color:#F2F0FF;font-family:sans-serif;overflow:hidden;touch-action:none;display:flex;flex-direction:column;align-items:center;justify-content:center;height:100vh;}
  canvas{border:2px solid #00E5FF;border-radius:16px;box-shadow:0 0 24px rgba(0,229,255,0.35);background:#120C28;}
  .hud{position:fixed;bottom:24px;font-size:18px;font-weight:bold;color:#00E5FF;}
</style>
</head>
<body>
<canvas id="c"></canvas>
<div class="hud" id="hud">$safeTitle • Score: 0</div>
<script>
const c=document.getElementById('c'),x=c.getContext('2d');
const W=Math.min(window.innerWidth-24,420),H=Math.min(window.innerHeight-180,580);
c.width=W;c.height=H;
let px=W/2,score=0,obs=[];
function spawn(){obs.push({x:Math.random()*(W-36),y:-30,w:36,h:18,sp:3.2+Math.min(score/15,4)});}
setInterval(spawn,550);
c.addEventListener('pointermove',e=>{const r=c.getBoundingClientRect();px=Math.max(24,Math.min(W-24,e.clientX-r.left));});
c.addEventListener('pointerdown',e=>{const r=c.getBoundingClientRect();px=Math.max(24,Math.min(W-24,e.clientX-r.left));});
function loop(){
  x.fillStyle='#120C28';x.fillRect(0,0,W,H);
  x.fillStyle='#00E5FF';x.beginPath();x.arc(px,H-48,16,0,Math.PI*2);x.fill();
  for(let i=obs.length-1;i>=0;i--){
    let o=obs[i];o.y+=o.sp;
    x.fillStyle='#FF3DA5';x.fillRect(o.x,o.y,o.w,o.h);
    if(Math.abs(px-(o.x+o.w/2))<o.w/2+14 && Math.abs((H-48)-(o.y+o.h/2))<o.h/2+14){score=0;obs=[];}
    else if(o.y>H){obs.splice(i,1);score++;}
  }
  document.getElementById('hud').textContent='$safeTitle • Score: '+score;
  requestAnimationFrame(loop);
}
loop();
</script>
</body>
</html>
        """.trimIndent()

        else -> """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<style>
  body{margin:0;background:#07050F;color:#F2F0FF;font-family:sans-serif;display:flex;flex-direction:column;align-items:center;justify-content:center;height:100vh;gap:16px;}
  h2{margin:0;color:#00E5FF;}
  .grid{display:grid;grid-template-columns:repeat(4,72px);gap:10px;}
  button{height:72px;border-radius:16px;border:1px solid rgba(255,255,255,0.12);background:#1A1040;color:#F2F0FF;font-size:24px;font-weight:bold;cursor:pointer;}
  button.open{background:linear-gradient(135deg,#00E5FF,#B14DFF);color:#07050F;}
  .score{color:#FFC53D;font-size:18px;font-weight:bold;}
</style>
</head>
<body>
<h2>$safeTitle</h2>
<div class="score" id="sc">Moves: 0</div>
<div class="grid" id="g"></div>
<script>
const icons=['🎮','⚡','🚀','🧩','👾','🌟','🔥','💎'];
let deck=[...icons,...icons].sort(()=>Math.random()-0.5);
let open=[],matched=new Set(),moves=0;
const g=document.getElementById('g');
function render(){
  g.innerHTML='';
  deck.forEach((ic,i)=>{
    const b=document.createElement('button');
    const isOpen=open.includes(i)||matched.has(i);
    b.className=isOpen?'open':'';
    b.textContent=isOpen?ic:'?';
    b.onclick=()=>{
      if(isOpen||open.length===2)return;
      open.push(i);render();
      if(open.length===2){
        moves++;document.getElementById('sc').textContent='Moves: '+moves;
        const[a,bIdx]=open;
        if(deck[a]===deck[bIdx]){matched.add(a);matched.add(bIdx);open=[];render();}
        else setTimeout(()=>{open=[];render();},650);
      }
    };
    g.appendChild(b);
  });
}
render();
</script>
</body>
</html>
        """.trimIndent()
    }
}
