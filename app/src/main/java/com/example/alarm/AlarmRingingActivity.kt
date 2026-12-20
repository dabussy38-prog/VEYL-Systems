package com.example.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.time.DateTimeUtils
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay

class AlarmRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val itemId = intent.getLongExtra(AlarmContracts.EXTRA_ITEM_ID, 0L)
        val title = intent.getStringExtra(AlarmContracts.EXTRA_TITLE) ?: "Cadence Alarm"
        val subtitle = intent.getStringExtra(AlarmContracts.EXTRA_SUBTITLE) ?: "Time for your routine"
        val snoozeMinutes = intent.getIntExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, 10)
        val soundUri = intent.getStringExtra(AlarmContracts.EXTRA_SOUND_URI)
        val vibrate = intent.getBooleanExtra(AlarmContracts.EXTRA_VIBRATE, true)
        val isSleep = intent.getBooleanExtra(AlarmContracts.EXTRA_IS_SLEEP, false)

        setContent {
            CadenceTheme(darkTheme = true) {
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        nowMillis = System.currentTimeMillis()
                        delay(1000L)
                    }
                }

                val currentMinute = DateTimeUtils.currentMinuteOfDay(nowMillis)
                val today = DateTimeUtils.todayEpochDay(nowMillis)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack,
                                    Color(0xFF17132B),
                                    ObsidianBlack
                                )
                            )
                        )
                        .systemBarsPadding()
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 36.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(ElectricViolet, CobaltBlue))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSleep) Icons.Rounded.Bedtime else Icons.Rounded.Alarm,
                                    contentDescription = "Active alarm",
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = DateTimeUtils.formatTime(currentMinute),
                                fontFamily = JetBrainsMono,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = DateTimeUtils.formatDateFull(today),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    sendBroadcast(
                                        Intent(this@AlarmRingingActivity, AlarmReceiver::class.java).apply {
                                            action = AlarmContracts.ACTION_SNOOZE_ALARM
                                            putExtra(AlarmContracts.EXTRA_ITEM_ID, itemId)
                                            putExtra(AlarmContracts.EXTRA_TITLE, title)
                                            putExtra(AlarmContracts.EXTRA_SUBTITLE, subtitle)
                                            putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                                            putExtra(AlarmContracts.EXTRA_SOUND_URI, soundUri)
                                            putExtra(AlarmContracts.EXTRA_VIBRATE, vibrate)
                                            putExtra(AlarmContracts.EXTRA_IS_SLEEP, isSleep)
                                        }
                                    )
                                    finish()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("alarm_snooze_button")
                            ) {
                                Icon(Icons.Rounded.Snooze, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Snooze ${snoozeMinutes}m")
                            }

                            Button(
                                onClick = {
                                    sendBroadcast(
                                        Intent(this@AlarmRingingActivity, AlarmReceiver::class.java).apply {
                                            action = AlarmContracts.ACTION_DISMISS_ALARM
                                            putExtra(AlarmContracts.EXTRA_ITEM_ID, itemId)
                                        }
                                    )
                                    finish()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("alarm_dismiss_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }
}
