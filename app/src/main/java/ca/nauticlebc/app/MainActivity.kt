package ca.nauticlebc.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import ca.nauticlebc.app.account.CloudSync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ca.nauticlebc.app.ui.NauticleApp
import ca.nauticlebc.app.ui.NauticleTheme
import ca.nauticlebc.app.ui.Look
import ca.nauticlebc.app.ui.LookState
import ca.nauticlebc.app.ui.redLight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        LookState.load(this)
        setContent {
            NauticleTheme {
                Box(Modifier.fillMaxSize().redLight(LookState.current == Look.RED)) {
                    NauticleApp()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Signed-in learners: bring this phone and their account into line. If the account had newer work,
        // the phone copy was replaced, so rebuild the screens from it.
        lifecycleScope.launch {
            if (CloudSync.sync(this@MainActivity).localReplaced) recreate()
        }
    }

    override fun onStop() {
        super.onStop()
        // Save what was done in this session. Push only: never rewrite the phone while it is in the background.
        val app = applicationContext
        background.launch { CloudSync.sync(app, pushOnly = true) }
    }

    private companion object {
        val background = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }
}
