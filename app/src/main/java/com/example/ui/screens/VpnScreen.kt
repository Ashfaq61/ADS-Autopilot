package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AutoPilotViewModel
import com.example.data.ProxyNode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VpnScreen(
    viewModel: AutoPilotViewModel,
    onBackToHome: () -> Unit,
    onOpenAddProxyModal: () -> Unit
) {
    val proxies by viewModel.proxies.collectAsState()
    var selectedSegment by remember { mutableStateOf(0) } // 0: VPN, 1: Residential, 2: Proxies

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onBackToHome, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Text("VPN Protection", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }

                IconButton(onClick = { viewModel.refreshLatency() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Latency")
                }
            }
        }

        // Residential Proxy Card ("Paid Pro & private I3")
        item {
            val connectedProxy = proxies.find { it.isConnected }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (connectedProxy != null) Color(0xFF10B981).copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (connectedProxy != null) Color(0xFF10B981) else MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.VpnLock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text("Residential Proxy", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(connectedProxy?.label ?: "Not Connected", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                        Switch(
                            checked = connectedProxy != null,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    val firstPaid = proxies.firstOrNull { it.type == "Paid Pro" } ?: proxies.firstOrNull()
                                    firstPaid?.let { viewModel.connectProxy(it.id) }
                                } else {
                                    connectedProxy?.let { viewModel.connectProxy("") }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Segmented Tabs: VPN, Residential, Proxies
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("VPN Nodes", "Residential", "Proxies").forEachIndexed { idx, label ->
                    val selected = selectedSegment == idx
                    OutlinedButton(
                        onClick = { selectedSegment = idx },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }

        // Private Residential Card if Proxies tab selected
        if (selectedSegment == 2) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Private Residential SOCKS5", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("SOCKS5 · HTTP · HTTPS custom tunnels", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                        }
                        Button(
                            onClick = onOpenAddProxyModal,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Filter nodes based on segment
        val filteredProxies = when (selectedSegment) {
            0 -> proxies.filter { it.type == "Paid Pro" }
            1 -> proxies.filter { it.type == "Free ISP" }
            else -> proxies
        }

        item {
            Text(
                text = when (selectedSegment) {
                    0 -> "Paid Pro Secure Servers"
                    1 -> "Free ISP Nodes (Carrier & Broadband)"
                    else -> "All Configured Proxy Nodes"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        items(filteredProxies) { proxy ->
            ProxyNodeCard(
                proxy = proxy,
                onConnect = { viewModel.connectProxy(proxy.id) },
                onDelete = { viewModel.removeProxy(proxy.id) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun ProxyNodeCard(proxy: ProxyNode, onConnect: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(proxy.label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(proxy.protocol, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("${proxy.country} · ${proxy.host}:${proxy.port} · Ping: ${proxy.pingMs}ms", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (proxy.isConnected) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (proxy.isConnected) "Connected" else "Connect", fontSize = 12.sp)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
