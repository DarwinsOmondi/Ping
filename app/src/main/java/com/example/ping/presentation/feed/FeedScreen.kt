package com.example.ping.presentation.feed


import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ping.domain.model.Status
import com.example.ping.presentation.feed.components.StatusCard
import com.example.ping.presentation.navigation.BottomNavBar
import com.example.ping.ui.theme.PingTheme // Assuming you have a theme
import java.time.LocalDateTime

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFeedScreen() {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(text = "Feeds", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = { /* Handle settings click */ }) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            BottomNavBar()
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingActionButton(
                    onClick = { /* Handle update status click */ },
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Status")
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "Update Status...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Today",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val dummyStatuses = listOf(
                    Status(
                        id = "1",
                        userId = "Gilbert",
                        content = "Gilbert is vibing to Burna Boy",
                        emoji = "🎧",
                        imageUrl = "url1",
                        createdAt = LocalDateTime.now()
                    ),
                    Status(
                        id = "2",
                        userId = "Sophia",
                        content = "Sophia is feeling the love",
                        emoji = "😍",
                        imageUrl = "url2",
                        createdAt = java.time.LocalDateTime.now()
                    )
                )

                items(dummyStatuses) { status ->
                    StatusCard(status = status)
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Preview(showBackground = true)
@Composable
fun MainFeedScreenPreview() {
    PingTheme {
        MainFeedScreen()
    }
}