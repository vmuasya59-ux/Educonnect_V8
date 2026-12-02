package com.educonnect.v8

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.educonnect.v8.data.*
import com.educonnect.v8.ai.TeacherMbithiService
import com.educonnect.v8.sync.SyncManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Tab(val label: String) { Home("Home"), Classes("Classes"), Work("Work"), Library("Library"), Mbithi("Mbithi AI"), Meetings("Meetings"), Reports("Reports") }
private val roles = listOf("Administrator", "Teacher", "Learner", "Guardian")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SyncManager(this).scheduleSyncWorker()
        setContent { EduConnectTheme { EduConnectRoot() } }
    }
}

@Composable
private fun EduConnectRoot() {
    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val dao = remember { db.edu() }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(Tab.Home) }
    var role by remember { mutableStateOf("Teacher") }
    var resources by remember { mutableStateOf(emptyList<LearningResource>()) }
    var assignments by remember { mutableStateOf(emptyList<Assignment>()) }
    var submissions by remember { mutableStateOf(emptyList<Submission>()) }
    var users by remember { mutableStateOf(emptyList<SchoolUser>()) }
    var meetings by remember { mutableStateOf(emptyList<Meeting>()) }
    var status by remember { mutableStateOf("Offline-ready • local database active") }
    fun refresh() { scope.launch { resources = dao.resources(); assignments = dao.assignments(); submissions = dao.submissions(); users = dao.users(); meetings = dao.meetings() } }
    LaunchedEffect(Unit) {
        refresh()
        if (dao.resources().isEmpty()) {
            listOf(
                LearningResource(title="Number operations and place value", subject="Mathematics", grade=4, kind="CBC Notes", description="Original revision notes and practice activities."),
                LearningResource(title="Reading comprehension", subject="English", grade=4, kind="Learning activity", description="Read, infer, summarise and answer comprehension questions."),
                LearningResource(title="Mshale wa matumaini", subject="Kiswahili", grade=7, kind="Set-book study guide", description="Teacher-created study guide placeholder; add school-approved notes."),
                LearningResource(title="Wema hauozi", subject="Kiswahili", grade=8, kind="Set-book study guide", description="Teacher-created study guide placeholder; add school-approved notes."),
                LearningResource(title="Hodi Hodi Mashairi", subject="Kiswahili", grade=9, kind="Set-book study guide", description="Teacher-created study guide placeholder; add school-approved notes.")
            ).forEach { dao.addResource(it) }
            refresh()
        }
    }
    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("EDUCONNECT", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Learning connected • Kenya CBC & 8-4-4", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { refresh(); status = "Data refreshed from this device" }) { Icon(Icons.Default.Refresh, "Refresh") }
                }
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }) { Text("Portal: $role  ▾") }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        roles.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { role = option; expanded = false; tab = Tab.Home }) }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                listOf(Tab.Home, Tab.Classes, Tab.Work, Tab.Library, Tab.Mbithi).forEach { item ->
                    NavigationBarItem(selected = tab == item, onClick = { tab = item }, icon = { Icon(when(item) { Tab.Home -> Icons.Default.Home; Tab.Classes -> Icons.Default.School; Tab.Work -> Icons.Default.Assignment; Tab.Library -> Icons.Default.MenuBook; else -> Icons.Default.Chat }, item.label) }, label = { Text(item.label, maxLines = 1) })
                }
            }
        },
        floatingActionButton = {
            if (tab == Tab.Home) FloatingActionButton(onClick = { tab = Tab.Meetings }) { Icon(Icons.Default.VideoCall, "Meetings") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(status, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            when (tab) {
                Tab.Home -> HomeScreen(role, assignments.size, submissions.size, users.size, meetings.size, { tab = Tab.Reports }, { tab = Tab.Work }, { tab = Tab.Library })
                Tab.Classes -> ClassesScreen(role, users, dao, refresh)
                Tab.Work -> WorkScreen(role, assignments, submissions, dao, refresh)
                Tab.Library -> LibraryScreen(role, resources, dao, refresh)
                Tab.Mbithi -> MbithiScreen()
                Tab.Meetings -> MeetingsScreen(role, meetings, dao, refresh)
                Tab.Reports -> ReportsScreen(assignments, submissions, resources, users)
            }
        }
    }
}

@Composable
private fun HomeScreen(role: String, assignmentCount: Int, submissionCount: Int, userCount: Int, meetingCount: Int, reports: () -> Unit, work: () -> Unit, library: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Welcome to your $role portal", style = MaterialTheme.typography.headlineMedium); Text("One connected space for teaching, learning and school communication.") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MetricCard("Assignments", assignmentCount.toString(), Modifier.weight(1f)); MetricCard("Submissions", submissionCount.toString(), Modifier.weight(1f)) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MetricCard("Accounts", userCount.toString(), Modifier.weight(1f)); MetricCard("Meetings", meetingCount.toString(), Modifier.weight(1f)) } }
        item { FeatureCard("Academic library", "CBC Grades 4–9 and 8-4-4 resources, organised by grade and subject.", library) }
        item { FeatureCard("Assignments & marking", "Issue work, receive learner responses, award marks and provide feedback.", work) }
        item { FeatureCard("Reports & analytics", "Review activity counts, submissions and available learning resources.", reports) }
        item { FeatureCard("Offline-first", "Your records are saved on this device. Cloud sync runs when a secure endpoint is configured and internet is available.") }
    }
}

@Composable private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier) { Column(Modifier.padding(14.dp)) { Text(value, style = MaterialTheme.typography.headlineMedium); Text(label, style = MaterialTheme.typography.labelMedium) } } }
@Composable private fun FeatureCard(title: String, body: String, action: (() -> Unit)? = null) { Card(onClick = { action?.invoke() }, modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(body); if (action != null) Text("Open →", color = MaterialTheme.colorScheme.primary) } } }

@Composable
private fun ClassesScreen(role: String, users: List<SchoolUser>, dao: EduDao, refresh: () -> Unit) {
    var name by remember { mutableStateOf("") }; var email by remember { mutableStateOf("") }; var selectedRole by remember { mutableStateOf("Learner") }; var grade by remember { mutableStateOf("4") }; val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text(if (role == "Administrator") "School administration" else "School community", style = MaterialTheme.typography.headlineMedium) }
        if (role == "Administrator") item {
            Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Create school account", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(name, { name = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Email address") }, modifier = Modifier.fillMaxWidth())
                var expanded by remember { mutableStateOf(false) }
                Box { OutlinedButton(onClick = { expanded = true }) { Text("Role: $selectedRole") }; DropdownMenu(expanded, { expanded = false }) { roles.drop(1).forEach { DropdownMenuItem(text = { Text(it) }, onClick = { selectedRole = it; expanded = false }) } } }
                OutlinedTextField(grade, { grade = it.filter(Char::isDigit).take(2) }, label = { Text("Grade (learners)") })
                Button(onClick = { if (name.isNotBlank() && email.contains("@")) { scope.launch { dao.saveUser(SchoolUser(userId = email.lowercase(), fullName = name, email = email, role = selectedRole, grade = grade.toIntOrNull())) ; name = ""; email = ""; refresh() } } }, enabled = name.isNotBlank() && email.contains("@")) { Text("Save account locally") }
            } }
        }
        item { Text("School accounts (${users.size})", style = MaterialTheme.typography.titleLarge) }
        items(users) { Text("${it.fullName} • ${it.role}${it.grade?.let { g -> " • Grade $g" } ?: ""}", Modifier.fillMaxWidth().padding(10.dp)) }
        if (users.isEmpty()) item { Text("No school accounts saved yet. An administrator can add local directory records here.") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkScreen(role: String, assignments: List<Assignment>, submissions: List<Submission>, dao: EduDao, refresh: () -> Unit) {
    var title by remember { mutableStateOf("") }; var subject by remember { mutableStateOf("Mathematics") }; var grade by remember { mutableStateOf("4") }; var instructions by remember { mutableStateOf("") }; var answer by remember { mutableStateOf("") }; var learner by remember { mutableStateOf("Learner") }; var selectedAssignment by remember { mutableStateOf(0L) }; var mark by remember { mutableStateOf("0") }; var feedback by remember { mutableStateOf("") }; val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Assignments & marking", style = MaterialTheme.typography.headlineMedium) }
        if (role == "Teacher" || role == "Administrator") item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Issue an assignment", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(title, { title = it }, label = { Text("Assignment title") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(grade, { grade = it.filter(Char::isDigit) }, label = { Text("Grade") })
            OutlinedTextField(instructions, { instructions = it }, label = { Text("Instructions") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Button(onClick = { if (title.isNotBlank() && instructions.isNotBlank()) scope.launch { dao.addAssignment(Assignment(title=title, subject=subject, grade=grade.toIntOrNull() ?: 4, instructions=instructions, dueAt=System.currentTimeMillis()+7*24*60*60*1000, teacher=role)); title=""; instructions=""; refresh() } }, enabled = title.isNotBlank() && instructions.isNotBlank()) { Text("Publish to local class") }
        } } }
        if (role == "Learner" || role == "Guardian") item { Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (role == "Guardian") "Submit on behalf of linked learner" else "Submit your work", style = MaterialTheme.typography.titleMedium)
            if (assignments.isNotEmpty()) { var expanded by remember { mutableStateOf(false) }; val chosen = assignments.firstOrNull { it.id == selectedAssignment } ?: assignments.first(); ExposedDropdownMenuBox(expanded, { expanded = it }) { OutlinedTextField(chosen.title, {}, readOnly = true, label = { Text("Assignment") }, modifier = Modifier.menuAnchor().fillMaxWidth()); ExposedDropdownMenu(expanded, { expanded = false }) { assignments.forEach { a -> DropdownMenuItem(text = { Text(a.title) }, onClick = { selectedAssignment = a.id; expanded = false }) } } } }
            OutlinedTextField(learner, { learner = it }, label = { Text("Learner name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(answer, { answer = it }, label = { Text("Your answer") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            Button(onClick = { if (assignments.isNotEmpty() && answer.isNotBlank()) scope.launch { dao.addSubmission(Submission(assignmentId=if (selectedAssignment == 0L) assignments.first().id else selectedAssignment, learner=learner, answer=answer)); answer=""; refresh() } }, enabled = assignments.isNotEmpty() && answer.isNotBlank()) { Text("Submit work") }
        } } }
        item { Text("Published assignments (${assignments.size})", style = MaterialTheme.typography.titleLarge) }
        items(assignments) { a -> Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text("${a.title} • Grade ${a.grade}", style = MaterialTheme.typography.titleMedium); Text("${a.subject} — ${a.instructions}") } } }
        item { Text("Learner submissions (${submissions.size})", style = MaterialTheme.typography.titleLarge) }
        items(submissions) { s -> Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { Text("${s.learner} • ${assignments.firstOrNull { it.id == s.assignmentId }?.title ?: "Assignment"}", style = MaterialTheme.typography.titleMedium); Text(s.answer); Text("Mark: ${s.score?.toString() ?: "Pending"} / 100"); if (role == "Teacher" || role == "Administrator") { OutlinedTextField(mark, { mark = it.filter(Char::isDigit).take(3) }, label = { Text("Score / 100") }); OutlinedTextField(feedback, { feedback = it }, label = { Text("Feedback") }); Button(onClick = { scope.launch { dao.markSubmission(s.id, (mark.toIntOrNull() ?: 0).coerceIn(0,100), feedback); feedback=""; refresh() } }) { Text("Save marking") } } } } }
    }
}

@Composable
private fun LibraryScreen(role: String, resources: List<LearningResource>, dao: EduDao, refresh: () -> Unit) {
    var title by remember { mutableStateOf("") }; var subject by remember { mutableStateOf("Mathematics") }; var grade by remember { mutableStateOf("4") }; var description by remember { mutableStateOf("") }; var filter by remember { mutableStateOf("All") }; val scope = rememberCoroutineScope()
    val visible = resources.filter { filter == "All" || it.grade.toString() == filter }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Academic library", style = MaterialTheme.typography.headlineMedium); Text("CBC Grades 4–9 • KICD-aligned learning areas • school resources") }
        if (role == "Teacher" || role == "Administrator") item { Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Add learning resource", style = MaterialTheme.typography.titleMedium); OutlinedTextField(title, { title = it }, label = { Text("Resource title") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }); OutlinedTextField(grade, { grade = it.filter(Char::isDigit) }, label = { Text("Grade") }); OutlinedTextField(description, { description = it }, label = { Text("Description / learning notes") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { if (title.isNotBlank()) scope.launch { dao.addResource(LearningResource(title=title, subject=subject, grade=grade.toIntOrNull() ?: 4, kind="Teacher resource", description=description)); title=""; description=""; refresh() } }) { Text("Save resource offline") } } } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("All","4","5","6","7","8","9").forEach { OutlinedButton(onClick = { filter = it }) { Text(if (it == "All") it else "G$it") } } } }
        items(visible) { r -> Card { Column(Modifier.padding(12.dp)) { Text("${r.title} • Grade ${r.grade}", style = MaterialTheme.typography.titleMedium); Text("${r.subject} • ${r.kind}"); Text(r.description) } } }
        if (visible.isEmpty()) item { Text("No resources for this selection yet. Teachers can add notes, exercises and revision resources.") }
    }
}

@Composable
private fun MbithiScreen() {
    var question by remember { mutableStateOf("") }; var answer by remember { mutableStateOf("Habari! I am Teacher Mbithi. Ask me a CBC or 8-4-4 learning question.") }; var busy by remember { mutableStateOf(false) }; val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Teacher Mbithi AI", style = MaterialTheme.typography.headlineMedium); Text("Kenyan curriculum tutor • AI when configured • offline teaching fallback")
        Card(Modifier.weight(1f).fillMaxWidth()) { Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { Text(answer) } }
        OutlinedTextField(question, { question = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Grade, subject and question") }, minLines = 2)
        Button(enabled = question.isNotBlank() && !busy, onClick = { val q = question; question = ""; busy = true; scope.launch { answer = TeacherMbithiService.askGemini(q); busy = false } }, modifier = Modifier.align(Alignment.End)) { Text(if (busy) "Thinking…" else "Ask Teacher Mbithi") }
    }
}

@Composable
private fun MeetingsScreen(role: String, meetings: List<Meeting>, dao: EduDao, refresh: () -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); var title by remember { mutableStateOf("") }; var room by remember { mutableStateOf("educonnect-class") }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Voice & video meetings", style = MaterialTheme.typography.headlineMedium); Text("Meetings open in the device browser using Jitsi Meet rooms. Internet access is required.") }
        if (role == "Teacher" || role == "Administrator") item { Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(title, { title = it }, label = { Text("Meeting title") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(room, { room = it.filter { c -> c.isLetterOrDigit() || c == '-' }.take(40) }, label = { Text("Room code") }, modifier = Modifier.fillMaxWidth()); Button(onClick = { if (title.isNotBlank() && room.isNotBlank()) scope.launch { dao.addMeeting(Meeting(title=title, roomCode=room, host=role, startsAt=System.currentTimeMillis())); title=""; refresh() } }) { Text("Schedule meeting") } } } }
        items(meetings) { m -> Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(m.title, style = MaterialTheme.typography.titleMedium); Text("Room: ${m.roomCode}"); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://meet.jit.si/${Uri.encode(m.roomCode)}"))) }) { Icon(Icons.Default.VideoCall, null); Spacer(Modifier.width(6.dp)); Text("Video") }
                    OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://meet.jit.si/${Uri.encode(m.roomCode)}#config.startWithVideoMuted=true&config.startAudioOnly=true"))) }) { Icon(Icons.Default.Call, null); Spacer(Modifier.width(6.dp)); Text("Voice") }
                } } } }
        if (meetings.isEmpty()) item { Text("No meetings scheduled. A teacher or administrator can create a room above.") }
    }
}

@Composable
private fun ReportsScreen(assignments: List<Assignment>, submissions: List<Submission>, resources: List<LearningResource>, users: List<SchoolUser>) {
    val marked = submissions.filter { it.score != null }; val average = if (marked.isEmpty()) 0 else marked.mapNotNull { it.score }.average().toInt()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Reports & analytics", style = MaterialTheme.typography.headlineMedium); Text("Live summary of records stored on this device") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MetricCard("Assignments", assignments.size.toString(), Modifier.weight(1f)); MetricCard("Submissions", submissions.size.toString(), Modifier.weight(1f)) } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { MetricCard("Resources", resources.size.toString(), Modifier.weight(1f)); MetricCard("Accounts", users.size.toString(), Modifier.weight(1f)) } }
        item { MetricCard("Average mark", "$average%", Modifier.fillMaxWidth()) }
        item { Text("Submission status", style = MaterialTheme.typography.titleLarge) }
        item { Text("Marked: ${marked.size}   •   Awaiting marking: ${submissions.size - marked.size}") }
        item { Text("Resources by grade", style = MaterialTheme.typography.titleLarge) }
        (4..9).forEach { g -> item { Text("Grade $g: ${resources.count { it.grade == g }} resources") } }
    }
}

@Composable
private fun EduConnectTheme(content: @Composable () -> Unit) { MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF1565C0), secondary = androidx.compose.ui.graphics.Color(0xFF00897B)), content = content) }
