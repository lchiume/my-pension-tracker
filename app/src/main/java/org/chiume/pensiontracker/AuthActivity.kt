package org.chiume.pensiontracker // Make sure this matches your package name!

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor
import androidx.biometric.BiometricManager

class AuthActivity : AppCompatActivity() {

    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auth)

        executor = ContextCompat.getMainExecutor(this)
        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // Authentication successful! Proceed to the main app.
                    startActivity(Intent(this@AuthActivity, MainActivity::class.java))
                    finish() // Close this auth screen
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Pension Tracker")
            .setSubtitle("Use your fingerprint, face, or device screen lock to continue")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()

        val unlockButton: Button = findViewById(R.id.unlockButton)
        unlockButton.setOnClickListener {
            biometricPrompt.authenticate(promptInfo)
        }

        // Optional: Trigger prompt immediately on launch
        // biometricPrompt.authenticate(promptInfo)
    }
}