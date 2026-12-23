package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.WalkRepository
import com.example.data.local.CaminataDatabase
import com.example.data.local.PersistedActiveSession
import com.example.data.local.WalkPreferences
import com.example.data.local.WalkSession
import com.example.util.WalkMotivator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class WalkTrackingService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var preferences: WalkPreferences
    private lateinit var repository: WalkRepository
    private lateinit var notificationManager: NotificationManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var activeSensor: Sensor? = null
    private var sensorSource: SensorSource = SensorSource.NONE

    private var isTracking = false
    private var startMillis = 0L
    private var goalSteps = 4000
    private var currentSteps = 0
    private var lastMilestone = 0
    private var stepCounterBaseline = -1f
    private var lastSavedStepSnapshot = 0

    // Accelerometer fallback state
    private var gravity = 9.81f
    private var linearSmooth = 0f
    private var peakArmed = true
    private var lastStepTimeNs = 0L

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        preferences = WalkPreferences(this)
        repository = WalkRepository(CaminataDatabase.getInstance(this).walkDao(), preferences)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val requestedGoal = intent.getIntExtra(
                    EXTRA_GOAL_STEPS,
                    preferences.getCurrentSettings().walkGoalSteps
                )
                startWalkTracking(requestedGoal, isResume = false)
            }
            ACTION_STOP -> {
                stopWalkTrackingAndSave()
            }
            ACTION_UPDATE_GOAL -> {
                val updatedGoal = intent.getIntExtra(EXTRA_GOAL_STEPS, goalSteps)
                if (isTracking && updatedGoal > 0) {
                    goalSteps = updatedGoal
                    persistSnapshot()
                    WalkTrackingState.update { it.copy(goalSteps = goalSteps) }
                    updateOngoingNotification()
                }
            }
            else -> {
                // Sticky restart recovery if OS killed service while walking with screen off
                val saved = preferences.loadActiveSession()
                if (saved.isActive) {
                    goalSteps = saved.goalSteps
                    startMillis = saved.startMillis
                    currentSteps = saved.steps
                    lastMilestone = saved.lastMilestone
                    stepCounterBaseline = saved.stepCounterBaseline
                    startWalkTracking(goalSteps, isResume = true)
                } else {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun startWalkTracking(requestedGoal: Int, isResume: Boolean) {
        if (!isResume) {
            if (isTracking) return
            startMillis = System.currentTimeMillis()
            goalSteps = requestedGoal.coerceAtLeast(100)
            currentSteps = 0
            lastMilestone = 0
            stepCounterBaseline = -1f
            lastSavedStepSnapshot = 0
        }

        val initialNotification = buildOngoingNotification()
        val started = startForegroundSafely(initialNotification)
        if (!started) {
            isTracking = false
            preferences.clearActiveSession()
            WalkTrackingState.update {
                it.copy(
                    isTracking = false,
                    errorMessage = "Permite el acceso a Actividad física para registrar pasos con la pantalla apagada."
                )
            }
            stopSelf()
            return
        }

        isTracking = true
        acquireWakeLock()
        registerBestStepSensor()
        persistSnapshot()

        WalkTrackingState.update {
            it.copy(
                isTracking = true,
                startMillis = startMillis,
                steps = currentSteps,
                goalSteps = goalSteps,
                lastMilestone = lastMilestone,
                sensorSource = sensorSource,
                errorMessage = if (sensorSource == SensorSource.NONE) {
                    "Este dispositivo no dispone de sensor de pasos ni acelerómetro."
                } else {
                    null
                }
            )
        }

        startNotificationTicker()
    }

    private fun startForegroundSafely(notification: Notification): Boolean {
        return try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
            } else {
                0
            }
            ServiceCompat.startForeground(this, ONGOING_NOTIFICATION_ID, notification, fgsType)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun registerBestStepSensor() {
        sensorManager.unregisterListener(this)
        val stepCounter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        val stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        when {
            stepCounter != null -> {
                activeSensor = stepCounter
                sensorSource = SensorSource.STEP_COUNTER
                // Batch latency of 0 ensures responsive live updates; hardware keeps counting in doze/screen-off
                sensorManager.registerListener(this, stepCounter, SensorManager.SENSOR_DELAY_FASTEST)
            }
            stepDetector != null -> {
                activeSensor = stepDetector
                sensorSource = SensorSource.STEP_DETECTOR
                sensorManager.registerListener(this, stepDetector, SensorManager.SENSOR_DELAY_FASTEST)
            }
            accelerometer != null -> {
                activeSensor = accelerometer
                sensorSource = SensorSource.ACCELEROMETER
                gravity = 9.81f
                linearSmooth = 0f
                peakArmed = true
                lastStepTimeNs = 0L
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            }
            else -> {
                activeSensor = null
                sensorSource = SensorSource.NONE
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isTracking || event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val totalSinceBoot = event.values.firstOrNull() ?: return
                if (stepCounterBaseline < 0f) {
                    stepCounterBaseline = totalSinceBoot - currentSteps
                    persistSnapshot()
                } else if (totalSinceBoot < stepCounterBaseline) {
                    // Handle sensor reset / reboot edge case gracefully
                    stepCounterBaseline = totalSinceBoot - currentSteps
                }
                val computed = (totalSinceBoot - stepCounterBaseline).toInt().coerceAtLeast(0)
                if (computed != currentSteps) {
                    currentSteps = computed
                    onStepsUpdated()
                }
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                currentSteps += event.values.size.coerceAtLeast(1)
                onStepsUpdated()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (event.values.size < 3) return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt(x * x + y * y + z * z)
                gravity = 0.85f * gravity + 0.15f * magnitude
                val linear = magnitude - gravity
                linearSmooth = 0.6f * linearSmooth + 0.4f * linear
                val nowNs = event.timestamp
                if (peakArmed && linearSmooth > ACCEL_STEP_THRESHOLD) {
                    val elapsedMs = (nowNs - lastStepTimeNs) / 1_000_000L
                    if (lastStepTimeNs == 0L || elapsedMs >= MIN_STEP_INTERVAL_MS) {
                        peakArmed = false
                        lastStepTimeNs = nowNs
                        currentSteps += 1
                        onStepsUpdated()
                    }
                } else if (!peakArmed && linearSmooth < ACCEL_RESET_THRESHOLD) {
                    peakArmed = true
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not needed
    }

    private fun onStepsUpdated() {
        checkMilestones()
        if (currentSteps - lastSavedStepSnapshot >= 10) {
            lastSavedStepSnapshot = currentSteps
            persistSnapshot()
        }
        WalkTrackingState.update {
            it.copy(steps = currentSteps, goalSteps = goalSteps)
        }
        updateOngoingNotification()
    }

    private fun checkMilestones() {
        if (goalSteps <= 0) return
        val pct = (currentSteps * 100) / goalSteps
        val milestones = listOf(150, 125, 100, 75, 50, 25)
        val reached = milestones.firstOrNull { pct >= it && it > lastMilestone } ?: return

        lastMilestone = reached
        persistSnapshot()
        val (title, message) = WalkMotivator.milestoneMessage(reached)
        WalkTrackingState.update {
            it.copy(
                lastMilestone = reached,
                celebration = MilestoneCelebration(
                    id = System.currentTimeMillis(),
                    milestonePercent = reached,
                    title = title,
                    message = message
                )
            )
        }
        if (preferences.getCurrentSettings().milestoneNotificationsEnabled) {
            triggerGentleVibration(isGoalReached = reached >= 100)
            showMilestoneNotification(title, message, reached)
        }
    }

    private fun stopWalkTrackingAndSave() {
        val wasTracking = isTracking
        val sessionStart = startMillis
        val sessionEnd = System.currentTimeMillis()
        val sessionSteps = currentSteps
        val sessionGoal = goalSteps

        isTracking = false
        tickerJob?.cancel()
        sensorManager.unregisterListener(this)
        releaseWakeLock()
        preferences.clearActiveSession()

        val settings = preferences.getCurrentSettings()
        val distMeters = WalkRepository.calculateDistanceMeters(sessionSteps, settings.strideMeters)
        val calories = WalkRepository.calculateCalories(sessionSteps, settings.userWeightKg)
        val achieved = sessionSteps >= sessionGoal && sessionGoal > 0

        WalkTrackingState.update {
            it.copy(
                isTracking = false,
                startMillis = 0L,
                steps = 0,
                lastMilestone = 0,
                lastSavedWalk = if (wasTracking && (sessionEnd - sessionStart >= 2000L || sessionSteps > 0)) {
                    SavedWalkSummary(
                        id = System.currentTimeMillis(),
                        steps = sessionSteps,
                        goalSteps = sessionGoal,
                        durationMillis = (sessionEnd - sessionStart).coerceAtLeast(1000L),
                        distanceMeters = distMeters,
                        calories = calories,
                        goalAchieved = achieved
                    )
                } else {
                    null
                }
            )
        }

        if (wasTracking && (sessionEnd - sessionStart >= 2000L || sessionSteps > 0)) {
            val session = WalkSession(
                startedAtMillis = sessionStart,
                endedAtMillis = sessionEnd,
                steps = sessionSteps,
                goalSteps = sessionGoal,
                distanceMeters = distMeters,
                calories = calories,
                goalAchieved = achieved
            )
            serviceScope.launch {
                try {
                    repository.insertSession(session)
                } finally {
                    ServiceCompat.stopForeground(this@WalkTrackingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        } else {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startNotificationTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive && isTracking) {
                delay(5_000L)
                if (isTracking) {
                    persistSnapshot()
                    updateOngoingNotification()
                }
            }
        }
    }

    private fun persistSnapshot() {
        preferences.saveActiveSession(
            PersistedActiveSession(
                isActive = isTracking,
                startMillis = startMillis,
                goalSteps = goalSteps,
                steps = currentSteps,
                lastMilestone = lastMilestone,
                stepCounterBaseline = stepCounterBaseline,
                sensorTypeLabel = sensorSource.labelEs
            )
        )
    }

    private fun updateOngoingNotification() {
        notificationManager.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification())
    }

    private fun buildOngoingNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, WalkTrackingService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val elapsed = (System.currentTimeMillis() - startMillis).coerceAtLeast(0L)
        val pct = if (goalSteps > 0) ((currentSteps * 100) / goalSteps).coerceAtMost(100) else 0
        val title = "${WalkMotivator.formatInt(currentSteps)} / ${WalkMotivator.formatInt(goalSteps)} pasos ($pct%)"
        val content = if (currentSteps >= goalSteps) {
            "¡Meta lograda! · Tiempo ${WalkMotivator.formatDurationClock(elapsed)}"
        } else {
            "Caminata activa · ${WalkMotivator.formatDurationClock(elapsed)} · Pantalla apagada OK"
        }

        return NotificationCompat.Builder(this, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_stat_walk)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(goalSteps.coerceAtLeast(1), currentSteps.coerceAtMost(goalSteps.coerceAtLeast(1)), false)
            .setContentIntent(openPendingIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
            .build()
    }

    private fun showMilestoneNotification(title: String, message: String, percent: Int) {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            200 + percent,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_MILESTONE)
            .setSmallIcon(R.drawable.ic_stat_walk)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPendingIntent)
            .build()
        try {
            notificationManager.notify(MILESTONE_NOTIFICATION_BASE_ID + percent, notification)
        } catch (_: SecurityException) {
            // Notifications permission might be denied; UI celebration still displays
        }
    }

    private fun triggerGentleVibration(isGoalReached: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = if (isGoalReached) longArrayOf(0, 120, 80, 160, 80, 220) else longArrayOf(0, 100)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isGoalReached) 300L else 100L)
            }
        } catch (_: Exception) {
            // Ignore haptic issues on devices without vibrator
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val trackingChannel = NotificationChannel(
                CHANNEL_TRACKING,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val milestoneChannel = NotificationChannel(
                CHANNEL_MILESTONE,
                getString(R.string.notification_milestone_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_milestone_channel_desc)
            }
            notificationManager.createNotificationChannel(trackingChannel)
            notificationManager.createNotificationChannel(milestoneChannel)
        }
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) return
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "CaminataLog::StepTrackingWakeLock"
            ).apply {
                setReferenceCounted(false)
                // Cap wake lock at 6 hours to prevent accidental infinite drain
                acquire(6 * 60 * 60 * 1000L)
            }
        } catch (_: Exception) {
            // Hardware step counter still functions if wake lock fails
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
            // Safe ignore
        } finally {
            wakeLock = null
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        sensorManager.unregisterListener(this)
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.action.WALK_START"
        const val ACTION_STOP = "com.example.action.WALK_STOP"
        const val ACTION_UPDATE_GOAL = "com.example.action.WALK_UPDATE_GOAL"
        const val EXTRA_GOAL_STEPS = "extra_goal_steps"

        private const val CHANNEL_TRACKING = "caminatalog_tracking"
        private const val CHANNEL_MILESTONE = "caminatalog_milestones"
        private const val ONGOING_NOTIFICATION_ID = 1001
        private const val MILESTONE_NOTIFICATION_BASE_ID = 2000

        private const val ACCEL_STEP_THRESHOLD = 1.85f
        private const val ACCEL_RESET_THRESHOLD = 0.65f
        private const val MIN_STEP_INTERVAL_MS = 280L

        fun start(context: Context, goalSteps: Int) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_GOAL_STEPS, goalSteps)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun updateGoal(context: Context, goalSteps: Int) {
            val intent = Intent(context, WalkTrackingService::class.java).apply {
                action = ACTION_UPDATE_GOAL
                putExtra(EXTRA_GOAL_STEPS, goalSteps)
            }
            context.startService(intent)
        }
    }
}
