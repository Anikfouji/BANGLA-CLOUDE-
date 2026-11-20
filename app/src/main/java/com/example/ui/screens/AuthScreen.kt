package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.ui.theme.BrandBlueLight
import com.example.ui.theme.BrandSkyAccent
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised

@Composable
fun AuthScreen(
  currentLanguage: AppLanguage,
  onLanguageSelected: (AppLanguage) -> Unit,
  onAuthSuccess: () -> Unit,
  onContinueAsGuest: () -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = coroutineScope
    )
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(palette.background)
        .systemBarsPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Top language quick-switch bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          modifier =
            Modifier.neumorphicInset(palette = palette, cornerRadius = 20.dp)
              .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          AppLanguage.entries.forEach { lang ->
            val selected = lang == currentLanguage
            Box(
              modifier =
                Modifier.testTag("language_pill_${lang.code}")
                  .clip(RoundedCornerShape(16.dp))
                  .then(
                    if (selected) {
                      Modifier.neumorphicRaised(
                        palette = palette,
                        cornerRadius = 16.dp,
                        elevation = 3.dp,
                        blurRadius = 6.dp
                      )
                    } else {
                      Modifier
                    }
                  )
                  .clickable { onLanguageSelected(lang) }
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = lang.nativeName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.primaryBlue else palette.textSecondary
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Center Sculpted Neumorphic Identity & Sign-In Card
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier =
            Modifier.size(116.dp)
              .neumorphicRaised(
                palette = palette,
                cornerRadius = 36.dp,
                elevation = 10.dp,
                blurRadius = 20.dp
              )
              .padding(10.dp),
          contentAlignment = Alignment.Center
        ) {
          Image(
            painter = painterResource(id = R.drawable.lifemate_cloud_icon_1794763013310),
            contentDescription = strings.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp))
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
          text = strings.appName,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.tagline,
          style = MaterialTheme.typography.titleSmall,
          color = palette.primaryBlue,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        NeumorphicCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 28.dp,
          contentPadding = 22.dp
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = strings.welcomeHeadline,
              style = MaterialTheme.typography.titleLarge,
              color = palette.textPrimary,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = strings.welcomeSubtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textSecondary,
              textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 3 concise neumorphic trust highlights
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly
            ) {
              TrustPill(
                icon = Icons.Rounded.Lock,
                tint = BrandBlueLight,
                label = "AES Vault"
              )
              TrustPill(
                icon = Icons.Rounded.CloudDone,
                tint = BrandSkyAccent,
                label = "FAST SHARE"
              )
              TrustPill(
                icon = Icons.Rounded.VerifiedUser,
                tint = StatusEmerald,
                label = "Zero-Trust"
              )
            }

            Spacer(modifier = Modifier.height(24.dp))

            NeumorphicPrimaryButton(
              modifier = Modifier.testTag("google_sign_in_button"),
              enabled = !isLoading,
              onClick = {
                errorMessage = null
                isLoading = true
                onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                  },
                  onAuthError = { msg ->
                    isLoading = false
                    errorMessage = msg
                  },
                  scope = coroutineScope,
                  onAuthCancelled = {
                    isLoading = false
                    errorMessage = strings.signInCancelled
                  }
                )
              }
            ) {
              if (isLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = Color.White,
                  strokeWidth = 2.2.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = strings.signingIn,
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White
                )
              } else {
                Box(
                  modifier =
                    Modifier.size(24.dp)
                      .clip(CircleShape)
                      .background(Color.White),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "G",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryBlue
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = strings.signInWithGoogle,
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White
                )
              }
            }

            if (errorMessage != null) {
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = StatusCoral,
                textAlign = TextAlign.Center
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            NeumorphicCard(
              modifier = Modifier.fillMaxWidth().testTag("continue_guest_button"),
              cornerRadius = 18.dp,
              elevation = 5.dp,
              blurRadius = 10.dp,
              contentPadding = 14.dp,
              onClick = onContinueAsGuest
            ) {
              Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                  text = strings.continueWithoutSignIn,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.primaryBlue
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Text(
        text = strings.signInSecurityNote,
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary,
        textAlign = TextAlign.Center
      )
    }
  }
}

@Composable
private fun TrustPill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  label: String
) {
  val palette = LocalNeumorphicPalette.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier =
        Modifier.size(42.dp)
          .neumorphicInset(palette = palette, cornerRadius = 14.dp)
          .padding(9.dp),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(20.dp)
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = palette.textSecondary
    )
  }
}
