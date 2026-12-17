package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.CrystalLakeGLSurfaceView
import com.example.ui.SettingsDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.CrystalLakeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CrystalLakeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val showSettings by viewModel.showSettings.collectAsState()
                val isCompareMode by viewModel.isCompareMode.collectAsState()

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            CrystalLakeGLSurfaceView(ctx).apply {
                                init(viewModel)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Compare mode badge
                    if (isCompareMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 48.dp)
                                .background(Color.Black.copy(alpha = 0.6f), shape = MaterialTheme.shapes.small)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "【原始静态高保真对照中】",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    // Bottom subtle hint
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 32.dp)
                            .background(Color.Black.copy(alpha = 0.4f), shape = MaterialTheme.shapes.extraLarge)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "双击屏幕设置参数 · 长按查看原图",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (showSettings) {
                        SettingsDialog(
                            viewModel = viewModel,
                            onDismiss = { viewModel.setShowSettings(false) }
                        )
                    }
                }
            }
        }
    }
}
