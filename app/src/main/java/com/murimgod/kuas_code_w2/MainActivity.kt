package com.murimgod.kuas_code_w2

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.murimgod.kuas_code_w2.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences
    private var counter = 0

    companion object {
        private const val PREFS_NAME = "kuas_counter"
        private const val KEY_COUNTER = "counter_value"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Load saved counter value
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        counter = prefs.getInt(KEY_COUNTER, 0)
        updateDisplay()

        // Button listeners
        binding.btnPlus.setOnClickListener {
            counter++
            updateDisplay()
            saveCounter()
            animateCounter()
        }

        binding.btnMinus.setOnClickListener {
            counter--
            updateDisplay()
            saveCounter()
            animateCounter()
        }

        binding.btnReset.setOnClickListener {
            counter = 0
            updateDisplay()
            saveCounter()
            animateReset()
        }
    }

    private fun updateDisplay() {
        binding.tvCounter.text = counter.toString()
        val liters = counter * 0.5
        binding.tvLiters.text = String.format("%.1f L of water", liters)
        updateColors()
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

    private fun saveCounter() {
        prefs.edit().putInt(KEY_COUNTER, counter).apply()
    }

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
}