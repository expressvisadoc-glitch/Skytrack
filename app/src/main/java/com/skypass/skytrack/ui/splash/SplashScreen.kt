package com.skypass.skytrack.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skypass.skytrack.R
import com.skypass.skytrack.ui.theme.HeroColors
import com.skypass.skytrack.ui.theme.SkyType
import kotlinx.coroutines.delay

/** Dark brand splash from the design: clock mark, SKYTRACK, Skypass Visa Services, faint tick ring behind */
@Composable
fun SplashScreen(onFinished: () -> Unit = {}) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(0.92f, tween(durationMillis = 1400, easing = LinearEasing))
        delay(200)
        progress.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        delay(250)
        onFinished()
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF131313))) {
        Image(
            painter = painterResource(R.drawable.splash_ticks),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Image(painterResource(R.drawable.skytrack_mark), contentDescription = "SkyTrack", modifier = Modifier.size(132.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SKYTRACK", style = SkyType.bigNumber.copy(letterSpacing = 4.8.sp), color = HeroColors.text)
                Text("Skypass Visa Services", style = SkyType.body.copy(fontSize = 15.sp), color = HeroColors.text2)
            }
            // Loading progress (kept from the previous splash)
            Box(Modifier.padding(top = 10.dp).width(120.dp).height(3.dp).clip(CircleShape).background(Color(0x1FFFFFFF))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress.value).clip(CircleShape).background(HeroColors.red))
            }
        }
        Text(
            "Secure enterprise mobility",
            style = SkyType.caption,
            color = HeroColors.text3,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp)
        )
    }
}
