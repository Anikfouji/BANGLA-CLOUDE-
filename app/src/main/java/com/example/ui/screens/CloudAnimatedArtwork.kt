package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.material3.Slider
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import kotlin.math.sin

@Composable
private fun motion(enabled: Boolean): Float {
    if (!enabled) return 0f
    val transition = rememberInfiniteTransition(label = "cloud motion")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "phase"
    )
    return phase
}

@Composable
internal fun AnimatedCloudMascot(active: Boolean) {
    val phase = motion(active)
    Canvas(Modifier.fillMaxWidth().height(170.dp)) {
        val u = minOf(size.width / 300f, size.height / 170f)
        translate(size.width / 2f, size.height / 2f) {
            scale(u, u, pivot = Offset.Zero) {
                drawOval(Color(0x334F80C0), Offset(-58f, 58f), Size(116f, 12f))
                translate(0f, sin(phase) * 7f) {
                    drawLine(Color(0xFF8DB8EF), Offset(0f,-49f), Offset(0f,-67f), 5f)
                    drawCircle(Color(0xFF49CFEF), 7f, Offset(0f,-68f))
                    drawRoundRect(Color(0xFF91B9EC), Offset(-81f,5f), Size(24f,39f), CornerRadius(12f))
                    rotate(-25f + sin(phase)*35f, Offset(65f,5f)) {
                        drawRoundRect(Color(0xFF91B9EC), Offset(57f,0f), Size(24f,39f), CornerRadius(12f))
                    }
                    drawRoundRect(Brush.linearGradient(listOf(Color.White,Color(0xFF8CB5F0))), Offset(-65f,-50f), Size(130f,100f), CornerRadius(36f))
                    drawRoundRect(Color(0xFF142B50), Offset(-52f,-34f), Size(104f,63f), CornerRadius(24f))
                    val eyeHeight = if (active && phase > 3f && phase < 3.2f) 3f else 20f
                    for (x in listOf(-21f,21f)) drawRoundRect(Color(0xFF85F4FF), Offset(x-6f,-eyeHeight/2), Size(12f,eyeHeight), CornerRadius(6f))
                    drawArc(Color(0xFF85F4FF),0f,180f,false,Offset(-10f,8f),Size(20f,10f),style=Stroke(2f))
                }
                for (i in 0..1) {
                    val x = if (i == 0) -112f else 112f
                    val y = -22f + sin(phase+i*2f)*8f
                    drawRoundRect(Color(0xFF537DB5),Offset(x-18f,y-18f),Size(36f,36f),CornerRadius(10f))
                    if (i == 0) {
                        drawRoundRect(Color(0xFFBDEEFF),Offset(x-11f,y-5f),Size(22f,14f),CornerRadius(3f),style=Stroke(2f))
                        drawLine(Color(0xFFBDEEFF),Offset(x-10f,y-6f),Offset(x-2f,y-10f),2f)
                    } else {
                        drawRoundRect(Color(0xFFBDEEFF),Offset(x-8f,y-1f),Size(16f,13f),CornerRadius(3f),style=Stroke(2f))
                        drawArc(Color(0xFFBDEEFF),180f,180f,false,Offset(x-6f,y-10f),Size(12f,17f),style=Stroke(2f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimatedProfileCover(accountKey: String) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("profile_art", 0) }
    var enabled by remember(accountKey) { mutableStateOf(prefs.getBoolean("$accountKey.motion", true)) }
    var theme by remember(accountKey) { mutableStateOf(prefs.getInt("$accountKey.theme", 0).coerceIn(0,3)) }
    var cover by remember(accountKey) { mutableStateOf(prefs.getString("$accountKey.cover", null)) }
    var zoom by remember(accountKey) { mutableStateOf(prefs.getFloat("$accountKey.zoom", 1f).coerceIn(1f,2f)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                cover = uri.toString()
                prefs.edit().putString("$accountKey.cover", cover).apply()
            } catch (_: SecurityException) { }
        }
    }
    val palettes = listOf(
        listOf(Color(0xFF263D69),Color(0xFF956D9F),Color(0xFFE0A7C0)),
        listOf(Color(0xFF101735),Color(0xFF534080),Color(0xFF9067B6)),
        listOf(Color(0xFF164E43),Color(0xFF63A47A),Color(0xFFB5D6A0)),
        listOf(Color(0xFF215A99),Color(0xFF6CB7E6),Color(0xFFD8F1FF))
    )
    val phase = motion(enabled)
    Column {
        Box(Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(20.dp))) {
        if (cover != null) {
            AsyncImage(model = cover, contentDescription = "Custom cover", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom })
        } else Canvas(Modifier.fillMaxSize().background(Brush.linearGradient(palettes[theme]))) {
            if (theme != 0) {
                for (i in 0..18) {
                    val x = size.width * ((i * 37 % 101) / 101f)
                    val y = size.height * ((i * 23 % 97) / 97f)
                    val r = if (theme == 1) 2f + i%3 else size.height * 0.09f
                    drawCircle(Color.White.copy(alpha = 0.18f + 0.12f * sin(phase+i)), r, Offset(x,y))
                }
            } else {
            for (i in 0..5) {
                val x = size.width * (0.07f + i*0.17f)
                val y = size.height * (if(i%2==0) 0.22f else 0.78f)
                val r = size.height * (0.09f + (i%3)*0.02f)
                rotate(sin(phase+i)*15f,Offset(x,y)) {
                    for(j in 0..5) rotate(j*60f,Offset(x,y)) {
                        drawOval(Color(0xFFF6C6DF),Offset(x-r*0.55f,y-r*1.65f),Size(r*1.1f,r*1.6f))
                    }
                    drawCircle(Color(0xFFFFDDA4),r*0.43f,Offset(x,y))
                }
            }
            for(i in 0..8) {
                val x=size.width*(i+0.5f)/9f
                val y=size.height*((phase/6.283185f+i*0.137f)%1f)
                rotate(35f+i*17f,Offset(x,y)) {
                    drawOval(Color(0xAAFFE0ED),Offset(x-4f,y-8f),Size(8f,16f))
                }
            }
        }
        }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Flower","Galaxy","Nature","Cloud").forEachIndexed { index, label ->
                TextButton(onClick = { theme = index; cover = null; prefs.edit().putInt("$accountKey.theme", index).remove("$accountKey.cover").apply() }, contentPadding = PaddingValues(2.dp)) { Text(label) }
            }
        }
        Row {
            TextButton(onClick = { enabled = !enabled; prefs.edit().putBoolean("$accountKey.motion", enabled).apply() }) { Text(if(enabled) "Pause animation" else "Play animation") }
            TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text("Choose cover") }
        }
        if (cover != null) Slider(value = zoom, onValueChange = { zoom = it; prefs.edit().putFloat("$accountKey.zoom", it).apply() }, valueRange = 1f..2f)
    }
}

@Composable
internal fun CloudCartoonAvatar(modifier: Modifier = Modifier, variant: Int = 0) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = center
        drawCircle(listOf(Color(0xFFB8C9FF),Color(0xFFF2C5DF),Color(0xFFA9DFCF),Color(0xFFF4D5A4))[variant.coerceIn(0,3)],r,c)
        drawCircle(listOf(Color(0xFF435BA6),Color(0xFFA34F87),Color(0xFF287C75),Color(0xFFAA7646))[variant.coerceIn(0,3)],r*0.8f,Offset(c.x,c.y+r))
        drawOval(Color(0xFFF0BE9E),Offset(c.x-r*0.52f,c.y-r*0.68f),Size(r*1.04f,r*1.2f))
        drawArc(Color(0xFF29334D),180f,180f,true,Offset(c.x-r*0.6f,c.y-r*0.83f),Size(r*1.2f,r*0.85f))
        for(x in listOf(-0.22f,0.22f)) drawCircle(Color(0xFF29334D),r*0.065f,Offset(c.x+r*x,c.y-r*0.08f))
        drawArc(Color(0xFFAA655C),0f,180f,false,Offset(c.x-r*0.16f,c.y+r*0.12f),Size(r*0.32f,r*0.16f),style=Stroke(r*0.045f))
    }
}
