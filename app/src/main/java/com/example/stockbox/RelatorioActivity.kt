package com.example.stockbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.stockbox.databinding.ActivityRelatorioBinding

class RelatorioActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRelatorioBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        binding = ActivityRelatorioBinding.inflate(layoutInflater)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(binding.main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btContagem.setOnClickListener {
            contagemProduto()
        }
        binding.btVoltar.setOnClickListener { voltar() }

    }

    private fun contagemProduto() {
        val telaContagem = Intent(this, ContagemActivity::class.java)
        startActivity(telaContagem)
    }

    private fun voltar() {
        finish()
    }
}