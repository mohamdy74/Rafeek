package com.rafeek.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.core.security.SecurityManager
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatternsAndInnerChildScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    var section by remember { mutableStateOf("PATTERNS") } // PATTERNS, INNER_CHILD, MODES
    var entryCategory by remember { mutableStateOf("IF_THEN") }
    var entryTitle by remember { mutableStateOf("") }
    var entryBody by remember { mutableStateOf("") }

    val toolCategories = listOf(
        "IF_THEN" to "خطة إذا-فإن",
        "COMPARISON" to "كاسر مقارنة",
        "ASSERTIVENESS" to "سلم حزم",
        "RIZQ" to "قلق رزق",
        "SMALL_WIN" to "مكسب صغير",
        "THOUGHT_RECORD" to "سجل أفكار",
        "ENV_DESIGN" to "تصميم بيئة",
        "SOCIAL" to "تواصل اجتماعي"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("الأنماط والطفل الداخلي", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = section == "PATTERNS", onClick = { section = "PATTERNS" }, label = { Text("الأنماط والخريطة") })
                FilterChip(selected = section == "INNER_CHILD", onClick = { section = "INNER_CHILD" }, label = { Text("الطفل الداخلي") })
                FilterChip(selected = section == "MODES", onClick = { section = "MODES" }, label = { Text("الأوضاع") })
            }
        }

        when (section) {
            "PATTERNS" -> {
                // Relapse Chain Map
                item {
                    SectionCard {
                        Text("خريطة سلسلة الانتكاس وكسر كل حلقة", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        StaticArabicContent.RELAPSE_CHAIN.forEach { link ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(
                                    "${link.order}. ${link.stage}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(link.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("أداة الكسر: ${link.breakerTool}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                // Quick builder for If-Then, Comparison breaker, Assertiveness, Rizq, Small Wins
                item {
                    SectionCard {
                        Text("بنّاء الأدوات الشخصية", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            toolCategories.forEach { (k, label) ->
                                FilterChip(selected = entryCategory == k, onClick = { entryCategory = k }, label = { Text(label) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = entryTitle,
                            onValueChange = { entryTitle = it },
                            label = {
                                Text(
                                    if (entryCategory == "IF_THEN") "إذا حدث... (الموقف)"
                                    else "عنوان قصير"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = entryBody,
                            onValueChange = { entryBody = it },
                            label = {
                                Text(
                                    if (entryCategory == "IF_THEN") "فإني سأفعل... (البديل العملي)"
                                    else "التفصيل أو الخطوة العملية"
                                )
                            },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                vm.addPatternEntry(entryCategory, entryTitle, entryBody)
                                entryTitle = ""
                                entryBody = ""
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("حفظ الأداة") }
                    }
                }

                // Saved entries
                item {
                    SectionCard {
                        Text("سجلاتك المحفوظة (${state.patternEntries.size})", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        if (state.patternEntries.isEmpty()) {
                            Text("أضف أول خطة إذا-فإن أو مكسب صغير لتبدأ مكتبتك الشخصية.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            state.patternEntries.take(15).forEach { e ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${e.category} • ${e.title}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            SecurityManager.decryptLocal(e.bodyEncrypted),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { vm.deletePatternEntry(e.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }

                // Boredom / Loneliness alternatives
                item {
                    SectionCard {
                        Text("بدائل سريعة للملل والوحدة", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        StaticArabicContent.BOREDOM_ALTERNATIVES.forEach { alt ->
                            Text("• $alt", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }
                }
            }

            "INNER_CHILD" -> {
                // Verified Qur'anic Mercy Verses
                item {
                    SectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                        Text("آيات رحمة وطمأنينة موثقة", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(8.dp))
                        StaticArabicContent.MERCY_VERSES.forEach { v ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(v.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text(v.reference, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                Text(v.reflection, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Unconditional Acceptance Cards
                item {
                    SectionCard {
                        Text("كروت القبول غير المشروط", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        StaticArabicContent.UNCONDITIONAL_CARDS.forEach { card ->
                            Text("• $card", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }

                // Letter to younger self / Safe place / Gentle timeline
                item {
                    SectionCard {
                        Text("رسالة للنفس الأصغر أو مكان آمن", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "خاطب نفسك القديمة برفق، بلا لوم للأهل ولا لنفسك. القيمة ثابتة بتكريم الله لا بشروط الناس.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = entryTitle,
                            onValueChange = { entryTitle = it },
                            label = { Text("عنوان (رسالة / احتياج / مكان آمن / خط زمني)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = entryBody,
                            onValueChange = { entryBody = it },
                            label = { Text("اكتب ما تحتاج سماعه الآن...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                vm.addPatternEntry("INNER_CHILD", entryTitle.ifBlank { "رسالة لطيفة" }, entryBody)
                                entryTitle = ""
                                entryBody = ""
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("حفظ محليًا ومشفرًا") }
                    }
                }
            }

            "MODES" -> {
                item {
                    SectionCard {
                        Text("أوضاع الحياة (تعديل الخطة برفق)", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        StaticArabicContent.LIFE_MODES.forEach { mode ->
                            val active = state.prefs.activeLifeMode == mode.key
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${mode.title} — ${mode.iconLabel}", style = MaterialTheme.typography.titleMedium, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                                    Text(mode.advice, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FilterChip(
                                    selected = active,
                                    onClick = { vm.setLifeMode(mode.key) },
                                    label = { Text(if (active) "نشط" else "تفعيل") }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
