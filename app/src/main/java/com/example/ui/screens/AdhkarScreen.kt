package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AdhkarRepository
import com.example.domain.DhikrCategory
import com.example.domain.DhikrItem
import com.example.ui.FajrUiState
import com.example.ui.FajrViewModel
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalFajrColors

@Composable
fun AdhkarScreen(
  uiState: FajrUiState,
  viewModel: FajrViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
  var selectedCategory by remember { mutableStateOf(DhikrCategory.WAKE_ADHKAR) }
  var copiedNotice by remember { mutableStateOf<String?>(null) }

  val filteredItems = remember(selectedCategory) {
    AdhkarRepository.allItems.filter { it.category == selectedCategory }
  }
  val fontScale = uiState.settings.adhkarFontScale

  Column(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "الأذكار والأدعية والفضائل",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = copiedNotice ?: "متوفرة بالكامل دون اتصال بالإنترنت",
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (copiedNotice != null) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { viewModel.setAdhkarFontScale(fontScale - 0.1f) },
            modifier = Modifier.testTag("adhkar_font_decrease"),
          ) {
            Icon(Icons.Filled.TextDecrease, contentDescription = "تصغير الخط")
          }
          IconButton(
            onClick = { viewModel.setAdhkarFontScale(fontScale + 0.1f) },
            modifier = Modifier.testTag("adhkar_font_increase"),
          ) {
            Icon(Icons.Filled.TextIncrease, contentDescription = "تكبير الخط")
          }
          IconButton(
            onClick = { viewModel.resetAllDhikrCounts() },
            modifier = Modifier.testTag("adhkar_reset_all"),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = "إعادة ضبط العداد")
          }
        }
      }

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
      ) {
        items(DhikrCategory.entries) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat.titleArabic) },
            modifier = Modifier.testTag("adhkar_cat_${cat.id}"),
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      items(filteredItems, key = { it.id }) { item ->
        val count = uiState.adhkarCounts[item.id] ?: 0
        DhikrCard(
          item = item,
          currentCount = count,
          fontScale = fontScale,
          onTapCount = { viewModel.incrementDhikrCount(item.id, item.targetCount) },
          onReset = { viewModel.resetDhikrCount(item.id) },
          onCopy = {
            clipboard.setText(AnnotatedString("${item.title}\n\n${item.arabicText}\n\n(${item.source})"))
            copiedNotice = "تم نسخ «${item.title}» إلى الحافظة"
          },
          onShare = {
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                  Intent.EXTRA_TEXT,
                  "${item.title}\n\n${item.arabicText}\n\n${item.source}\n— من تطبيق رفيق الفجر",
                )
              }
            context.startActivity(Intent.createChooser(sendIntent, "مشاركة الذكر"))
          },
        )
      }
      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun DhikrCard(
  item: DhikrItem,
  currentCount: Int,
  fontScale: Float,
  onTapCount: () -> Unit,
  onReset: () -> Unit,
  onCopy: () -> Unit,
  onShare: () -> Unit,
) {
  val fajrColors = LocalFajrColors.current
  val isDone = item.category != DhikrCategory.FAJR_VIRTUES && currentCount >= item.targetCount

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .widthIn(max = 640.dp)
        .then(
          if (item.category != DhikrCategory.FAJR_VIRTUES)
            Modifier.clickable(onClick = onTapCount)
          else Modifier
        )
        .testTag("dhikr_card_${item.id}"),
    shape = MaterialTheme.shapes.large,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isDone) fajrColors.successContainer.copy(alpha = 0.65f)
          else MaterialTheme.colorScheme.surface
      ),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant,
          shape = MaterialTheme.shapes.small,
        ) {
          Text(
            text = item.source,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = item.arabicText,
        fontFamily = AmiriFontFamily,
        fontSize = (21f * fontScale).sp,
        lineHeight = (35f * fontScale).sp,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (item.benefit.isNotBlank()) {
        Text(
          text = item.benefit,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row {
          IconButton(onClick = onCopy) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "نسخ",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(onClick = onShare) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = "مشاركة",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        if (item.category != DhikrCategory.FAJR_VIRTUES) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (currentCount > 0) {
              TextButton(onClick = onReset) { Text("تصفير") }
            }
            Button(
              onClick = onTapCount,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (isDone) fajrColors.success else MaterialTheme.colorScheme.primary
                ),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.testTag("dhikr_counter_${item.id}"),
            ) {
              if (isDone) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("أتممت ($currentCount/${item.targetCount})")
              } else {
                Text("تسبيح: $currentCount / ${item.targetCount}")
              }
            }
          }
        }
      }
    }
  }
}
