package com.tiochepe.delivery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tiochepe.delivery.data.firebase.AndroidFirebaseDependencies

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dependencies = AndroidFirebaseDependencies.create()
        setContent {
            App(dependencies = dependencies)
        }
    }
}