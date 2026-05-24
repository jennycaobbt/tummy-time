package com.babycare.tummytime

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.babycare.tummytime.ui.Navigation
import com.babycare.tummytime.ui.theme.TummyTimeTheme
import com.babycare.tummytime.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TummyTimeTheme {
                val vm: MainViewModel = viewModel()
                Navigation(vm)
            }
        }
    }
}
