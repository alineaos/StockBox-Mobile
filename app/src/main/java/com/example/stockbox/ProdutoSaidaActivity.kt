package com.example.stockbox

import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.stockbox.databinding.ActivityProdutoSaidaBinding


class ProdutoSaidaActivity : AppCompatActivity() {
    private lateinit var binding : ActivityProdutoSaidaBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        binding = ActivityProdutoSaidaBinding.inflate(layoutInflater)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(binding.main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        binding.btImportarNotaFiscal.setOnClickListener { importarNotaFiscal() }
        binding.btSalvarRegistro.setOnClickListener { salvarRegistro() }
        binding.btVoltar.setOnClickListener { voltar() }

        val opcoes = listOf("Venda", "Quebra", "Perda", "Furto", "Dano")

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            opcoes
        )

        binding.saidaOpcoes.setAdapter(adapter)

    }

    private fun importarNotaFiscal(){}
    private fun salvarRegistro(){}
    private fun voltar(){
        finish()
    }
}