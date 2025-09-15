package com.example.ping

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ping.presentation.navigation.BottomNavBar
import com.example.ping.presentation.profile.components.PostCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFeedScreen() {
    Scaffold(
        bottomBar = {
            BottomNavBar()
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // A list of posts or status updates would go here.
            // For this example, we'll just add a few instances of the card.
            items(10) {
               PostCard()
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainFeedScreenPreview() {
    MainFeedScreen()
}