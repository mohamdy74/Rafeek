package com.rafeek.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rafeek.app.domain.ReportFieldOptions
import com.rafeek.app.ui.RafeekUiState
import com.rafeek.app.ui.RafeekViewModel
import com.rafeek.app.ui.components.SectionCard

@Composable
fun CompanionScreen(
    state: RafeekUiState,
    vm: RafeekViewModel
) {
    var name by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }
    var personalNote by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(ReportFieldOptions()) }

    val previewText = vm.buildReport(options, personalNote)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("الرفيق والتقرير الاختياري", style = MaterialTheme.typography.displaySmall)
            Text("لا توجد مشاركة تلقائية أبدًا. أنت تختار كل حقل وتشارك عبر النظام فقط.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Companions list
        item {
            SectionCard {
                Text("رفيق الثقة البشري", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text("القرابة/الدور") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(14.dp))
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.addCompanion(name, relation, ""); name = ""; relation = "" }, shape = RoundedCornerShape(12.dp)) {
                    Text("إضافة رفيق")
                }
                state.companions.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            if (c.relation.isNotBlank()) Text(c.relation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.deleteCompanion(c.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }
        }

        // Field-by-field opt-in report
        item {
            SectionCard {
                Text("بناء التقرير حقلًا بحقل", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                CheckOpt("الأيام الحامية التراكمية", options.includeProtectiveDays) { options = options.copy(includeProtectiveDays = it) }
                CheckOpt("الموجات التي نجت", options.includeWavesSurvived) { options = options.copy(includeWavesSurvived = it) }
                CheckOpt("نسبة الالتزام", options.includeCommitmentRate) { options = options.copy(includeCommitmentRate = it) }
                CheckOpt("ملخص النوم", options.includeSleepSummary) { options = options.copy(includeSleepSummary = it) }
                CheckOpt("ملخص المزاج", options.includeMoodSummary) { options = options.copy(includeMoodSummary = it) }
                CheckOpt("عدد طلبات إضعاف الحماية", options.includeWeakenRequests) { options = options.copy(includeWeakenRequests = it) }
                CheckOpt("إضافة ملاحظة شخصية", options.includePersonalNote) { options = options.copy(includePersonalNote = it) }

                if (options.includePersonalNote) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = personalNote,
                        onValueChange = { personalNote = it },
                        label = { Text("ملاحظتك الاختيارية") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("معاينة قبل المشاركة:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                Text(previewText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { vm.shareTextSystem(previewText) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("مشاركة التقرير باختياري")
                    }
                    OutlinedButton(
                        onClick = { vm.shareTextSystem("السلام عليكم، محتاج دقيقتين تواصل ودعوة النهاردة. جزاك الله خيرًا.") },
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("نداء سريع") }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun CheckOpt(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
