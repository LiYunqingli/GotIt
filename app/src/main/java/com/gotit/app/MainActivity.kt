package com.gotit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gotit.app.ui.GotItApp
import com.gotit.app.ui.MainViewModel
import com.gotit.app.ui.MainViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as GotItApplication).container

        setContent {
            // 皮肤由 GotItApp 内部根据设置决定，这里不再包一层固定主题
            val vm: MainViewModel = viewModel(factory = MainViewModelFactory(container))
            GotItApp(vm)
        }
    }
}
