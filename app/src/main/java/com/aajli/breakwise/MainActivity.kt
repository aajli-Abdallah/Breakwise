package com.aajli.breakwise

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.aajli.breakwise.engine.AppPrefs
import com.aajli.breakwise.engine.Locales
import com.aajli.breakwise.engine.Notifier
import com.aajli.breakwise.ui.BreakwiseTheme
import com.aajli.breakwise.ui.HomeScreen
import com.aajli.breakwise.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private var resumeTick by mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        val tag = newBase.getSharedPreferences("breakwise", Context.MODE_PRIVATE).getString("language", "system") ?: "system"
        super.attachBaseContext(Locales.wrap(newBase, tag))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notifier.ensureChannels(this)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val themeMode by AppPrefs.get(this).themeMode.collectAsState()
            BreakwiseTheme(mode = themeMode) {
                HomeScreen(vm = vm, resumeTick = resumeTick)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        val uri = i?.data
        if (i?.action == Intent.ACTION_VIEW && uri != null) vm.loadImport(uri)
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        vm.selfCheck()
    }
}
