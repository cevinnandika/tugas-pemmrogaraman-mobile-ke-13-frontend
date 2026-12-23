package com.example.tugaspertemuan13_122.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Runtime Permission Kamera di Jetpack Compose (Just-in-Time + Graceful Degradation):
 * - Meminta izin hanya saat user menekan tombol.
 * - Jika ditolak: tampilkan pesan ramah (tidak crash).
 * - Jika ditolak permanen (2x di Android 11+): sediakan tombol "Buka Pengaturan".
 */
@Composable
fun CameraPermissionSection() {
    val context = LocalContext.current
    var isGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var statusText by remember {
        mutableStateOf(if (isGranted) "Izin Kamera Diberikan" else "Belum dicek")
    }
    var pernahDitolak by remember { mutableStateOf(false) }
    var ditolakPermanen by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isGranted = granted
        if (granted) {
            statusText = "Izin Kamera Diberikan — Kamera Siap Dipakai"
            pernahDitolak = false
            ditolakPermanen = false
        } else {
            pernahDitolak = true
            val activity = context.findActivity()
            val shouldShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA
                )
            ditolakPermanen = !shouldShowRationale
            statusText = if (ditolakPermanen) {
                "Izin kamera ditolak permanen. Buka Pengaturan aplikasi untuk mengaktifkannya."
            } else {
                "Izin kamera ditolak. Fitur foto catatan tetap nonaktif dengan aman."
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Runtime Permission (Kamera)", fontWeight = FontWeight.SemiBold)
        Text(
            text = "Status: $statusText",
            style = MaterialTheme.typography.bodySmall,
            color = if (isGranted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        OutlinedButton(
            onClick = {
                val check = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                if (check == PackageManager.PERMISSION_GRANTED) {
                    isGranted = true
                    statusText = "Kamera Siap Dipakai"
                } else {
                    launcher.launch(Manifest.permission.CAMERA)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isGranted) "Kamera Aktif (Cek Ulang)" else "Aktifkan Kamera")
        }

        if (pernahDitolak && ditolakPermanen) {
            TextButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Buka Pengaturan Aplikasi")
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
