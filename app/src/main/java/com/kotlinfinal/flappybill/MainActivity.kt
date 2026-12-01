package com.kotlinfinal.flappybill

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kotlinfinal.flappybill.ui.FlappyBillApp

// [導覽 1] App 進入點：啟用全螢幕 Edge-to-Edge 並載入 Jetpack Compose 主畫面（直式鎖定於 AndroidManifest.xml）
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlappyBillApp()
        }
    }
}
