package com.murimgod.kuas_code_w2

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.murimgod.kuas_code_w2.databinding.ActivityMainBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences
    private var counter = 0
    private var dailyGoal = 8 // default goal: 8 bottles
    private var isInitializing = true
    private var wasGoalReached = false
    private var lastGoalValue = 8
    private var lastProgressValue = 0

    companion object {
        private const val PREFS_NAME = "kuas_water_tracker"
        private const val KEY_COUNTER = "counter_value"
        private const val KEY_DAILY_GOAL = "daily_goal"
        // Keys for per-day storage: "day_YYYY-MM-DD"
        private const val KEY_DAY_PREFIX = "day_"
        private const val KEY_LAST_ACTIVE_DATE = "last_active_date"
    }

    private fun todayKey(): String {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "$KEY_DAY_PREFIX$today"
    }

    private fun yesterdayKey(): String {
        val yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "$KEY_DAY_PREFIX$yesterday"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Load saved values
        loadData()
        updateDisplay()
        showReflection()
        isInitializing = false

        // ── Goal text watcher ──
        binding.etGoal.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateGoalProgress()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        // ── Counter buttons ──
        binding.btnPlus.setOnClickListener {
            counter++
            updateDisplay()
            animateCounter()
        }

        binding.btnMinus.setOnClickListener {
            if (counter > 0) {
                counter--
                updateDisplay()
                animateCounter()
            }
        }

        binding.btnReset.setOnClickListener {
            counter = 0
            updateDisplay()
            animateReset()
        }

        // ── Save button ──
        binding.btnSave.setOnClickListener {
            saveData()
            Snackbar.make(binding.root, "Data successfully saved 😊", Snackbar.LENGTH_SHORT)
                .setBackgroundTint(getColor(R.color.surface_container_high))
                .setTextColor(getColor(R.color.on_surface))
                .show()
            // Animate the save button briefly
            binding.btnSave.animate()
                .scaleX(0.95f).scaleY(0.95f)
                .setDuration(80)
                .withEndAction {
                    binding.btnSave.animate()
                        .scaleX(1f).scaleY(1f)
                        .setDuration(120)
                        .start()
                }
                .start()
        }
    }

    // ── Data Management ──

    private fun loadData() {
        dailyGoal = prefs.getInt(KEY_DAILY_GOAL, 8)
        val lastActiveDate = prefs.getString(KEY_LAST_ACTIVE_DATE, null)
        val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

        if (lastActiveDate == todayStr) {
            // Same day → restore the current counter
            counter = prefs.getInt(todayKey(), 0)
        } else {
            // New day → start fresh counter
            counter = 0
        }

        // Show goal in the input field
        binding.etGoal.setText(dailyGoal.toString())

        lastGoalValue = dailyGoal
        wasGoalReached = (counter >= dailyGoal) && (dailyGoal > 0) && (counter > 0)
        lastProgressValue = if (dailyGoal > 0) {
            ((counter.toFloat() / dailyGoal) * 100).toInt().coerceIn(0, 100)
        } else {
            0
        }
    }

    private fun saveData() {
        // Read goal from the input field
        val goalText = binding.etGoal.text.toString().trim()
        dailyGoal = if (goalText.isNotEmpty()) goalText.toIntOrNull() ?: dailyGoal else dailyGoal

        val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        prefs.edit()
            .putInt(todayKey(), counter)               // Save today's intake
            .putInt(KEY_DAILY_GOAL, dailyGoal)         // Save goal
            .putString(KEY_LAST_ACTIVE_DATE, todayStr) // Mark today as last active
            .putInt(KEY_COUNTER, counter)              // Backward-compat counter
            .apply()

        updateDisplay() // Refresh progress after saving new goal
    }

    // ── Reflection Message ──

    private fun showReflection() {
        val yesterdayIntake = prefs.getInt(yesterdayKey(), -1)
        val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val lastActiveDate = prefs.getString(KEY_LAST_ACTIVE_DATE, null)

        val cupsToGo = (dailyGoal - counter).coerceAtLeast(0)

        val reflectionMsg = buildString {
            if (yesterdayIntake >= 0) {
                append("You drank $yesterdayIntake cups of water yesterday. ")
            }
            if (lastActiveDate == todayStr || counter > 0) {
                append("Today, you have drunk $counter cups")
                if (cupsToGo > 0) {
                    append(", with $cupsToGo cups to go.")
                } else {
                    append(". 🎉 Goal reached!")
                }
            } else {
                if (yesterdayIntake < 0) {
                    append("Welcome! Set your daily goal and start tracking. 💧")
                } else {
                    append("Start drinking water today! Your goal is $dailyGoal cups. 💪")
                }
            }
        }

        binding.tvReflection.text = reflectionMsg
        binding.reflectionCard.visibility = android.view.View.VISIBLE
    }

    // ── Display Updates ──

    private fun updateDisplay() {
        binding.tvCounter.text = counter.toString()
        val liters = counter * 0.5
        binding.tvLiters.text = String.format("%.1f L of water", liters)
        updateColors()
        updateGoalProgress()
    }

    private fun updateGoalProgress() {
        val goalText = binding.etGoal.text.toString().trim()
        val currentGoal = if (goalText.isNotEmpty()) goalText.toIntOrNull() ?: dailyGoal else dailyGoal

        val cupsToGo = (currentGoal - counter).coerceAtLeast(0)
        val isNowReached = (counter >= currentGoal) && (currentGoal > 0) && (counter > 0)

        if (!isInitializing) {
            if (currentGoal > lastGoalValue) {
                // Rollback progress bar and text smoothly when goal is increased
                animateGoalRollback(lastGoalValue, currentGoal)
            }

            if (isNowReached && !wasGoalReached) {
                playGoalReachedCelebration()
            } else if (!isNowReached && wasGoalReached) {
                animateGoalUnreached()
            }
        } else {
            // Set initial progress bar indicator color on startup
            if (isNowReached) {
                binding.progressGoal.setIndicatorColor(getColor(R.color.state_green_light))
            } else {
                binding.progressGoal.setIndicatorColor(getColor(R.color.tertiary))
            }
        }

        wasGoalReached = isNowReached
        lastGoalValue = currentGoal

        val oldText = binding.tvCupsToGo.text.toString()
        val newText = if (cupsToGo > 0) {
            "$cupsToGo to go"
        } else if (counter > 0) {
            "✅ Done!"
        } else {
            ""
        }

        if (oldText != newText) {
            binding.tvCupsToGo.animate()
                .alpha(0f)
                .scaleX(0.8f)
                .scaleY(0.8f)
                .setDuration(120)
                .withEndAction {
                    binding.tvCupsToGo.text = newText
                    binding.tvCupsToGo.animate()
                        .alpha(1f)
                        .scaleX(1.15f)
                        .scaleY(1.15f)
                        .setDuration(150)
                        .setInterpolator(OvershootInterpolator(2.5f))
                        .withEndAction {
                            binding.tvCupsToGo.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start()
                        }
                        .start()
                }
                .start()
        } else {
            binding.tvCupsToGo.text = newText
        }

        // Progress bar smooth interpolation
        val progress = if (currentGoal > 0) {
            ((counter.toFloat() / currentGoal) * 100).toInt().coerceIn(0, 100)
        } else {
            0
        }

        if (progress != lastProgressValue) {
            animateProgressBar(lastProgressValue, progress)
            lastProgressValue = progress
        }
    }

    private fun updateColors() {
        val bgColor: Int
        val numberColor: Int

        when {
            counter <= -10 -> {
                bgColor = getColor(R.color.state_red)
                numberColor = getColor(R.color.state_red_light)
            }
            counter <= -5 -> {
                bgColor = getColor(R.color.state_orange)
                numberColor = getColor(R.color.state_orange_light)
            }
            counter >= 10 -> {
                bgColor = getColor(R.color.state_green)
                numberColor = getColor(R.color.state_green_light)
            }
            else -> {
                bgColor = getColor(R.color.surface_container)
                numberColor = getColor(R.color.primary)
            }
        }

        binding.counterCard.setCardBackgroundColor(bgColor)
        binding.tvCounter.setTextColor(numberColor)
    }

    // ── Animations ──

    private fun animateCounter() {
        binding.tvCounter.animate()
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(100)
            .setInterpolator(OvershootInterpolator())
            .withEndAction {
                binding.tvCounter.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }

    private fun animateReset() {
        binding.tvCounter.animate()
            .alpha(0f)
            .setDuration(100)
            .withEndAction {
                updateDisplay()
                binding.tvCounter.animate()
                    .alpha(1f)
                    .setDuration(200)
                    .start()
            }
            .start()
    }

    private var currentAnimator: android.animation.ValueAnimator? = null

    private fun animateProgressBar(fromProgress: Int, toProgress: Int) {
        currentAnimator?.cancel()
        currentAnimator = android.animation.ValueAnimator.ofInt(fromProgress, toProgress).apply {
            duration = 600
            interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener { animator ->
                val animatedValue = animator.animatedValue as Int
                binding.progressGoal.progress = animatedValue
            }
            start()
        }
    }

    private fun animateGoalRollback(oldGoal: Int, newGoal: Int) {
        // Subtle bounce feedback that goal was raised and progress rolled back
        binding.progressGoal.animate()
            .scaleX(0.96f)
            .scaleY(0.96f)
            .setDuration(150)
            .withEndAction {
                binding.progressGoal.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()

        binding.etGoal.animate()
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setDuration(150)
            .withEndAction {
                binding.etGoal.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()
    }

    private fun animateGoalUnreached() {
        // Reset progress bar color back to tertiary (Cyan accent)
        binding.progressGoal.setIndicatorColor(getColor(R.color.tertiary))

        // Card settle/rollback animation
        binding.counterCard.animate()
            .translationY(15f)
            .setDuration(120)
            .withEndAction {
                binding.counterCard.animate()
                    .translationY(0f)
                    .setDuration(120)
                    .start()
            }
            .start()

        binding.goalCard.animate()
            .translationY(15f)
            .setDuration(120)
            .withEndAction {
                binding.goalCard.animate()
                    .translationY(0f)
                    .setDuration(120)
                    .start()
            }
            .start()
    }

    private fun playGoalReachedCelebration() {
        // Satisfying, punchy overshoot animation on cards
        binding.counterCard.animate()
            .scaleX(1.06f)
            .scaleY(1.06f)
            .setDuration(220)
            .setInterpolator(OvershootInterpolator(3f))
            .withEndAction {
                binding.counterCard.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()

        binding.goalCard.animate()
            .scaleX(1.04f)
            .scaleY(1.04f)
            .setDuration(260)
            .setInterpolator(OvershootInterpolator(2.5f))
            .withEndAction {
                binding.goalCard.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150)
                    .start()
            }
            .start()

        // Highlight progress bar with gorgeous victory green
        binding.progressGoal.setIndicatorColor(getColor(R.color.state_green_light))

        // Spawn a burst of floating emoji particles (water droplets, sparkles, etc.)
        val emojis = listOf("💧", "🎉", "✨", "🌟", "👏", "🌈", "🥤", "💙", "🥳", "💦")
        val container = binding.rootContainer

        val width = container.width
        val height = container.height

        for (i in 0 until 24) {
            val textView = android.widget.TextView(this).apply {
                text = emojis.random()
                textSize = (20..38).random().toFloat()
                alpha = 0f
                x = (0..width).random().toFloat()
                y = height.toFloat() + (0..200).random().toFloat()
            }

            container.addView(textView)

            val delay = (0..500).random().toLong()
            val duration = (1600..2600).random().toLong()
            val targetX = textView.x + (-150..150).random()
            val targetY = -120f

            textView.animate()
                .alpha(1f)
                .translationX(targetX - textView.x)
                .translationY(targetY - textView.y)
                .rotation((180..720).random().toFloat() * if (java.util.Random().nextBoolean()) 1f else -1f)
                .scaleX(1.4f)
                .scaleY(1.4f)
                .setStartDelay(delay)
                .setDuration(duration)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .withEndAction {
                    container.removeView(textView)
                }
                .start()
        }
    }
}