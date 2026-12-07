@file:OptIn(ExperimentalMaterial3Api::class)

package edu.wsu.skillswap.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import edu.wsu.skillswap.data.EditSnapshot
import edu.wsu.skillswap.data.SaveOutcome
import edu.wsu.skillswap.validation.FormChecks
import kotlinx.coroutines.launch

/** editPostId == null -> new post, otherwise edit level / status / days of that post. */
@Composable
fun PostFormScreen(vm: SwapViewModel, editPostId: Long?, onBack: () -> Unit) {
    val studentList by vm.students.collectAsState()
    val skillList by vm.skills.collectAsState()

    var pickedStudentId by remember { mutableStateOf<Long?>(null) }
    var studentMenuOpen by remember { mutableStateOf(false) }
    var skillText by remember { mutableStateOf("") }
    var pickedType by remember { mutableStateOf<String?>(null) }
    var pickedLevel by remember { mutableStateOf<String?>(null) }
    var pickedStatus by remember { mutableStateOf("open") }
    var pickedDays by remember { mutableStateOf(setOf<String>()) }
    var fieldProblems by remember { mutableStateOf(mapOf<String, String>()) }
    var editTarget by remember { mutableStateOf<EditSnapshot?>(null) }
    var busySaving by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    if (editPostId != null) {
        LaunchedEffect(editPostId) {
            vm.loadForEdit(editPostId)?.let { snap ->
                editTarget = snap
                pickedLevel = snap.level
                pickedStatus = snap.status
                pickedDays = snap.days
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (editPostId == null) "New post" else "Edit post #$editPostId") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
            )
        }
    ) { insets ->
        Column(
            Modifier
                .padding(insets)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (editPostId == null) {
                FieldLabel("Student")
                Box {
                    val studentName = studentList.firstOrNull { it.studentId == pickedStudentId }?.fullName
                    OutlinedButton(onClick = { studentMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(studentName ?: "Choose a student")
                    }
                    DropdownMenu(expanded = studentMenuOpen, onDismissRequest = { studentMenuOpen = false }) {
                        studentList.forEach { student ->
                            DropdownMenuItem(
                                text = { Text(student.fullName) },
                                onClick = {
                                    pickedStudentId = student.studentId
                                    studentMenuOpen = false
                                    fieldProblems = fieldProblems - "student"
                                }
                            )
                        }
                    }
                }
                ProblemText(fieldProblems["student"])

                FieldLabel("Skill")
                OutlinedTextField(
                    value = skillText,
                    onValueChange = {
                        skillText = it
                        fieldProblems = fieldProblems - "skill"
                    },
                    singleLine = true,
                    isError = "skill" in fieldProblems,
                    placeholder = { Text("e.g. Python") },
                    supportingText = {
                        Text(fieldProblems["skill"] ?: "Existing: " + skillList.joinToString { it.skillName })
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                FieldLabel("Post type")
                ChoiceRow(FormChecks.POST_TYPES, pickedType) {
                    pickedType = it
                    fieldProblems = fieldProblems - "type"
                }
                ProblemText(fieldProblems["type"])
            } else {
                editTarget?.let { snap ->
                    Text(
                        "${snap.card.skillName} · ${snap.card.postType} · ${snap.card.studentName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            FieldLabel("Skill level")
            ChoiceRow(FormChecks.LEVELS, pickedLevel) {
                pickedLevel = it
                fieldProblems = fieldProblems - "level"
            }
            ProblemText(fieldProblems["level"])

            if (editPostId != null) {
                FieldLabel("Status")
                ChoiceRow(FormChecks.STATUSES, pickedStatus) {
                    pickedStatus = it
                    fieldProblems = fieldProblems - "status"
                }
                ProblemText(fieldProblems["status"])
            }

            FieldLabel("Available days")
            DayPicker(pickedDays) { day ->
                pickedDays = if (day in pickedDays) pickedDays - day else pickedDays + day
                fieldProblems = fieldProblems - "days"
            }
            ProblemText(fieldProblems["days"])

            ProblemText(fieldProblems["form"])

            Button(
                onClick = {
                    scope.launch {
                        busySaving = true
                        val outcome = if (editPostId == null) {
                            vm.addPost(pickedStudentId, skillText, pickedType, pickedLevel, pickedDays)
                        } else {
                            vm.saveEdit(editPostId, pickedLevel, pickedStatus, pickedDays)
                        }
                        busySaving = false
                        when (outcome) {
                            is SaveOutcome.Saved -> {
                                Toast.makeText(context, "Saved post #${outcome.rowId}", Toast.LENGTH_SHORT).show()
                                onBack()
                            }
                            is SaveOutcome.Rejected -> fieldProblems = outcome.problems
                        }
                    }
                },
                enabled = !busySaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
            ) {
                Text(if (editPostId == null) "Create post" else "Save changes")
            }
        }
    }
}
