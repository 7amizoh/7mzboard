@file:OptIn(ExperimentalMaterial3Api::class)

package com.mzboard

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun SoundDialog(
    old: Sound?, audio: String, image: String?, duration: Long, categories: List<String>,
    onPickImage: () -> Unit, onSave: (Sound) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit
) {
    val max = duration.coerceAtLeast(1L).toFloat()
    var name by remember { mutableStateOf(old?.name ?: "") }
    var category by remember { mutableStateOf(old?.category ?: "عام") }
    var favorite by remember { mutableStateOf(old?.favorite ?: false) }
    var range by remember {
        val s = (old?.start ?: 0L).toFloat().coerceIn(0f, max)
        val e = (old?.end?.takeIf { it > 0 }?.toFloat() ?: max).coerceIn(s, max)
        mutableStateOf(s..e)
    }
    fun sec(v: Float) = String.format(Locale.US, "%.1f", v / 1000)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (old == null) "إضافة صوت" else "تعديل الصوت") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم الصوت") }, singleLine = true)
                OutlinedTextField(category, { category = it }, label = { Text("التصنيف") }, singleLine = true)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach {
                        FilterChip(selected = category == it, onClick = { category = it }, label = { Text(it) })
                    }
                }
                Text("القص: من ${sec(range.start)} إلى ${sec(range.endInclusive)} ثانية")
                RangeSlider(value = range, onValueChange = { range = it }, valueRange = 0f..max)
                OutlinedButton(onClick = onPickImage) {
                    Text(if (image == null) "اختيار صورة" else "تغيير الصورة (تم اختيار صورة)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("المفضلة", Modifier.weight(1f))
                    Switch(checked = favorite, onCheckedChange = { favorite = it })
                }
                if (old != null) TextButton(onClick = onDelete) {
                    Text("حذف الصوت", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && range.endInclusive > range.start,
                onClick = {
                    val base = old ?: Sound(
                        name = "", audio = audio, image = null, category = "",
                        favorite = false, start = 0, end = 0
                    )
                    onSave(
                        base.copy(
                            name = name.trim(), image = image,
                            category = category.trim().ifEmpty { "عام" }, favorite = favorite,
                            start = range.start.toLong(), end = range.endInclusive.toLong()
                        )
                    )
                }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun SettingsDialog(
    columns: Int, accent: String,
    onColumns: (Int) -> Unit, onAccent: (String) -> Unit, onDismiss: () -> Unit
) {
    val colors = listOf(
        "#31244A" to "البنفسجي الأساسي", "#FFFFFF" to "الأبيض", "#000000" to "الأسود",
        "#E53935" to "الأحمر", "#FB8C00" to "البرتقالي", "#FDD835" to "الأصفر",
        "#43A047" to "الأخضر", "#1E88E5" to "الأزرق", "#3949AB" to "النيلي", "#8E24AA" to "البنفسجي"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الإعدادات") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("عدد الأزرار في الصف")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (2..4).forEach {
                        FilterChip(selected = columns == it, onClick = { onColumns(it) }, label = { Text("$it") })
                    }
                }
                Text("لون التطبيق")
                colors.forEach { (hex, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onAccent(hex) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(22.dp).background(parseColor(hex)).border(1.dp, MaterialTheme.colorScheme.outline))
                        Text(label, Modifier.weight(1f).padding(horizontal = 10.dp))
                        RadioButton(selected = accent == hex, onClick = { onAccent(hex) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("تم") } }
    )
}
