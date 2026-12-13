package com.swamendu.incrm.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swamendu.incrm.Prefs
import com.swamendu.incrm.S

/**
 * App lock. Fingerprint where the phone supports it (Android 9+), a PIN
 * everywhere else — so the lock still works on an old handset.
 */
@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val ctx = LocalContext.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var biometricTried by remember { mutableStateOf(false) }
    val storedPin = remember { Prefs.pin(ctx) }
    val numeric = storedPin.all { it.isDigit() }
    val pinLength = storedPin.length.coerceAtLeast(4)
    var typed by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (biometricTried) return@LaunchedEffect
        biometricTried = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Biometric.unlock(ctx, onSuccess = onUnlocked, onFail = { })
        }
    }

    fun submit(value: String) {
        if (storedPin.isEmpty()) {
            onUnlocked()
            return
        }
        if (value == storedPin) onUnlocked() else {
            error = if (numeric) "Wrong PIN" else "Wrong password"
            pin = ""
            typed = ""
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(58.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                AppIcons.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text("INC CRM is locked", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(
            "Enter your PIN to open your customer list",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in 0 until if (numeric) pinLength else 0) {
                Box(
                    Modifier
                        .size(13.dp)
                        .background(
                            if (i < pin.length) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            CircleShape
                        )
                )
            }
        }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error!!, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(22.dp))

        if (!numeric) {
            // password mode
            androidx.compose.material3.OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                singleLine = true,
                label = { androidx.compose.material3.Text("Password", fontSize = 11.sp) },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.Button(
                onClick = { submit(typed) },
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) { Text(S.get("u.unlock"), fontSize = 13.5.sp) }
        } else {
        /* keypad */
        for (row in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "⌫"))) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                for (key in row) {
                    if (key.isEmpty()) {
                        Spacer(Modifier.size(62.dp))
                        continue
                    }
                    Box(
                        Modifier
                            .size(62.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .clickable {
                                if (key == "⌫") {
                                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                } else if (pin.length < pinLength) {
                                    pin += key
                                    if (pin.length == pinLength) submit(pin)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(key, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            TextButton(onClick = {
                Biometric.unlock(ctx, onSuccess = onUnlocked, onFail = { error = "Fingerprint not recognised" })
            }) {
                Text(S.get("u.useFingerprint"), fontSize = 12.5.sp)
            }
        }
    }
}

/** Thin wrapper so the API-level check lives in one place. */
object Biometric {

    fun available(ctx: android.content.Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val pm = ctx.getSystemService(android.content.Context.FINGERPRINT_SERVICE)
            as? android.hardware.fingerprint.FingerprintManager
        return pm?.isHardwareDetected == true && pm.hasEnrolledFingerprints()
    }

    fun unlock(
        ctx: android.content.Context,
        onSuccess: () -> Unit,
        onFail: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFail()
            return
        }
        runCatching {
            val executor = ctx.mainExecutor
            val prompt = android.hardware.biometrics.BiometricPrompt.Builder(ctx)
                .setTitle("Unlock INC CRM")
                .setNegativeButton("Cancel", executor) { _, _ -> }
                .build()
            // a Cipher held in the Keystore and released only by the fingerprint:
            // the unlock is bound to a key, not to a yes/no answer
            val cipher = biometricCipher(ctx)
            val signal = android.os.CancellationSignal()
            val auth = if (cipher != null) {
                { ->
                    prompt.authenticate(
                        android.hardware.biometrics.BiometricPrompt.CryptoObject(cipher),
                        signal, executor,
                        object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) {
                                onSuccess()
                            }
                            override fun onAuthenticationError(code: Int, message: CharSequence?) { onFail() }
                            override fun onAuthenticationFailed() { onFail() }
                        }
                    )
                }
            } else null
            if (auth != null) { auth(); return }
            prompt.authenticate(
                signal,
                executor,
                object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(code: Int, message: CharSequence?) {
                        onFail()
                    }

                    override fun onAuthenticationFailed() {
                        onFail()
                    }
                }
            )
        }.onFailure { onFail() }
    }

    /** A Keystore cipher that only the fingerprint can unlock. */
    private fun biometricCipher(ctx: android.content.Context): javax.crypto.Cipher? = runCatching {
        val alias = "incrm_unlock"
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!store.containsAlias(alias)) {
            val gen = javax.crypto.KeyGenerator.getInstance(
                android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
            )
            gen.init(
                android.security.keystore.KeyGenParameterSpec.Builder(
                    alias,
                    android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                        android.security.keystore.KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setUserAuthenticationRequired(true)
                    .build()
            )
            gen.generateKey()
        }
        val key = store.getKey(alias, null) as javax.crypto.SecretKey
        javax.crypto.Cipher.getInstance("AES/CBC/PKCS7Padding").apply { init(javax.crypto.Cipher.ENCRYPT_MODE, key) }
    }.getOrNull()
}
