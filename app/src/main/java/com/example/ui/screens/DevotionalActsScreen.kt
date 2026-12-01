package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrEntry
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.DangerRose
import com.example.ui.theme.FerozaBright
import com.example.ui.theme.FerozaPrimary
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LiquidGlassPill
import com.example.ui.theme.SanctuaryDeep
import com.example.ui.theme.SanctuarySurface
import com.example.ui.theme.ShrineGold
import com.example.ui.theme.ShrineGoldBright
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextPrimaryLight
import com.example.ui.theme.TextSecondaryLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevotionalActsScreen(
    items: List<DhikrEntry>,
    activeDhikrId: String?,
    onSelectForTasbih: (String) -> Unit,
    onAddCustomDhikr: (title: String, subtitle: String, category: DhikrCategory, targetCount: Long) -> Unit,
    onDeleteCustomDhikr: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<DhikrCategory?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val filteredItems = remember(items, selectedCategory) {
        if (selectedCategory == null) items else items.filter { it.categoryEnum == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Row + Add Custom Dhikr CTA
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "الأعمال والأذكار",
                    style = MaterialTheme.typography.headlineLarge,
                    color = ShrineGoldBright
                )
                Text(
                    text = "اختر ورد الاستغفار أو أضف ذكرك الخاص",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryLight
                )
            }

            Button(
                onClick = { showAddSheet = true },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FerozaPrimary,
                    contentColor = SanctuaryDeep
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("add_custom_dhikr_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "ذكر جديد",
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Category Filter Pills
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPill(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null }
            ) {
                Text(
                    text = "الكل",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedCategory == null) TextPrimaryLight else TextSecondaryLight
                )
            }
            DhikrCategory.entries.forEach { cat ->
                val isSelected = selectedCategory == cat
                LiquidGlassPill(
                    selected = isSelected,
                    accentColor = if (cat == DhikrCategory.ZAHRA) ShrineGold else FerozaPrimary,
                    onClick = { selectedCategory = cat }
                ) {
                    Text(
                        text = cat.arabicLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) TextPrimaryLight else TextSecondaryLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredItems.isEmpty()) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "لا توجد أذكار في هذا القسم بعد",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اضغط على (ذكر جديد) لإضافة ورد أو استغفار خاص بك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryLight
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val isActive = item.id == activeDhikrId
                    val progress = (item.currentCount.toFloat() / item.targetCount.coerceAtLeast(1L).toFloat())
                        .coerceIn(0f, 1f)

                    LiquidGlassCard(
                        onClick = { onSelectForTasbih(item.id) },
                        accentGlowColor = if (isActive) ShrineGold else FerozaPrimary,
                        goldAccent = isActive,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dhikr_card_${item.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassPill(
                                    selected = isActive,
                                    accentColor = ShrineGold,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = item.categoryEnum.arabicLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShrineGoldBright
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isActive) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "الذكر النشط حالياً",
                                            tint = FerozaBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "نشط",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FerozaBright
                                        )
                                    }
                                    if (!item.preset) {
                                        IconButton(
                                            onClick = { onDeleteCustomDhikr(item.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "حذف الذكر",
                                                tint = DangerRose
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimaryLight
                            )

                            if (item.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondaryLight
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (isActive) ShrineGoldBright else FerozaPrimary,
                                trackColor = TextMutedLight.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الحالي: ${item.currentCount}/${item.targetCount} • الدورات: ${item.cyclesCompleted} • الكلي: ${item.totalCompletedCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondaryLight
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "تسبيح",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FerozaBright
                                    )
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = FerozaBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var title by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        var selectedCat by remember { mutableStateOf(DhikrCategory.ISTIGHFAR) }
        var targetText by remember { mutableStateOf("100") }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = SanctuarySurface,
            contentColor = TextPrimaryLight
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "إضافة ورد أو استغفار جديد",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ShrineGoldBright
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("نص الذكر أو الاستغفار") },
                    placeholder = { Text("مثال: يا قاضي الحاجات") },
                    singleLine = false,
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FerozaPrimary,
                        unfocusedBorderColor = TextMutedLight.copy(alpha = 0.45f),
                        focusedTextColor = TextPrimaryLight,
                        unfocusedTextColor = TextPrimaryLight,
                        focusedLabelColor = FerozaBright,
                        unfocusedLabelColor = TextSecondaryLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_dhikr_title_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { if (it.length <= 200) subtitle = it },
                    label = { Text("النية أو الفضل (اختياري)") },
                    placeholder = { Text("مثال: لقضاء الحوائج وتيسير الأمور") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FerozaPrimary,
                        unfocusedBorderColor = TextMutedLight.copy(alpha = 0.45f),
                        focusedTextColor = TextPrimaryLight,
                        unfocusedTextColor = TextPrimaryLight,
                        focusedLabelColor = FerozaBright,
                        unfocusedLabelColor = TextSecondaryLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "التصنيف",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondaryLight
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DhikrCategory.ISTIGHFAR,
                        DhikrCategory.SALAWAT,
                        DhikrCategory.ZIARA,
                        DhikrCategory.CUSTOM
                    ).forEach { cat ->
                        LiquidGlassPill(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat }
                        ) {
                            Text(
                                text = cat.arabicLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimaryLight
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "عدد الحبات في الدورة",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondaryLight
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("33", "70", "100", "110", "313", "1000").forEach { presetNum ->
                        LiquidGlassPill(
                            selected = targetText == presetNum,
                            accentColor = ShrineGold,
                            onClick = { targetText = presetNum }
                        ) {
                            Text(
                                text = presetNum,
                                style = MaterialTheme.typography.labelMedium,
                                color = ShrineGoldBright
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { input ->
                        targetText = input.filter { it.isDigit() }.take(5)
                    },
                    label = { Text("العدد المخصص") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FerozaPrimary,
                        unfocusedBorderColor = TextMutedLight.copy(alpha = 0.45f),
                        focusedTextColor = TextPrimaryLight,
                        unfocusedTextColor = TextPrimaryLight
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val target = (targetText.toLongOrNull() ?: 100L).coerceIn(1L, 100000L)
                        if (title.isNotBlank()) {
                            onAddCustomDhikr(title, subtitle, selectedCat, target)
                            showAddSheet = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FerozaPrimary,
                        contentColor = SanctuaryDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_custom_dhikr_button")
                ) {
                    Text(
                        text = "حفظ الذكر والبدء بالتسبيح",
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}
