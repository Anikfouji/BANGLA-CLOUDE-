package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.data.model.PrivateVaultEntry
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.formatBytes
import com.example.security.VaultCryptoManager
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicBadgeIcon
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconButton
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusViolet
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised

fun launchBiometricPrompt(
  activity: FragmentActivity,
  title: String,
  subtitle: String,
  cancelLabel: String,
  onSuccess: () -> Unit,
  onError: (String) -> Unit = {}
) {
  val manager = BiometricManager.from(activity)
  val canAuth =
    manager.canAuthenticate(
      BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    )
  if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
    onError("Biometric unavailable on device")
    return
  }
  val executor = ContextCompat.getMainExecutor(activity)
  val prompt =
    BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          onSuccess()
        }
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          onError(errString.toString())
        }
      }
    )
  val info =
    BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setNegativeButtonText(cancelLabel)
      .build()
  prompt.authenticate(info)
}

@Composable
fun AppLockScreen(
  pinSalt: String?,
  pinHash: String?,
  biometricEnabled: Boolean,
  onUnlocked: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val activity = context as? FragmentActivity

  var enteredPin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(biometricEnabled) {
    if (biometricEnabled && activity != null) {
      launchBiometricPrompt(
        activity = activity,
        title = strings.appLockTitle,
        subtitle = strings.unlockWithPinOrBio,
        cancelLabel = strings.cancelAction,
        onSuccess = onUnlocked
      )
    }
  }

  Box(
    modifier = Modifier.fillMaxSize().background(palette.background).systemBarsPadding().padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
      NeumorphicBadgeIcon(
        icon = Icons.Rounded.Lock,
        contentDescription = strings.appLockTitle,
        gradientColors = listOf(BrandBlueLight, BrandBlueDeep),
        containerSize = 72.dp,
        iconSize = 34.dp
      )
      Text(strings.appLockTitle, style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
      Text(strings.enterPinPrompt, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(6) { idx ->
          val filled = idx < enteredPin.length
          Box(
            modifier =
              Modifier.size(16.dp)
                .clip(CircleShape)
                .background(if (filled) palette.primaryBlue else palette.darkShadow.copy(alpha = 0.45f))
          )
        }
      }

      if (errorText != null) {
        Text(errorText!!, style = MaterialTheme.typography.labelMedium, color = StatusCoral)
      }

      val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            row.forEach { digit ->
              PinKeyButton(label = digit) {
                if (enteredPin.length < 6) {
                  enteredPin += digit
                  errorText = null
                }
              }
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          PinActionKeyButton(
            icon = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Backspace",
            onClick = { if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1) }
          )
          PinKeyButton(label = "0") {
            if (enteredPin.length < 6) {
              enteredPin += "0"
              errorText = null
            }
          }
          PinActionKeyButton(
            icon = Icons.Rounded.Check,
            contentDescription = strings.confirmAction,
            tint = palette.primaryBlue,
            onClick = {
              if (VaultCryptoManager.verifySecret(enteredPin, pinSalt, pinHash)) {
                onUnlocked()
              } else {
                errorText = strings.wrongPinError
                enteredPin = ""
              }
            }
          )
        }
      }

      if (biometricEnabled && activity != null) {
        NeumorphicPrimaryButton(
          onClick = {
            launchBiometricPrompt(
              activity = activity,
              title = strings.appLockTitle,
              subtitle = strings.unlockWithPinOrBio,
              cancelLabel = strings.cancelAction,
              onSuccess = onUnlocked
            )
          }
        ) {
          Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.useBiometricAction, color = Color.White)
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(label: String, onClick: () -> Unit) {
  val palette = LocalNeumorphicPalette.current
  Box(
    modifier =
      Modifier.size(68.dp)
        .neumorphicRaised(palette = palette, cornerRadius = 34.dp, elevation = 5.dp, blurRadius = 10.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
  }
}

@Composable
private fun PinActionKeyButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tint: Color? = null,
  onClick: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  Box(
    modifier =
      Modifier.size(68.dp)
        .neumorphicRaised(palette = palette, cornerRadius = 34.dp, elevation = 5.dp, blurRadius = 10.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Icon(icon, contentDescription = contentDescription, tint = tint ?: palette.textSecondary, modifier = Modifier.size(24.dp))
  }
}

@Composable
fun PinSetupDialog(
  isPinAlreadySet: Boolean,
  onDismiss: () -> Unit,
  onSavePin: (hash: String, salt: String) -> Unit,
  onDisablePin: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  var pin by remember { mutableStateOf("") }
  var confirmPin by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surface,
    title = { Text(strings.setupPinTitle, color = palette.textPrimary) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = pin,
          onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
          label = { Text(strings.enterPinPrompt) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = confirmPin,
          onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
          label = { Text(strings.confirmPinTitle) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        if (error != null) {
          Text(error!!, style = MaterialTheme.typography.labelMedium, color = StatusCoral)
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          when {
            pin.length < 4 -> error = strings.enterPinPrompt
            pin != confirmPin -> error = strings.pinMismatchError
            else -> {
              val salt = VaultCryptoManager.generateSaltBase64()
              val hash = VaultCryptoManager.hashSecret(pin, salt)
              onSavePin(hash, salt)
              onDismiss()
            }
          }
        }
      ) {
        Text(strings.saveAction, color = palette.primaryBlue)
      }
    },
    dismissButton = {
      Row {
        if (isPinAlreadySet) {
          TextButton(onClick = { onDisablePin(); onDismiss() }) {
            Text(strings.disablePinAction, color = StatusCoral)
          }
        }
        TextButton(onClick = onDismiss) {
          Text(strings.cancelAction, color = palette.textSecondary)
        }
      }
    }
  )
}

@Composable
fun PrivateVaultScreen(
  entries: List<PrivateVaultEntry>,
  language: AppLanguage,
  onBack: () -> Unit,
  onPreviewVaultEntry: (PrivateVaultEntry) -> Unit,
  onDeleteEntry: (PrivateVaultEntry) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  Box(modifier = Modifier.fillMaxSize().background(palette.background), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          NeumorphicIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = strings.closeAction,
            onClick = onBack
          )
          Spacer(modifier = Modifier.width(14.dp))
          Text(
            text = strings.privateVaultTitle,
            style = MaterialTheme.typography.titleLarge,
            color = palette.textPrimary
          )
        }
      }

      item {
        Box(
          modifier = Modifier.fillMaxWidth().neumorphicInset(palette = palette, cornerRadius = 18.dp).padding(14.dp)
        ) {
          Text(strings.privateVaultSubtitle, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        }
      }

      if (entries.isEmpty()) {
        item {
          NeumorphicCard(modifier = Modifier.fillMaxWidth().testTag("private_vault_empty_card")) {
            Text(strings.privateVaultEmpty, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
          }
        }
      } else {
        items(entries, key = { it.id }) { entry ->
          NeumorphicCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 14.dp,
            onClick = { onPreviewVaultEntry(entry) }
          ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              NeumorphicBadgeIcon(
                icon = Icons.Rounded.Lock,
                contentDescription = entry.originalName,
                gradientColors = listOf(StatusViolet, Color(0xFF4338CA)),
                containerSize = 42.dp,
                iconSize = 20.dp
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  entry.originalName,
                  style = MaterialTheme.typography.titleSmall,
                  color = palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  "${formatBytes(entry.originalSizeBytes, language)} • AES-GCM",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textSecondary
                )
              }
              IconButton(onClick = { onPreviewVaultEntry(entry) }) {
                Icon(Icons.Rounded.Visibility, contentDescription = strings.openPreviewAction, tint = palette.primaryBlue)
              }
              IconButton(onClick = { onDeleteEntry(entry) }) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = strings.deleteForeverAction, tint = StatusCoral)
              }
            }
          }
        }
      }
    }
  }
}
