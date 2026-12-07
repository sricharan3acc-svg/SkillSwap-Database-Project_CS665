@file:OptIn(ExperimentalMaterial3Api::class)

package edu.wsu.skillswap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import edu.wsu.skillswap.data.PostCard

@Composable
fun MatchScreen(vm: SwapViewModel, learnPostId: Long, onBack: () -> Unit) {
    var request by remember { mutableStateOf<PostCard?>(null) }
    var tutors by remember { mutableStateOf<List<PostCard>?>(null) }

    LaunchedEffect(learnPostId) {
        val (learnCard, found) = vm.tutorsFor(learnPostId)
        request = learnCard
        tutors = found
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tutors for #$learnPostId") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
            )
        }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            request?.let { learn ->
                item {
                    Column {
                        Text("Request", style = MaterialTheme.typography.labelLarge)
                        PostCardView(learn, onEdit = null, onFindTutors = null)
                        Text(
                            "Open TEACH posts for the same skill that share a day:",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
            val found = tutors
            when {
                found == null -> item { Text("Loading…") }
                found.isEmpty() -> item { Text("No open tutors share a day with this request yet.") }
                else -> items(found, key = { it.postId }) { tutor ->
                    PostCardView(tutor, onEdit = null, onFindTutors = null)
                }
            }
        }
    }
}
