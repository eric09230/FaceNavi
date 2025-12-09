package com.example.facenavi.ui.permission

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.facenavi.service.FaceNaviAccessibilityService
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.theme.TechTheme

@Composable
fun PermissionScreen(
    onNavigateToDashboard: () -> Unit
) {
    val context = LocalContext.current
    var permissionCheckTrigger by remember { mutableStateOf(0) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionCheckTrigger++
    }

    // Trigger recomposition when permissions change
    val trigger = permissionCheckTrigger

    val hasCameraPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    val hasOverlayPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
    } else {
        true
    }

    val hasAccessibilityPermission = FaceNaviAccessibilityService.isEnabled(context)

    // Auto-navigate to Dashboard when all permissions granted
    LaunchedEffect(hasCameraPermission, hasOverlayPermission, hasAccessibilityPermission) {
        if (hasCameraPermission && hasOverlayPermission && hasAccessibilityPermission) {
            onNavigateToDashboard()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "FaceNavi",
            color = TechTheme.TextPrimary,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )

        Text(
            text = "非接觸式操作控制",
            color = TechTheme.TextSecondary,
            fontSize = 17.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        PermissionCard(
            title = "相機權限",
            description = "用於臉部偵測",
            isGranted = hasCameraPermission,
            onRequest = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        )

        PermissionCard(
            title = "懸浮視窗權限",
            description = "用於顯示游標",
            isGranted = hasOverlayPermission,
            onRequest = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    context.startActivity(intent)
                }
            }
        )

        PermissionCard(
            title = "無障礙服務",
            description = "用於全域點擊",
            isGranted = hasAccessibilityPermission,
            onRequest = {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                context.startActivity(intent)
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        val allPermissionsGranted = hasCameraPermission && hasOverlayPermission && hasAccessibilityPermission

        if (!allPermissionsGranted) {
            Text(
                text = "請授權所有權限以繼續",
                color = TechTheme.AccentRed,
                fontSize = 14.sp
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            permissionCheckTrigger++
        }
    }
}

@Composable
fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onRequest: () -> Unit
) {
    GlassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TechTheme.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    color = TechTheme.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (isGranted) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "已授權",
                    tint = TechTheme.AccentGreen,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                TextButton(onClick = onRequest) {
                    Text(
                        text = "授權",
                        color = TechTheme.AccentBlue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
