package com.congtranv.foldablenodered.dashboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.congtranv.foldablenodered.dashboard.model.DashboardProfile
import kotlin.math.roundToInt

@Composable
fun ProfileEditDialog(
    initial: DashboardProfile?,
    onDismiss: () -> Unit,
    onSave: (DashboardProfile) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "http://100.") }
    var zoom by remember { mutableIntStateOf(initial?.zoomPercent ?: 100) }

    val normalizedUrl = url.trim().let { raw ->
        if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "http://$raw"
    }
    val canSave = name.isNotBlank() && url.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Thêm Dashboard" else "Sửa Dashboard") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên hiển thị") },
                    placeholder = { Text("Pi 3 Smart Home") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL Tailscale / Node-RED") },
                    placeholder = { Text("http://100.x.y.z:1880/ui") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column {
                    Text("Tỷ lệ thu phóng: $zoom%")
                    Slider(
                        value = zoom.toFloat(),
                        onValueChange = { zoom = (it / 5f).roundToInt() * 5 },
                        valueRange = 50f..200f
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val result = initial?.copy(
                        name = name.trim(),
                        url = normalizedUrl,
                        zoomPercent = zoom
                    ) ?: DashboardProfile(
                        name = name.trim(),
                        url = normalizedUrl,
                        zoomPercent = zoom
                    )
                    onSave(result)
                }
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Xóa")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Hủy")
                }
            }
        }
    )
}
