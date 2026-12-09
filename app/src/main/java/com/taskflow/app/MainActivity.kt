package com.taskflow.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class Task(val id: Long, val title: String, val done: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TaskFlowApp() }
    }
}

@Composable
private fun TaskFlowApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("taskflow", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "ar") ?: "ar") }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var tasks by remember { mutableStateOf(loadTasks(prefs)) }
    var input by remember { mutableStateOf("") }
    var study by remember { mutableIntStateOf(prefs.getInt("study", 0)) }
    var workouts by remember { mutableIntStateOf(prefs.getInt("workouts", 0)) }
    fun save() {
        val data = JSONArray()
        tasks.forEach { data.put(JSONObject().put("id", it.id).put("title", it.title).put("done", it.done)) }
        prefs.edit().putString("tasks", data.toString()).putString("language", language)
            .putBoolean("dark", dark).putInt("study", study).putInt("workouts", workouts).apply()
    }
    val labels = mapOf(
        "ar" to listOf("مهامي اليوم", "نظّم يومك، خطوة بخطوة", "أضف مهمة جديدة...", "إضافة", "إنجاز اليوم", "وقت الدراسة", "دقيقة", "التمارين", "جلسات", "لا توجد مهام بعد. أضف أول مهمة!", "الوضع الداكن"),
        "en" to listOf("Today's tasks", "Organize your day, one step at a time", "Add a new task...", "Add", "Today's progress", "Study time", "minutes", "Workouts", "sessions", "No tasks yet. Add your first task!", "Dark mode"),
        "fr" to listOf("Tâches du jour", "Organisez votre journée, étape par étape", "Ajouter une tâche...", "Ajouter", "Progression du jour", "Temps d'étude", "minutes", "Entraînements", "séances", "Aucune tâche. Ajoutez votre première tâche !", "Mode sombre")
    )[language]!!
    val done = tasks.count { it.done }
    val progress = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
    val rtl = language == "ar"
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("TaskFlow", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(labels[1], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("ar", "en", "fr").forEach { code ->
                                FilterChip(selected = language == code, onClick = { language = code; save() }, label = { Text(code.uppercase()) })
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(SimpleDateFormat("EEEE, d MMMM", Locale(language)).format(Date()), color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(labels[4], fontWeight = FontWeight.SemiBold)
                                Text(done.toString() + "/" + tasks.size, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
                            Text((progress * 100).toInt().toString() + "%")
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(labels[0], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f),
                            placeholder = { Text(labels[2]) }, singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) { tasks = tasks + Task(System.currentTimeMillis(), input.trim(), false); input = ""; save() } }))
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(onClick = { if (input.isNotBlank()) { tasks = tasks + Task(System.currentTimeMillis(), input.trim(), false); input = ""; save() } }) {
                            Icon(Icons.Default.Add, contentDescription = labels[3])
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (tasks.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(labels[9], color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tasks, key = { it.id }) { task ->
                                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = task.done, onCheckedChange = { checked -> tasks = tasks.map { if (it.id == task.id) it.copy(done = checked) else it }; save() })
                                        Text(task.title, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { tasks = tasks.filterNot { it.id == task.id }; save() }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricCard(Modifier.weight(1f), labels[5], study.toString() + " " + labels[6]) { study += 25; save() }
                        MetricCard(Modifier.weight(1f), labels[7], workouts.toString() + " " + labels[8]) { workouts += 1; save() }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(labels[10])
                        Switch(checked = dark, onCheckedChange = { dark = it; save() })
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(modifier: Modifier, title: String, value: String, action: () -> Unit) {
    Card(onClick = action, modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

private fun loadTasks(prefs: android.content.SharedPreferences): List<Task> = try {
    val array = JSONArray(prefs.getString("tasks", "[]"))
    (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        Task(item.getLong("id"), item.getString("title"), item.getBoolean("done"))
    }
} catch (_: Exception) { emptyList() }
