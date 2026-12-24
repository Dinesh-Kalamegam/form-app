package com.example.form

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.form.model.Exercise
import com.example.form.model.ExerciseGroup
import com.example.form.model.ExerciseLibrary

const val PREFS_NAME = "form"
const val SELECTED_EXERCISE_ID = "selected_exercise_id"
const val OPEN_SETTINGS = "open_settings"
val FormForeground = Color(FOREGROUND)
val FormSecondary = Color(SECONDARY)
val FormDivider = Color(0xff292929)

fun readSelectedExercise(context: Context): Exercise {
    val id = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(SELECTED_EXERCISE_ID, null)
    return ExerciseLibrary.exercises.firstOrNull { it.id == id } ?: ExerciseLibrary.exercises.first()
}

fun saveSelectedExercise(context: Context, exercise: Exercise) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(SELECTED_EXERCISE_ID, exercise.id).apply()
}

@Composable
private fun rememberSelectedExercise(): Exercise {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var selected by remember(prefs) { mutableStateOf(readSelectedExercise(context)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SELECTED_EXERCISE_ID) selected = readSelectedExercise(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return selected
}

@OptIn(ExperimentalTextApi::class)
private val Outfit = FontFamily(
    Font(R.font.outfit_variable, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.outfit_variable, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.outfit_variable, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

@Composable
fun FormTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = FormForeground, onPrimary = Color.Black, background = Color.Black,
            onBackground = FormForeground, surface = Color.Black, onSurface = FormForeground,
            secondary = FormSecondary, outline = FormDivider,
        ),
        typography = MaterialTheme.typography.let {
            it.copy(
                bodyLarge = it.bodyLarge.copy(fontFamily = Outfit),
                bodyMedium = it.bodyMedium.copy(fontFamily = Outfit),
                titleLarge = it.titleLarge.copy(fontFamily = Outfit, fontWeight = FontWeight.SemiBold),
                titleMedium = it.titleMedium.copy(fontFamily = Outfit, fontWeight = FontWeight.SemiBold),
                labelLarge = it.labelLarge.copy(fontFamily = Outfit),
            )
        },
    ) {
        Surface(color = Color.Black, contentColor = FormForeground, content = content)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FormTheme {
                val openedFromPreview = intent.getBooleanExtra(OPEN_SETTINGS, false)
                var settingsOpen by rememberSaveable { mutableStateOf(openedFromPreview) }
                val leaveSettings = { if (openedFromPreview) finish() else settingsOpen = false }
                BackHandler(enabled = settingsOpen, onBack = leaveSettings)
                if (settingsOpen) SettingsScreen(onBack = leaveSettings)
                else HomeScreen(onSettings = { settingsOpen = true })
            }
        }
    }
}

@Composable
private fun HomeScreen(onSettings: () -> Unit) {
    val context = LocalContext.current
    val selectedExercise = rememberSelectedExercise()
    Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().padding(horizontal = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.form_wordmark), contentDescription = "FORM", modifier = Modifier.height(32.dp))
            SettingsIconButton(onClick = onSettings)
        }
        HorizontalDivider(color = FormDivider)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ExerciseGroup.entries.forEach { group ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(group.title, Modifier.padding(top = 20.dp),
                        style = MaterialTheme.typography.titleLarge, color = FormForeground)
                }
                items(ExerciseLibrary.exercises.filter { it.group == group }, key = { it.id }) { exercise ->
                    val isSelected = exercise.id == selectedExercise.id
                    Column(Modifier.fillMaxWidth().clickable {
                        saveSelectedExercise(context, exercise)
                        context.startActivity(Intent(context, ScreensaverPreviewActivity::class.java))
                    }.semantics { selected = isSelected }.padding(vertical = 12.dp)) {
                        CharacterCanvas(exercise, Modifier.fillMaxWidth().height(180.dp))
                        Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = FormForeground)
                        Text(exercise.description, style = MaterialTheme.typography.bodyMedium, color = FormSecondary)
                        if (isSelected) Text("Selected", style = MaterialTheme.typography.bodyMedium, color = FormForeground)
                    }
                }
            }
        }
        TextButton(
            onClick = {
                val intent = Intent(Settings.ACTION_DREAM_SETTINGS)
                context.startActivity(if (intent.resolveActivity(context.packageManager) != null) intent else Intent(Settings.ACTION_SETTINGS))
            },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text("Set up Android screensaver") }
    }
}

@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = rememberScreensaverSettings()
    var selected by remember { mutableStateOf(readSelectedExercise(context)) }
    var dialog by remember { mutableStateOf<String?>(null) }
    fun update(newSettings: ScreensaverSettings) = saveSettings(context, newSettings)

    Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            BackIconButton(onClick = onBack)
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }
        HorizontalDivider(color = FormDivider)
        SettingRow("Exercise", selected.name) { dialog = "Exercise" }
        ToggleRow("Shuffle every 10 minutes", settings.shuffle) { update(settings.copy(shuffle = it)) }
        ToggleRow("Show date", settings.showDate) { update(settings.copy(showDate = it)) }
        SettingRow("Orientation", settings.orientation.label) { dialog = "Orientation" }
        SettingRow("Animation", if (settings.animation) "Subtle" else "Off") { dialog = "Animation" }
        SettingRow("Screensaver brightness", if (settings.bright) "Bright" else "Dim") { dialog = "Brightness" }
    }
    val options = when (dialog) {
        "Exercise" -> ExerciseLibrary.exercises.map { it.name }
        "Orientation" -> Orientation.entries.map { it.label }
        "Animation" -> listOf("Subtle", "Off")
        "Brightness" -> listOf("Dim", "Bright")
        else -> emptyList()
    }
    if (dialog != null) AlertDialog(
        onDismissRequest = { dialog = null },
        title = { Text(dialog.orEmpty()) },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                @Composable
                fun Option(option: String) {
                    val isSelected = dialog == "Exercise" && selected.name == option
                    Row(Modifier.fillMaxWidth().clickable {
                        when (dialog) {
                            "Exercise" -> {
                                selected = ExerciseLibrary.exercises.first { it.name == option }
                                saveSelectedExercise(context, selected)
                            }
                            "Orientation" -> update(settings.copy(orientation = Orientation.entries.first { it.label == option }))
                            "Animation" -> update(settings.copy(animation = option == "Subtle"))
                            "Brightness" -> update(settings.copy(bright = option == "Bright"))
                        }
                        dialog = null
                    }.semantics { if (dialog == "Exercise") this.selected = isSelected }
                        .padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(option)
                        if (isSelected) Text("Selected", color = FormSecondary)
                    }
                }
                if (dialog == "Exercise") {
                    ExerciseGroup.entries.forEach { group ->
                        Text(group.title, Modifier.padding(top = 12.dp), color = FormSecondary,
                            style = MaterialTheme.typography.titleMedium)
                        ExerciseLibrary.exercises.filter { it.group == group }.forEach { Option(it.name) }
                    }
                } else {
                    options.forEach { Option(it) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { dialog = null }) { Text("Cancel") } },
    )
}

@Composable
fun BackIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = "Back" }) {
        Canvas(Modifier.size(24.dp)) {
            val stroke = 2.dp.toPx()
            drawLine(FormForeground, Offset(size.width * .65f, size.height * .15f), Offset(size.width * .3f, size.height * .5f), stroke)
            drawLine(FormForeground, Offset(size.width * .3f, size.height * .5f), Offset(size.width * .65f, size.height * .85f), stroke)
        }
    }
}

@Composable
fun SettingsIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = "Settings" }) {
        Canvas(Modifier.size(24.dp)) {
            val stroke = 2.dp.toPx()
            val r = size.width * .13f
            val y1 = size.height * .32f
            val y2 = size.height * .68f
            drawLine(FormForeground, Offset(0f, y1), Offset(size.width, y1), stroke)
            drawLine(FormForeground, Offset(0f, y2), Offset(size.width, y2), stroke)
            drawCircle(Color.Black, r + stroke, Offset(size.width * .35f, y1))
            drawCircle(FormForeground, r, Offset(size.width * .35f, y1), style = Stroke(stroke))
            drawCircle(Color.Black, r + stroke, Offset(size.width * .68f, y2))
            drawCircle(FormForeground, r, Offset(size.width * .68f, y2), style = Stroke(stroke))
        }
    }
}

@Composable
private fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, color = FormSecondary, style = MaterialTheme.typography.bodyMedium)
    }
    HorizontalDivider(color = FormDivider)
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
    HorizontalDivider(color = FormDivider)
}
