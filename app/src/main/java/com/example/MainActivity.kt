package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AutoPilotViewModel
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.AutoPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoPilotTheme {
                val viewModel: AutoPilotViewModel = viewModel()
                val selectedTab by viewModel.selectedTab.collectAsState()

                var showNewAutomationModal by remember { mutableStateOf(false) }
                var showAddLinkModal by remember { mutableStateOf(false) }
                var showAddScheduleModal by remember { mutableStateOf(false) }
                var showAddProxyModal by remember { mutableStateOf(false) }
                var showExportModal by remember { mutableStateOf(false) }
                var showImportModal by remember { mutableStateOf(false) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { viewModel.selectTab(0) },
                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                label = { Text("Home", maxLines = 1, fontSize = 11.sp) }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { viewModel.selectTab(1) },
                                icon = { Icon(Icons.Default.SmartToy, contentDescription = "Agent") },
                                label = { Text("Agent", maxLines = 1, fontSize = 11.sp) }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { viewModel.selectTab(2) },
                                icon = { Icon(Icons.Default.AutoMode, contentDescription = "Automate") },
                                label = { Text("Automate", maxLines = 1, fontSize = 11.sp) }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { viewModel.selectTab(3) },
                                icon = { Icon(Icons.Default.VpnLock, contentDescription = "VPN") },
                                label = { Text("VPN", maxLines = 1, fontSize = 11.sp) }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 4,
                                onClick = { viewModel.selectTab(4) },
                                icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                                label = { Text("Profile", maxLines = 1, fontSize = 11.sp) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                viewModel = viewModel,
                                onOpenNewAutomationModal = { showNewAutomationModal = true },
                                onOpenAddScheduleModal = { showAddScheduleModal = true }
                            )
                            1 -> AgentScreen(
                                viewModel = viewModel,
                                onNavigateToVpn = { viewModel.selectTab(3) },
                                onOpenAddLinkModal = { showAddLinkModal = true }
                            )
                            2 -> AutomateScreen(
                                viewModel = viewModel,
                                onOpenCreateRuleModal = { showNewAutomationModal = true }
                            )
                            3 -> VpnScreen(
                                viewModel = viewModel,
                                onBackToHome = { viewModel.selectTab(0) },
                                onOpenAddProxyModal = { showAddProxyModal = true }
                            )
                            4 -> ProfileScreen(
                                viewModel = viewModel,
                                onOpenExportModal = { showExportModal = true },
                                onOpenImportModal = { showImportModal = true }
                            )
                        }
                    }

                    // Modals
                    if (showNewAutomationModal) {
                        NewAutomationDialog(viewModel = viewModel, onDismiss = { showNewAutomationModal = false })
                    }
                    if (showAddLinkModal) {
                        AddLinkDialog(viewModel = viewModel, onDismiss = { showAddLinkModal = false })
                    }
                    if (showAddScheduleModal) {
                        AddScheduleDialog(viewModel = viewModel, onDismiss = { showAddScheduleModal = false })
                    }
                    if (showAddProxyModal) {
                        AddProxyDialog(viewModel = viewModel, onDismiss = { showAddProxyModal = false })
                    }
                    if (showExportModal) {
                        ExportBackupDialog(viewModel = viewModel, onDismiss = { showExportModal = false })
                    }
                    if (showImportModal) {
                        ImportBackupDialog(viewModel = viewModel, onDismiss = { showImportModal = false })
                    }
                }
            }
        }
    }
}
