package app.halfhalfhour.tracker

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import org.koin.android.ext.android.get

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        get<AndroidReminderScheduler>().refreshPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        get<AndroidReminderScheduler>().permissionRequester = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        setContent { App() }
    }

    override fun onResume() {
        super.onResume()
        get<AndroidReminderScheduler>().refreshPermission()
    }

    override fun onDestroy() {
        get<AndroidReminderScheduler>().permissionRequester = null
        super.onDestroy()
    }
}
