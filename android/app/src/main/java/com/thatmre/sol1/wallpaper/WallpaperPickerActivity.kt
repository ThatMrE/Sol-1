package com.thatmre.sol1.wallpaper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.thatmre.sol1.data.Repo
import com.thatmre.sol1.ui.Sol1Theme
import com.thatmre.sol1.widget.TrackerPicker
import kotlinx.coroutines.launch

/** The wallpaper's settings, from the system wallpaper picker: which tracker the tree shows. */
class WallpaperPickerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            Sol1Theme {
                TrackerPicker("Show on the wallpaper") { trackerId ->
                    lifecycleScope.launch {
                        Repo.setWallpaperTracker(this@WallpaperPickerActivity, trackerId)
                        finish()
                    }
                }
            }
        }
    }
}
