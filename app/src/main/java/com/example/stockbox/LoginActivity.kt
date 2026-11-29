package com.example.stockbox

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.stockbox.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    val usuario = "moveisfatec@gmail.com"
    val senha = "12345678"

    override fun onCreate(savedInstanceState: Bundle?) {
        binding = ActivityLoginBinding.inflate(layoutInflater)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(binding.main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btEntrar.setOnClickListener {
            entrar()
        }

        binding.btSair.setOnClickListener {
            sair()
        }
    }


    private fun entrar() {
        if (binding.etUsuario.text.contentEquals(usuario) && binding.etSenha.text.contentEquals(senha)
        ) {
            val telaInicial = Intent(this, InicialActivity::class.java)
            startActivity(telaInicial)
        } else {
            Toast.makeText(this, "Usuário ou Senha Inválido", Toast.LENGTH_SHORT).show();
        }

    }
    private fun sair() {
        finishAffinity()
    }
}