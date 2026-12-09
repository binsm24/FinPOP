package com.finpop.app.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finpop.app.R

@Composable
internal fun FinPopLoadingScreen(
    message: String,
    onExit: (() -> Unit)? = null,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val artHeight = minOf(320.dp, maxHeight * 0.48f, maxWidth * 1.35f)
        Column(
            Modifier.widthIn(max = 320.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.finpop_loading_popcorn),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(artHeight),
                contentScale = ContentScale.Fit,
            )
            Text(
                "금융 지식을 팝콘처럼 튀기는 중",
                color = TicketInk, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
            )
            Text(message, color = Color(0xFF475569), fontSize = 14.sp, textAlign = TextAlign.Center)
            LinearProgressIndicator(
                Modifier.padding(top = 10.dp).fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                color = TicketBlue, trackColor = TicketLine,
            )
            if (onExit != null) TextButton(onClick = onExit) { Text("로그인 화면으로") }
        }
    }
}
