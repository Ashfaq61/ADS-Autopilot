package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AutoPilotViewModel
import com.example.data.ProxyNode

@Composable
fun NewAutomationDialog(
    viewModel: AutoPilotViewModel,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Custom Timed Session") }
    var targetUrl by remember { mutableStateOf("https://example.com") }
    var timerStr by remember { mutableStateOf("60") }
    var scheduleTime by remember { mutableStateOf("09:00 AM") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Automation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Task Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("Target Link URL") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timerStr,
                    onValueChange = { timerStr = it },
                    label = { Text("Timer (Seconds)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scheduleTime,
                    onValueChange = { scheduleTime = it },
                    label = { Text("Schedule Time (e.g. 09:00 AM)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                viewModel.addAutomation(name, "Timed Session", "Target: $targetUrl · ${timerStr}s timer")
                viewModel.addSchedule(name, targetUrl, scheduleTime, "Daily")
                onDismiss()
            }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddLinkDialog(
    viewModel: AutoPilotViewModel,
    onDismiss: () -> Unit
) {
    var url by remember { mutableStateOf("https://") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Target Link") },
        text = {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                viewModel.addLink(url)
                onDismiss()
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddScheduleDialog(
    viewModel: AutoPilotViewModel,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("Scheduled Task") }
    var link by remember { mutableStateOf("https://example.com") }
    var time by remember { mutableStateOf("10:00 AM") }
    var repeat by remember { mutableStateOf("Daily") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("Target Link") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = repeat, onValueChange = { repeat = it }, label = { Text("Repeat (Daily / Weekly)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                viewModel.addSchedule(title, link, time, repeat)
                onDismiss()
            }) {
                Text("Add Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddProxyDialog(
    viewModel: AutoPilotViewModel,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf("Private Proxy") }
    var country by remember { mutableStateOf("United States") }
    var host by remember { mutableStateOf("192.168.1.10") }
    var portStr by remember { mutableStateOf("1080") }
    var protocol by remember { mutableStateOf("SOCKS5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Private Proxy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host / IP") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = portStr, onValueChange = { portStr = it }, label = { Text("Port") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = protocol, onValueChange = { protocol = it }, label = { Text("Protocol (SOCKS5 / HTTP)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val port = portStr.toIntOrNull() ?: 1080
                val node = ProxyNode(
                    id = "p_" + System.currentTimeMillis(),
                    label = label,
                    country = country,
                    host = host,
                    port = port,
                    protocol = protocol,
                    type = "Private",
                    pingMs = (20..90).random(),
                    isConnected = false,
                    relayInfo = "SOCKS5 Tunnel"
                )
                viewModel.addProxy(node)
                onDismiss()
            }) {
                Text("Add Proxy")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ExportBackupDialog(
    viewModel: AutoPilotViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val jsonStr = remember { viewModel.exportBackup() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export JSON Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Copy configuration JSON below:", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                OutlinedTextField(
                    value = jsonStr,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("AutoPilot Backup", jsonStr)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(context, "Copied backup to clipboard!", Toast.LENGTH_SHORT).show()
                onDismiss()
            }) {
                Text("Copy to Clipboard")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ImportBackupDialog(
    viewModel: AutoPilotViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var jsonInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import JSON Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paste configuration JSON below:", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    placeholder = { Text("Paste JSON here...") }
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val success = viewModel.importBackup(jsonInput)
                if (success) {
                    Toast.makeText(context, "Restored configuration successfully!", Toast.LENGTH_SHORT).show()
                    onDismiss()
                } else {
                    Toast.makeText(context, "Invalid JSON format.", Toast.LENGTH_SHORT).show()
                }
            }) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
