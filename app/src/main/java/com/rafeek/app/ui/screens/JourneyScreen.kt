package com.rafeek.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.rafeek.app.core.content.StaticArabicContent
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard

@Composable
fun JourneyScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    val doneCount = state.capsuleProgress.count { it.completed }
    val totalCount = StaticArabicContent.CAPSULES.size
    var expandedId by remember { mutableStateOf<String?>(StaticArabicContent.CAPSULES.first().id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("رحلة وكبسولات أوفلاين", style = MaterialTheme.typography.displaySmall)
            Text("دروس قصيرة مركّزة بدون إنترنت ومهمة متدرجة لكل كبسولة.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { if (totalCount == 0) 0f else doneCount.toFloat() / totalCount },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.height(4.dp))
            Text("مكتمل: $doneCount من $totalCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }

        StaticArabicContent.CAPSULES.forEach { cap ->
            item(key = cap.id) {
                val prog = state.capsuleProgress.firstOrNull { it.capsuleId == cap.id }
                val expanded = expandedId == cap.id
                SectionCard(
                    modifier = Modifier.clickable { expandedId = if (expanded) null else cap.id }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${cap.tag}  •  ${cap.readMinutes} دقائق", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            Text(cap.title, style = MaterialTheme.typography.titleLarge)
                        }
                        if (prog?.completed == true) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    AnimatedVisibility(visible = expanded) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            Text(cap.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Text("المهمة المتدرجة: ${cap.gradualTask}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = prog?.completed == true,
                                    onCheckedChange = { checked ->
                                        vm.toggleCapsuleDone(cap.id, checked, checked)
                                    }
                                )
                                Text("قرأت الكبسولة وطبّقت الخطوة")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}
