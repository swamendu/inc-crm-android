package com.swamendu.incrm.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Quote
import com.swamendu.incrm.Quotes
import com.swamendu.incrm.R
import kotlinx.coroutines.delay

/**
 * Splash: logo settles, the name fades in, then one quote. Tap anywhere to
 * skip. Auto-advances after ~1.9s so it never becomes a wall.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val ctx = LocalContext.current
    val quote: Quote = remember { Quotes.next(ctx) }
    val showQuote = remember { com.swamendu.incrm.Prefs.splashQuote(ctx) }
    val showTagline = remember { com.swamendu.incrm.Prefs.splashTagline(ctx) }

    var logoIn by remember { mutableStateOf(false) }
    var nameIn by remember { mutableStateOf(false) }
    var quoteIn by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (logoIn) 1f else 0.72f,
        animationSpec = tween(520),
        label = "logo"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (logoIn) 1f else 0f,
        animationSpec = tween(420),
        label = "logoAlpha"
    )
    val nameAlpha by animateFloatAsState(
        targetValue = if (nameIn) 1f else 0f,
        animationSpec = tween(450),
        label = "name"
    )
    val quoteAlpha by animateFloatAsState(
        targetValue = if (quoteIn) 1f else 0f,
        animationSpec = tween(520),
        label = "quote"
    )

    fun finish() {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        logoIn = true
        delay(260)
        nameIn = true
        delay(240)
        quoteIn = true
        delay(1500)
        finish()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1B1E4A), Color(0xFF0B0D1A), Color(0xFF000000))
                )
            )
            .clickable { finish() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .scale(logoScale)
                    .alpha(logoAlpha)
            )

            Spacer(Modifier.height(18.dp))
            Text(
                "INC CRM",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                modifier = Modifier.alpha(nameAlpha)
            )
            if (showTagline) {
                Text(
                    "Insurance calling desk",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.5.sp,
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.alpha(nameAlpha)
                )
            }

            Spacer(Modifier.height(42.dp))

            if (showQuote) Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.07f),
                modifier = Modifier.fillMaxWidth().alpha(quoteAlpha)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        quote.category.uppercase(),
                        color = Color(0xFF9BA6FF),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(Modifier.height(7.dp))
                    Text(
                        "\u201C${quote.text}\u201D",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(0.35f).height(2.dp),
                color = Color(0xFF9BA6FF).copy(alpha = 0.8f),
                trackColor = Color.White.copy(alpha = 0.12f)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "tap to continue",
                color = Color.White.copy(alpha = 0.35f),
                fontSize = 9.5.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
