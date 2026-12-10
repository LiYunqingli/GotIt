package com.gotit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gotit.app.ui.GotItApp
import com.gotit.app.ui.MainViewModel
import com.gotit.app.ui.MainViewModelFactory
import com.gotit.app.ui.theme.GotItTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as GotItApplication).container

        setContent {
            GotItTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModelFactory(container))
                GotItApp(vm)
            }
        }
    }
}
