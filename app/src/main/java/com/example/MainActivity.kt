package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.GetItApp
import com.example.ui.GetItViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GetItViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GetItApp(viewModel = viewModel)
        }
    }
}
