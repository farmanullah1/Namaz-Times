package com.example.privacy

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class AppLockAvailability {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE
}

/**
 * Wraps AndroidX BiometricPrompt using device biometrics or system screen lock credentials.
 * Never invents an in-app PIN when system lock is unavailable.
 */
object AppLockManager {

    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun checkAvailability(context: Context): AppLockAvailability {
        val biometricResult = runCatching {
            BiometricManager.from(context).canAuthenticate(ALLOWED_AUTHENTICATORS)
        }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED)

        return when (biometricResult) {
            BiometricManager.BIOMETRIC_SUCCESS -> AppLockAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (keyguard?.isDeviceSecure == true) {
                    AppLockAvailability.UNAVAILABLE
                } else {
                    AppLockAvailability.NOT_ENROLLED
                }
            }
            else -> AppLockAvailability.UNAVAILABLE
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock Namaz Times",
        subtitle: String = "Verify with your fingerprint, face, or device screen lock",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onError("App window is not active.")
            return
        }
        when (checkAvailability(activity)) {
            AppLockAvailability.NOT_ENROLLED -> {
                onError("Set up a device PIN, pattern, or biometric in Android Settings first.")
                return
            }
            AppLockAvailability.UNAVAILABLE -> {
                onError("Device authentication is unavailable on this device.")
                return
            }
            AppLockAvailability.AVAILABLE -> Unit
        }

        runCatching {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                            errorCode == BiometricPrompt.ERROR_CANCELED
                        ) {
                            onError("Unlock cancelled.")
                        } else {
                            onError(errString.toString().ifBlank { "Authentication failed." })
                        }
                    }
                }
            )

            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
                .build()

            prompt.authenticate(promptInfo)
        }.onFailure { err ->
            onError(err.message ?: "Could not open device unlock prompt.")
        }
    }
}
