@file:OptIn(ExperimentalMaterial3Api::class)

package edu.wsu.skillswap.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import edu.wsu.skillswap.data.SaveOutcome
import kotlinx.coroutines.launch

@Composable
fun StudentScreen(vm: SwapViewModel, onBack: () -> Unit) {
    val studentList by vm.students.collectAsState()

    var nameText by remember { mutableStateOf("") }
    var emailText by remember { mutableStateOf("") }
    var majorText by remember { mutableStateOf("") }
    var fieldProblems by remember { mutableStateOf(mapOf<String, String>()) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Students") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
            )
        }
    ) { insets ->
        LazyColumn(
            modifier = Modifier.padding(insets),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column {
                    Text("Add a student", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it; fieldProblems = fieldProblems - "name" },
                        label = { Text("Full name") },
                        singleLine = true,
                        isError = "name" in fieldProblems,
                        supportingText = { fieldProblems["name"]?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = emailText,
                        onValueChange = { emailText = it; fieldProblems = fieldProblems - "email" },
                        label = { Text("School email (.edu)") },
                        singleLine = true,
                        isError = "email" in fieldProblems,
                        supportingText = { fieldProblems["email"]?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = majorText,
                        onValueChange = { majorText = it; fieldProblems = fieldProblems - "major" },
                        label = { Text("Major (optional)") },
                        singleLine = true,
                        isError = "major" in fieldProblems,
                        supportingText = { fieldProblems["major"]?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    ProblemText(fieldProblems["form"])
                    Button(
                        onClick = {
                            scope.launch {
                                when (val outcome = vm.addStudent(nameText, emailText, majorText)) {
                                    is SaveOutcome.Saved -> {
                                        Toast.makeText(context, "Student added", Toast.LENGTH_SHORT).show()
                                        nameText = ""; emailText = ""; majorText = ""
                                        fieldProblems = emptyMap()
                                    }
                                    is SaveOutcome.Rejected -> fieldProblems = outcome.problems
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add student") }

                    Text(
                        "${studentList.size} students",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
            items(studentList, key = { it.studentId }) { student ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(student.fullName, style = MaterialTheme.typography.titleSmall)
                        Text(student.email, style = MaterialTheme.typography.bodySmall)
                        student.major?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}
