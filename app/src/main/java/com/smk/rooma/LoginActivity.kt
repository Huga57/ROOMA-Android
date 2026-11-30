package com.smk.rooma

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.smk.rooma.data.Repo
import com.smk.rooma.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Session.isLoggedIn(this)) {
            goToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Siapkan database + data contoh sekali saja.
        lifecycleScope.launch { Repo.ensureSeeded(this@LoginActivity) }

        binding.loginButton.setOnClickListener { doLogin() }

        binding.demoAdmin.setOnClickListener { fill("admin@admin.smktelkom-pwt.sch.id", "Admin7510") }
        binding.demoTeacher.setOnClickListener { fill("ibu.peri@smktelkom-pwt.sch.id", "Nadia0mdpl") }
        binding.demoStudent.setOnClickListener { fill("47@student.smktelkom-pwt.sch.id", "hihuuu123") }
    }

    private fun fill(email: String, password: String) {
        binding.emailInput.setText(email)
        binding.passwordInput.setText(password)
        binding.errorText.visibility = View.GONE
    }

    private fun doLogin() {
        val email = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()

        if (email.isBlank() || password.isBlank()) {
            showError("Email dan kata sandi wajib diisi.")
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            Repo.ensureSeeded(this@LoginActivity)
            val user = Repo.login(this@LoginActivity, email, password)
            setLoading(false)

            if (user == null) {
                showError("Email atau kata sandi salah, atau akun sedang dinonaktifkan.")
            } else {
                Session.save(this@LoginActivity, user.id)
                goToMain()
            }
        }
    }

    private fun showError(message: String) {
        binding.errorText.text = message
        binding.errorText.visibility = View.VISIBLE
    }

    private fun setLoading(loading: Boolean) {
        binding.loginButton.isEnabled = !loading
        binding.loginProgress.visibility = if (loading) View.VISIBLE else View.GONE
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
