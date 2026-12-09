package com.example.flyjumper

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.flyjumper.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    // ViewBinding с backing property (требование ТЗ)
    private var _binding: ActivityMainBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Клик по всему экрану (кроме кнопки инфо) ведет в игру
        binding.clickArea.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java)
            startActivity(intent)
        }

        // Клик по кнопке "i" ведет на экран автора
        binding.btnInfo.setOnClickListener {
            val intent = Intent(this, AuthorActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        // При возвращении на главный экран обновляем рекорд
        updateRecordText()
    }

    private fun updateRecordText() {
        // Читаем рекорд из SharedPreferences
        val prefs = getSharedPreferences(getString(R.string.prefs_name), Context.MODE_PRIVATE)
        val bestScore = prefs.getInt(getString(R.string.prefs_record_key), 0)

        // Выводим рекорд на экран
        binding.tvRecord.text = getString(R.string.record_label, bestScore)
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}