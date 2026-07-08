package com.despiertame.app.ui.alarm

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.despiertame.app.service.AlarmForegroundService
import com.despiertame.app.ui.theme.AlarmRed
import com.despiertame.app.ui.theme.OnAlarmRed

@Composable
fun AlarmScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AlarmRed)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "¡Llegando\na destino!",
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
            color = OnAlarmRed
        )

        Spacer(modifier = Modifier.height(64.dp))

        Button(
            onClick = {
                val stopIntent = Intent(context, AlarmForegroundService::class.java).apply {
                    action = AlarmForegroundService.ACTION_STOP
                }
                context.startForegroundService(stopIntent)
                onDismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OnAlarmRed,
                contentColor = AlarmRed
            )
        ) {
            Text(
                text = "Apagar",
                style = MaterialTheme.typography.headlineMedium
            )
        }
    }
}
