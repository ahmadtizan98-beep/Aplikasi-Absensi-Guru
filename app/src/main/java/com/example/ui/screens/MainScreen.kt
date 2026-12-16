package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.google.firebase.auth.FirebaseUser
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.admin.AdminScreen
import com.example.ui.screens.attendance.AttendanceScreen
import com.example.ui.screens.history.HistoryScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AttendanceViewModel
import com.example.ui.viewmodel.SettingsViewModel

enum class MainTab(val title: String) {
    ATTENDANCE("Absensi"),
    HISTORY("Riwayat"),
    ADMIN("Kelola Data"),
    SETTINGS("Pengaturan")
}

@Composable
fun MainScreen(
    attendanceViewModel: AttendanceViewModel = viewModel(),
    adminViewModel: AdminViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(MainTab.ATTENDANCE) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasCameraPermission = permissions[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasLocationPermission = (permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false) ||
                                (permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false)
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // BackHandler: return to Attendance screen when back pressed from other tabs
    if (currentTab != MainTab.ATTENDANCE) {
        BackHandler {
            currentTab = MainTab.ATTENDANCE
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == MainTab.ATTENDANCE,
                    onClick = { currentTab = MainTab.ATTENDANCE },
                    icon = {
                        Icon(
                            if (currentTab == MainTab.ATTENDANCE) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt,
                            contentDescription = "Absensi"
                        )
                    },
                    label = { Text("Absensi", fontSize = 11.sp, fontWeight = if (currentTab == MainTab.ATTENDANCE) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF064E3B),
                        selectedTextColor = Color(0xFF064E3B),
                        indicatorColor = Color(0xFFD1FAE5)
                    )
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.HISTORY,
                    onClick = { currentTab = MainTab.HISTORY },
                    icon = {
                        Icon(
                            if (currentTab == MainTab.HISTORY) Icons.Filled.History else Icons.Outlined.History,
                            contentDescription = "Riwayat"
                        )
                    },
                    label = { Text("Riwayat", fontSize = 11.sp, fontWeight = if (currentTab == MainTab.HISTORY) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF064E3B),
                        selectedTextColor = Color(0xFF064E3B),
                        indicatorColor = Color(0xFFD1FAE5)
                    )
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.ADMIN,
                    onClick = { currentTab = MainTab.ADMIN },
                    icon = {
                        Icon(
                            if (currentTab == MainTab.ADMIN) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                            contentDescription = "Kelola Data"
                        )
                    },
                    label = { Text("Kelola Data", fontSize = 11.sp, fontWeight = if (currentTab == MainTab.ADMIN) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF064E3B),
                        selectedTextColor = Color(0xFF064E3B),
                        indicatorColor = Color(0xFFD1FAE5)
                    )
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.SETTINGS,
                    onClick = { currentTab = MainTab.SETTINGS },
                    icon = {
                        Icon(
                            if (currentTab == MainTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                            contentDescription = "Pengaturan"
                        )
                    },
                    label = { Text("Pengaturan", fontSize = 11.sp, fontWeight = if (currentTab == MainTab.SETTINGS) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF064E3B),
                        selectedTextColor = Color(0xFF064E3B),
                        indicatorColor = Color(0xFFD1FAE5)
                    )
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Permission Banner if required
            if (!hasCameraPermission || !hasLocationPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Izin Kamera & Lokasi Diperlukan",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = "Aplikasi membutuhkan kamera selfie & GPS untuk verifikasi absensi valid.",
                                fontSize = 10.sp,
                                color = Color(0xFFB45309)
                            )
                        }
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Izinkan", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Firebase Cloud Authentication Banner
            val currentUser by attendanceViewModel.authManager.currentUser.collectAsState()
            val isAuthenticating by attendanceViewModel.authManager.isAuthenticating.collectAsState()
            val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (currentUser != null) Color(0xFFD1FAE5) else Color(0xFFF1F5F9),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentUser != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = Color(0xFF064E3B),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = currentUser?.displayName ?: (currentUser?.email ?: "Terhubung"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF064E3B)
                                )
                                Text(
                                    text = "Firebase Cloud Terhubung (asia-southeast1)",
                                    fontSize = 9.sp,
                                    color = Color(0xFF059669)
                                )
                            }
                        }
                        androidx.compose.material3.TextButton(
                            onClick = { attendanceViewModel.authManager.signOut(coroutineScope) }
                        ) {
                            Text("Keluar", fontSize = 10.sp, color = Color(0xFFDC2626))
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFF064E3B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cadangkan ke Firebase Cloud",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0F172A)
                            )
                        }
                        Button(
                            onClick = {
                                attendanceViewModel.authManager.signInWithGoogle(coroutineScope)
                            },
                            enabled = !isAuthenticating,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            if (isAuthenticating) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 1.5.dp)
                            } else {
                                Text("Masuk Google", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            // Screen content switcher
            when (currentTab) {
                MainTab.ATTENDANCE -> AttendanceScreen(viewModel = attendanceViewModel)
                MainTab.HISTORY -> HistoryScreen(viewModel = adminViewModel)
                MainTab.ADMIN -> AdminScreen(viewModel = adminViewModel)
                MainTab.SETTINGS -> SettingsScreen(
                    viewModel = settingsViewModel,
                    attendanceViewModel = attendanceViewModel
                )
            }
        }
    }
}
