package com.example.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AlarmRingingService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == AlarmContracts.ACTION_STOP_ALARM_SERVICE) {
            stopAlarmPlayback()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val itemId = intent?.getLongExtra(AlarmContracts.EXTRA_ITEM_ID, 0L) ?: 0L
        val title = intent?.getStringExtra(AlarmContracts.EXTRA_TITLE) ?: "Cadence Alarm"
        val subtitle = intent?.getStringExtra(AlarmContracts.EXTRA_SUBTITLE) ?: "Scheduled routine"
        val snoozeMinutes = intent?.getIntExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, 10) ?: 10
        val soundUri = intent?.getStringExtra(AlarmContracts.EXTRA_SOUND_URI)
        val vibrate = intent?.getBooleanExtra(AlarmContracts.EXTRA_VIBRATE, true) ?: true
        val isSleep = intent?.getBooleanExtra(AlarmContracts.EXTRA_IS_SLEEP, false) ?: false

        val notification = NotificationHelper.buildAlarmNotification(
            context = this,
            alarmId = itemId,
            title = title,
            subtitle = subtitle,
            snoozeMinutes = snoozeMinutes,
            soundUri = soundUri,
            vibrate = vibrate,
            isSleepWakeUp = isSleep
        )
        startForeground(AlarmContracts.ALARM_FOREGROUND_NOTIFICATION_ID, notification)

        startAlarmSound(soundUri)
        if (vibrate) {
            startVibration()
        }

        return START_STICKY
    }

    private fun startAlarmSound(customUriString: String?) {
        stopAlarmSound()
        val candidateUris = listOfNotNull(
            customUriString?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() },
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        )

        for (uri in candidateUris) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@AlarmRingingService, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                return
            } catch (_: Exception) {
                // Try next fallback alarm URI
            }
        }
    }

    private fun startVibration() {
        stopVibration()
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator = vib
        if (vib == null || !vib.hasVibrator()) return

        val pattern = longArrayOf(0L, 600L, 400L, 600L, 800L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun stopAlarmSound() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.reset()
                it.release()
            }
        }
        mediaPlayer = null
    }

    private fun stopVibration() {
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun stopAlarmPlayback() {
        stopAlarmSound()
        stopVibration()
    }

    override fun onDestroy() {
        stopAlarmPlayback()
        super.onDestroy()
    }
}
