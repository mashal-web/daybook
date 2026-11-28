package com.mashal.daybook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import com.mashal.daybook.ui.DaybookApp
import com.mashal.daybook.ui.theme.DaybookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DaybookTheme(darkTheme = isSystemInDarkTheme()) {
                DaybookApp()
            }
        }
    }
}
