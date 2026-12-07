package edu.wsu.skillswap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import edu.wsu.skillswap.ui.MatchScreen
import edu.wsu.skillswap.ui.PostFormScreen
import edu.wsu.skillswap.ui.PostListScreen
import edu.wsu.skillswap.ui.StudentScreen
import edu.wsu.skillswap.ui.SwapViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF00695C),
                    tertiary = Color(0xFF8E4A00)
                )
            ) {
                Surface(Modifier.fillMaxSize()) {
                    SkillSwapRoot()
                }
            }
        }
    }
}

private sealed interface Screen {
    data object Posts : Screen
    data object NewPost : Screen
    data class EditPost(val postId: Long) : Screen
    data class Tutors(val learnPostId: Long) : Screen
    data object Students : Screen
}

@Composable
private fun SkillSwapRoot(vm: SwapViewModel = viewModel()) {
    var screen by remember { mutableStateOf<Screen>(Screen.Posts) }
    val goHome = { screen = Screen.Posts }

    BackHandler(enabled = screen != Screen.Posts) { goHome() }

    when (val current = screen) {
        Screen.Posts -> PostListScreen(
            vm = vm,
            onNewPost = { screen = Screen.NewPost },
            onEdit = { screen = Screen.EditPost(it) },
            onFindTutors = { screen = Screen.Tutors(it) },
            onStudents = { screen = Screen.Students }
        )
        Screen.NewPost -> PostFormScreen(vm, editPostId = null, onBack = goHome)
        is Screen.EditPost -> PostFormScreen(vm, editPostId = current.postId, onBack = goHome)
        is Screen.Tutors -> MatchScreen(vm, current.learnPostId, onBack = goHome)
        Screen.Students -> StudentScreen(vm, onBack = goHome)
    }
}
