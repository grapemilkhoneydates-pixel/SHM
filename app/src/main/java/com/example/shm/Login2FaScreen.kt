package com.example.shm

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt

import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.width
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity


@Composable
fun Login2FaScreen(
    onLoginBerhasil: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("keamanan_idx_prefs", Context.MODE_PRIVATE)
    }

    val warnaHijau = Color(0xFF1B873F)
    val warnaMerah = Color(0xFFC62828)

    // Cek apakah pengguna sudah pernah mengatur PIN 6 digit
    var pinTersimpan by remember { mutableStateOf(prefs.getString("USER_PIN_6", "") ?: "") }
    val sudahPunyaPin = pinTersimpan.length == 6

    // Tahap 1 = Buat/Masukkan PIN, Tahap 2 = Verifikasi OTP 6 Digit
    var tahapSaatIni by remember { mutableIntStateOf(1) }
    var inputPin by remember { mutableStateOf("") }
    var inputOtp by remember { mutableStateOf("") }
    var kodeOtpAktif by remember { mutableStateOf("") }
    var sisaDetikOtp by remember { mutableIntStateOf(60) }
    var pesanError by remember { mutableStateOf("") }

    // Minta izin notifikasi Android 13+ agar kode OTP muncul di bilah notifikasi HP
    val izinNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            izinNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Hitung mundur masa berlaku OTP 60 detik saat berada di Tahap 2
    LaunchedEffect(tahapSaatIni, kodeOtpAktif) {
        if (tahapSaatIni == 2 && kodeOtpAktif.isNotEmpty()) {
            sisaDetikOtp = 60
            while (sisaDetikOtp > 0) {
                delay(1000L)
                sisaDetikOtp--
            }
        }
    }

    fun kirimOtpBaru() {
        val otpAcak = (100000..999999).random().toString()
        kodeOtpAktif = otpAcak
        inputOtp = ""
        pesanError = ""
        SahamHelper.kirimNotifikasiOtp(context, otpAcak)
    }

    // Mengecek apakah HP mendukung Sidik Jari atau Pengenalan Wajah
    val biometrikTersedia = remember {
        val biometricManager = BiometricManager.from(context)
        val status = biometricManager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        status == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun jalankanVerifikasiBiometrik() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            pesanError = "Perangkat tidak mendukung dialog biometrik."
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // Sidik jari / wajah cocok -> Lanjut ke Tahap 2 (Kirim & Verifikasi OTP)
                    tahapSaatIni = 2
                    kirimOtpBaru()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        pesanError = "Verifikasi biometrik gagal: $errString"
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    pesanError = "Sidik jari atau wajah tidak dikenali. Coba lagi."
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Verifikasi Biometrik IDX")
            .setSubtitle("Gunakan Sidik Jari atau Pengenalan Wajah Anda")
            .setNegativeButtonText("Gunakan PIN 6 Digit")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        biometricPrompt.authenticate(promptInfo)
    }


    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Keamanan 2FA",
            tint = warnaHijau,
            modifier = Modifier.size(56.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Keamanan Akun IDX (2FA)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (tahapSaatIni == 1) {
                if (sudahPunyaPin) "Langkah 1 dari 2: Masukkan PIN Keamanan 6 Digit"
                else "Langkah 1 dari 2: Buat PIN Keamanan 6 Digit Baru"
            } else {
                "Langkah 2 dari 2: Verifikasi Kode OTP dari Notifikasi HP"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (tahapSaatIni == 1) {
                    // TAHAP 1: INPUT PIN 6 DIGIT
                    OutlinedTextField(
                        value = inputPin,
                        onValueChange = { teksBaru ->
                            if (teksBaru.length <= 6 && teksBaru.all { it.isDigit() }) {
                                inputPin = teksBaru
                                pesanError = ""
                            }
                        },
                        label = { Text(if (sudahPunyaPin) "PIN 6 Digit" else "Buat PIN 6 Digit") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (pesanError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = pesanError,
                            color = warnaMerah,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (inputPin.length != 6) {
                                pesanError = "PIN harus terdiri dari tepat 6 angka."
                            } else if (!sudahPunyaPin) {
                                // Simpan PIN baru lalu lanjut ke Tahap 2 (OTP)
                                prefs.edit().putString("USER_PIN_6", inputPin).apply()
                                pinTersimpan = inputPin
                                tahapSaatIni = 2
                                kirimOtpBaru()
                            } else if (inputPin == pinTersimpan) {
                                // PIN cocok -> Lanjut ke Tahap 2 (OTP)
                                tahapSaatIni = 2
                                kirimOtpBaru()
                            } else {
                                pesanError = "PIN salah. Silakan periksa kembali."
                                inputPin = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = warnaHijau),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (sudahPunyaPin) "Lanjut ke Verifikasi OTP" else "Simpan PIN & Lanjut",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (sudahPunyaPin && biometrikTersedia) {
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = { jalankanVerifikasiBiometrik() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Sidik Jari atau Wajah",
                                tint = warnaHijau
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sidik Jari / Wajah",
                                color = warnaHijau,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }


                } else {
                    // TAHAP 2: VERIFIKASI KODE OTP 6 DIGIT
                    Text(
                        text = "Kode OTP 6 digit telah dikirim ke bilah notifikasi HP Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = inputOtp,
                        onValueChange = { teksBaru ->
                            if (teksBaru.length <= 6 && teksBaru.all { it.isDigit() }) {
                                inputOtp = teksBaru
                                pesanError = ""
                            }
                        },
                        label = { Text("Masukkan 6 Digit Kode OTP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (sisaDetikOtp > 0) "Berlaku selama $sisaDetikOtp detik" else "Kode OTP telah kedaluwarsa",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sisaDetikOtp > 0) Color.Gray else warnaMerah
                    )

                    if (pesanError.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = pesanError,
                            color = warnaMerah,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (sisaDetikOtp <= 0) {
                                pesanError = "Kode OTP sudah kedaluwarsa. Tekan Kirim Ulang OTP."
                            } else if (inputOtp == kodeOtpAktif) {
                                onLoginBerhasil()
                            } else {
                                pesanError = "Kode OTP tidak cocok. Cek bilah notifikasi HP Anda."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = warnaHijau),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Verifikasi & Masuk",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TextButton(onClick = { kirimOtpBaru() }) {
                        Text(text = "Kirim Ulang Kode OTP")
                    }

                    TextButton(
                        onClick = {
                            tahapSaatIni = 1
                            inputPin = ""
                            pesanError = ""
                        }
                    ) {
                        Text(text = "Kembali ke Input PIN", color = Color.Gray)
                    }
                }
            }
        }
    }
}
