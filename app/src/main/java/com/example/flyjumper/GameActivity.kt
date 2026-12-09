package com.example.flyjumper

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.example.flyjumper.databinding.ActivityGameBinding

class GameActivity : AppCompatActivity() {

    private var _binding: ActivityGameBinding? = null
    private val binding get() = _binding!!
    private var gameView: GameView? = null
    private var isPausedState = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = getColor(R.color.skyBottom)
        _binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutGameOver.visibility = View.GONE
        binding.tvScore.visibility = View.GONE

        gameView = GameView(this, null)
        binding.gameContainer.addView(gameView)

        gameView?.onGameOver = { finalScore ->
            showGameOver(finalScore)
        }

        // Кнопка ПАУЗЫ
        binding.btnPause.setOnClickListener {
            if (!isPausedState) {
                gameView?.pauseGame()
                showPauseScreen()
            } else {
                gameView?.resumeGame()
                hidePauseScreen()
            }
        }

        // Кнопка "ПРОДОЛЖИТЬ" / "ИГРАТЬ СНОВА"
        binding.btnPlayAgain.setOnClickListener {
            if (isPausedState) {
                gameView?.resumeGame()
                hidePauseScreen()
            } else {
                recreate()
            }
        }

        // Кнопка "В МЕНЮ" / "НА ГЛАВНУЮ"
        binding.btnGoHome.setOnClickListener {
            finish()
        }
    }

    private fun showPauseScreen() {
        isPausedState = true
        binding.layoutGameOver.visibility = View.VISIBLE

        // Показываем экран паузы
        binding.tvGameOverTitle.text = "ПАУЗА"
        binding.tvFinalScore.visibility = View.GONE
        binding.tvBestScore.visibility = View.GONE
        binding.tvNewRecord.visibility = View.GONE

        binding.btnPlayAgain.text = "ПРОДОЛЖИТЬ"
        binding.btnGoHome.text = getString(R.string.btn_go_home)

        binding.btnPause.visibility = View.GONE
    }

    private fun hidePauseScreen() {
        isPausedState = false
        binding.layoutGameOver.visibility = View.GONE
        binding.btnPause.visibility = View.VISIBLE
    }

    private fun showGameOver(finalScore: Int) {
        isPausedState = false
        binding.layoutGameOver.visibility = View.VISIBLE
        binding.btnPause.visibility = View.GONE

        // Показываем экран крушения
        binding.tvGameOverTitle.text = getString(R.string.game_over_title)
        binding.tvFinalScore.visibility = View.VISIBLE
        binding.tvFinalScore.text = getString(R.string.your_score, finalScore)
        binding.tvBestScore.visibility = View.VISIBLE

        binding.btnPlayAgain.text = getString(R.string.btn_play_again)
        binding.btnGoHome.text = getString(R.string.btn_go_home)

        // Сохранение рекорда
        val prefs = getSharedPreferences(getString(R.string.prefs_name), Context.MODE_PRIVATE)
        val bestScore = prefs.getInt(getString(R.string.prefs_record_key), 0)

        if (finalScore > bestScore) {
            prefs.edit().putInt(getString(R.string.prefs_record_key), finalScore).apply()
            binding.tvBestScore.text = getString(R.string.your_record, finalScore)
            binding.tvNewRecord.visibility = View.VISIBLE
        } else {
            binding.tvBestScore.text = getString(R.string.your_record, bestScore)
            binding.tvNewRecord.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
        gameView = null
    }
}