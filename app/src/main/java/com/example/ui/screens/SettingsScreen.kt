package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.UserSettings
import com.example.model.AppLanguage
import com.example.model.AppThemeId
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightPrimary
import com.example.ui.theme.NightSecondary
import com.example.ui.theme.ParchmentBackground
import com.example.ui.theme.ParchmentGold
import com.example.ui.theme.ParchmentPrimary
import com.example.ui.theme.SageBackground
import com.example.ui.theme.SagePrimary
import com.example.ui.theme.SageSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  userSettings: UserSettings,
  currentLanguage: AppLanguage,
  onThemeSelect: (AppThemeId) -> Unit,
  onLanguageSelect: (AppLanguage) -> Unit,
  onFontSizeChange: (Float) -> Unit,
  onAutoScrollChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hasNotificationPermission by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    )
  }
  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  fun openLink(url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      item(key = "notif_card") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          shape = RoundedCornerShape(18.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = stringResource(R.string.settings_notifications_hint),
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              modifier = Modifier.testTag("enable_notifications_button"),
            ) {
              Text(stringResource(R.string.enable_notifications))
            }
          }
        }
      }
    }

    // 1. 3 Islamic Themes
    item(key = "themes_section") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.settings_theme_title),
          style = MaterialTheme.typography.titleLarge,
        )
        val themes =
          listOf(
            Triple(
              AppThemeId.PARCHMENT,
              stringResource(R.string.theme_parchment),
              listOf(ParchmentBackground, ParchmentPrimary, ParchmentGold),
            ),
            Triple(
              AppThemeId.ROYAL_NIGHT,
              stringResource(R.string.theme_royal_night),
              listOf(NightBackground, NightPrimary, NightSecondary),
            ),
            Triple(
              AppThemeId.MODERN_SAGE,
              stringResource(R.string.theme_modern_sage),
              listOf(SageBackground, SagePrimary, SageSecondary),
            ),
          )
        themes.forEach { (themeId, title, palette) ->
          val selected = userSettings.themeId == themeId
          Card(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("theme_option_${themeId.storageKey}")
                .clickable { onThemeSelect(themeId) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border =
              if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
              else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                palette.forEach { swatch ->
                  Box(
                    modifier =
                      Modifier.size(24.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape)
                  )
                }
              }
              Spacer(modifier = Modifier.width(14.dp))
              Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
              )
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }

    // 2. 10 Languages
    item(key = "languages_section") {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.settings_language_title),
          style = MaterialTheme.typography.titleLarge,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AppLanguage.entries.forEach { lang ->
            FilterChip(
              selected = currentLanguage == lang,
              onClick = { onLanguageSelect(lang) },
              modifier = Modifier.testTag("lang_chip_${lang.tag}"),
              label = { Text(lang.nativeName, fontWeight = FontWeight.Medium) },
            )
          }
        }
      }
    }

    // 3. Quranic Font Size + Live Preview + Auto-scroll
    item(key = "typography_section") {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.settings_font_size),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${userSettings.quranFontSizeSp.toInt()} sp",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Slider(
            value = userSettings.quranFontSizeSp,
            onValueChange = onFontSizeChange,
            valueRange = 18f..36f,
            modifier = Modifier.fillMaxWidth().testTag("font_size_slider"),
          )

          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
              text = stringResource(R.string.bismillah_text),
              fontFamily = AmiriQuranFontFamily,
              fontSize = userSettings.quranFontSizeSp.sp,
              lineHeight = (userSettings.quranFontSizeSp * 1.8f).sp,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.settings_auto_scroll),
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = userSettings.autoScroll,
              onCheckedChange = onAutoScrollChange,
              modifier = Modifier.testTag("auto_scroll_switch"),
            )
          }
        }
      }
    }

    item(key = "developer_section") {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(text = stringResource(R.string.developer_title), style = MaterialTheme.typography.titleLarge)
          Text(
            text = stringResource(R.string.developer_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(text = stringResource(R.string.developer_contact), style = MaterialTheme.typography.bodyMedium)
          Button(
            onClick = { openLink("https://github.com/tareqalrawdhi-pixel/mushaf-almadinah-android/releases/latest/download/mushaf-almadinah-v1.0.4.apk") },
            modifier = Modifier.fillMaxWidth(),
          ) { Text(stringResource(R.string.link_mushaf_madinah)) }
          Button(
            onClick = { openLink("https://github.com/tareqalrawdhi-pixel/mushaf-almadinah-android-hd/releases/latest/download/mushaf-almadinah-hd.apk") },
            modifier = Modifier.fillMaxWidth(),
          ) { Text(stringResource(R.string.link_mushaf_madinah_hd)) }
          Button(
            onClick = { openLink("https://quran-madinah-site.vercel.app/") },
            modifier = Modifier.fillMaxWidth(),
          ) { Text(stringResource(R.string.link_official_website)) }
          Button(
            onClick = {
              context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:al.rawdhiappdev@gmail.com")))
            },
            modifier = Modifier.fillMaxWidth(),
          ) { Text(stringResource(R.string.link_contact_developer)) }
        }
      }
    }
  }
}
