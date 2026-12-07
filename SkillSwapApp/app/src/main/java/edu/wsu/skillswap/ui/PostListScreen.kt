@file:OptIn(ExperimentalMaterial3Api::class)

package edu.wsu.skillswap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import edu.wsu.skillswap.data.PostCard

@Composable
fun PostListScreen(
    vm: SwapViewModel,
    onNewPost: () -> Unit,
    onEdit: (Long) -> Unit,
    onFindTutors: (Long) -> Unit,
    onStudents: () -> Unit
) {
    val allCards by vm.postCards.collectAsState()
    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    val visibleCards = allCards.filter { typeFilter == "ALL" || it.postType == typeFilter }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SkillSwap") },
                actions = { TextButton(onClick = onStudents) { Text("Students") } }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNewPost, icon = { Text("+") }, text = { Text("New post") })
        }
    ) { insets ->
        Column(Modifier.padding(insets).fillMaxSize()) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChoiceRow(listOf("ALL", "TEACH", "LEARN"), typeFilter) { typeFilter = it }
                Spacer(Modifier.width(12.dp))
                Text("${visibleCards.size} posts", style = MaterialTheme.typography.bodySmall)
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleCards, key = { it.postId }) { card ->
                    PostCardView(card, onEdit, onFindTutors)
                }
            }
        }
    }
}

@Composable
fun PostCardView(card: PostCard, onEdit: ((Long) -> Unit)?, onFindTutors: ((Long) -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "#${card.postId}  ${card.skillName}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    card.postType,
                    fontWeight = FontWeight.Bold,
                    color = if (card.postType == "TEACH") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.tertiary
                )
            }
            Text("${card.studentName} · ${card.skillLevel} · ${card.status}", style = MaterialTheme.typography.bodyMedium)

            val dayText = card.dayList.joinToString(", ")
            if (dayText.isEmpty()) {
                // should never happen; if it does, availability rows were lost
                Text("Days: none", color = MaterialTheme.colorScheme.error)
            } else {
                Text("Days: $dayText", style = MaterialTheme.typography.bodyMedium)
            }

            if (onEdit != null || onFindTutors != null) {
                Row {
                    if (onEdit != null) TextButton(onClick = { onEdit(card.postId) }) { Text("Edit") }
                    if (onFindTutors != null && card.postType == "LEARN" && card.status == "open") {
                        TextButton(onClick = { onFindTutors(card.postId) }) { Text("Find tutors") }
                    }
                }
            }
        }
    }
}
