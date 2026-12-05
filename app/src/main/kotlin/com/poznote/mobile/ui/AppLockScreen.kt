package com.poznote.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import com.poznote.mobile.ui.components.AppPrimaryButton as Button
import androidx.compose.material3.Icon
import com.poznote.mobile.ui.components.AppSecondaryButton as OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.poznote.mobile.AppLockMode
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.SecurityState
import com.poznote.mobile.i18n.I18n
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette

/**
 * Full-screen cover shown while the app lock is active. It deliberately has no
 * dismiss gesture: only a verified PIN or biometric authentication opens the
 * app again.
 */
@Composable
fun AppLockScreen(state: SecurityState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val useBiometric = state.mode == AppLockMode.BOTH && state.biometricAvailable
    var biometricPrompted by remember { mutableStateOf(false) }

    BackHandler(enabled = true) { /* the lock screen cannot be dismissed */ }

    val submitPin: () -> Unit = {
        if (pin.isBlank()) {
            error = I18n.translate("Введите PIN-код")
        } else if (vm.unlockAppWithPin(pin)) {
            pin = ""
            error = null
        } else {
            error = I18n.translate("Неверный PIN-код")
            pin = ""
        }
    }

    val promptBiometric: () -> Unit = {
        if (activity == null) {
            error = I18n.translate("Биометрия недоступна на этом устройстве")
        } else {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        error = null
                        vm.unlockApp()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                            errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.ERROR_CANCELED
                        ) {
                            error = errString.toString()
                        }
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(I18n.translate("Разблокировать PozNote Mobile"))
                .setSubtitle(I18n.translate("Подтвердите личность, чтобы открыть заметки"))
                .setNegativeButtonText(I18n.translate("Использовать PIN"))
                .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build()
            runCatching { prompt.authenticate(info) }
                .onFailure { error = it.message }
        }
    }

    LaunchedEffect(useBiometric) {
        if (useBiometric && !biometricPrompted) {
            biometricPrompted = true
            promptBiometric()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = palette.accentSoft,
            shape = RoundedCornerShape(24.dp),
        ) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier
                    .padding(20.dp)
                    .size(38.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "Приложение заблокировано",
            color = palette.text,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (useBiometric) {
                "Введите PIN-код или используйте биометрию"
            } else {
                "Введите PIN-код, чтобы открыть заметки"
            },
            color = palette.textMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { value ->
                pin = value.filter { it in '0'..'9' }.take(8)
                error = null
            },
            label = { Text("PIN-код") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submitPin() }),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it,
                color = palette.danger,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = submitPin,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Разблокировать")
        }
        if (useBiometric) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = promptBiometric,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Войти по биометрии")
            }
        }
    }
}
