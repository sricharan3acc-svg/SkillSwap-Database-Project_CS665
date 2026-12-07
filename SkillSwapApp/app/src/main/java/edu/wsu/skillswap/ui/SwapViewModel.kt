package edu.wsu.skillswap.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import edu.wsu.skillswap.data.PostCard
import edu.wsu.skillswap.data.SkillRow
import edu.wsu.skillswap.data.SkillSwapDb
import edu.wsu.skillswap.data.StudentRow
import edu.wsu.skillswap.data.SwapRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SwapViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SwapRepository(SkillSwapDb.get(app))

    val postCards: StateFlow<List<PostCard>> =
        repo.postCards.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val students: StateFlow<List<StudentRow>> =
        repo.students.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val skills: StateFlow<List<SkillRow>> =
        repo.skills.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun addStudent(name: String, email: String, major: String) = repo.addStudent(name, email, major)

    suspend fun addPost(studentId: Long?, skillName: String, postType: String?, level: String?, days: Set<String>) =
        repo.addPost(studentId, skillName, postType, level, days)

    suspend fun loadForEdit(postId: Long) = repo.loadForEdit(postId)

    suspend fun saveEdit(postId: Long, level: String?, status: String?, days: Set<String>) =
        repo.saveEdit(postId, level, status, days)

    suspend fun tutorsFor(learnPostId: Long) = repo.tutorsFor(learnPostId)
}
