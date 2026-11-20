package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.ui.theme.LocalNeumorphicPalette
import com.example.ui.theme.NeumorphicBadgeIcon
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicPrimaryButton
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
import kotlinx.coroutines.delay

@Composable
fun AnimatedSplashScreen(onFinished: () -> Unit) {
  val palette = LocalNeumorphicPalette.current
  val strings = LocalStrings.current

  var revealLogo by remember { mutableStateOf(false) }
  var revealText by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    revealLogo = true
    delay(220)
    revealText = true
    delay(1250)
    onFinished()
  }

  val logoScale by animateFloatAsState(
    targetValue = if (revealLogo) 1f else 0.72f,
    animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
    label = "splashLogoScale"
  )
  val logoAlpha by animateFloatAsState(
    targetValue = if (revealLogo) 1f else 0f,
    animationSpec = tween(420),
    label = "splashLogoAlpha"
  )
  val pulseTransition = rememberInfiniteTransition(label = "splashPulse")
  val haloScale by pulseTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.05f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
      ),
    label = "splashHalo"
  )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(palette.background)
        .systemBarsPadding()
        .padding(32.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxSize()
    ) {
      Spacer(modifier = Modifier.weight(1f))

      Box(
        modifier =
          Modifier.size(164.dp)
            .scale(haloScale)
            .neumorphicInset(palette = palette, cornerRadius = 82.dp, depth = 6.dp),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier =
            Modifier.size(124.dp)
              .scale(logoScale)
              .alpha(logoAlpha)
              .neumorphicRaised(
                palette = palette,
                cornerRadius = 38.dp,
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
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      AnimatedVisibility(
        visible = revealText,
        enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 3 }
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = strings.appName,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = strings.tagline,
            style = MaterialTheme.typography.titleSmall,
            color = palette.primaryBlue,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
          )
        }
      }

      Spacer(modifier = Modifier.weight(1f))

      AnimatedVisibility(visible = revealText, enter = fadeIn(tween(600))) {
        Box(
          modifier =
            Modifier.neumorphicInset(palette = palette, cornerRadius = 16.dp)
              .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
          Text(
            text = strings.createdByCredit,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.textSecondary
          )
        }
      }
    }
  }
}

@Composable
fun LanguageOnboardingScreen(
  selectedLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  onConfirmLanguage: (AppLanguage) -> Unit
) {
  val palette = LocalNeumorphicPalette.current
  val previewStrings = remember(selectedLanguage) { stringsFor(selectedLanguage) }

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
        Modifier.widthIn(max = 540.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Spacer(modifier = Modifier.height(12.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier =
            Modifier.size(96.dp)
              .neumorphicRaised(palette = palette, cornerRadius = 30.dp, elevation = 8.dp)
              .padding(8.dp),
          contentAlignment = Alignment.Center
        ) {
          Image(
            painter = painterResource(id = R.drawable.lifemate_cloud_icon_1794763013310),
            contentDescription = previewStrings.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
          )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = previewStrings.onboardingWelcomeTitle,
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
          color = palette.textPrimary,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = previewStrings.onboardingWelcomeSubtitle,
          style = MaterialTheme.typography.titleSmall,
          color = palette.primaryBlue,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        NeumorphicCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 28.dp,
          contentPadding = 20.dp
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              NeumorphicBadgeIcon(
                icon = Icons.Rounded.Language,
                contentDescription = previewStrings.onboardingSelectLangPrompt,
                gradientColors = listOf(palette.primaryBlue, palette.skyAccent),
                containerSize = 40.dp,
                iconSize = 20.dp
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = previewStrings.onboardingSelectLangPrompt,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
              )
            }

            val languageCards =
              listOf(
                Triple(AppLanguage.BENGALI, "বাংলা", "স্বাগতম • আমার ফাইল • সেটিংস"),
                Triple(AppLanguage.ENGLISH, "English", "Welcome • My Files • Settings"),
                Triple(AppLanguage.HINDI, "हिन्दी", "स्वागत है • मेरी फ़ाइलें • सेटिंग्स")
              )

            languageCards.forEach { (lang, title, subtitle) ->
              val isSelected = lang == selectedLanguage
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .testTag("onboarding_lang_${lang.code}")
                    .clip(RoundedCornerShape(18.dp))
                    .then(
                      if (isSelected) {
                        Modifier.neumorphicRaised(
                          palette = palette,
                          cornerRadius = 18.dp,
                          elevation = 5.dp,
                          blurRadius = 10.dp
                        )
                      } else {
                        Modifier.neumorphicInset(palette = palette, cornerRadius = 18.dp)
                      }
                    )
                    .clickable { onSelectLanguage(lang) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) palette.primaryBlue else palette.textPrimary
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                  )
                }
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = title,
                    tint = palette.primaryBlue,
                    modifier = Modifier.size(24.dp)
                  )
                } else {
                  Box(
                    modifier =
                      Modifier.size(22.dp)
                        .clip(CircleShape)
                        .background(palette.darkShadow.copy(alpha = 0.28f))
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        NeumorphicPrimaryButton(
          modifier = Modifier.testTag("onboarding_continue_button"),
          onClick = { onConfirmLanguage(selectedLanguage) }
        ) {
          Text(
            text = previewStrings.continueAction,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White
          )
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
        }
        Text(
          text = previewStrings.createdByCredit,
          style = MaterialTheme.typography.labelSmall,
          color = palette.textSecondary
        )
      }
    }
  }
}
