package com.example.medicinereminder.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.medicinereminder.view.theme.TealPrimary
import com.example.medicinereminder.view.theme.WarningAmber

@Composable
fun AlarmScreen(
    medicineName:String,
    onTaken:() ->Unit,
    onSnooze:() ->Unit
) {
    val pulse = rememberInfiniteTransition(label = "bell-pulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bell-scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ){
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = null,
            tint = TealPrimary,
            modifier = Modifier
                .size(120.dp)
                .scale(scale)
        )
        Spacer(Modifier.height(32.dp))

        Text(
            text = "Time to take your medicine",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = medicineName,
            style = MaterialTheme.typography.headlineLarge,
            color = TealPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(56.dp))

        Button(
            onClick = onTaken,
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(68.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
        ){
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(12.dp))
            Text("Taken", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        }

        Spacer(Modifier.height(20.dp))

        OutlinedButton(
            onClick = onSnooze,
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(60.dp),
            border = BorderStroke(2.dp, WarningAmber),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber)
        ){
            Icon(Icons.Default.Snooze, contentDescription = null, tint = WarningAmber)
            Spacer(Modifier.width(12.dp))
            Text("Snooze 5 minutes", style = MaterialTheme.typography.titleMedium, color = WarningAmber)
        }
    }

}
