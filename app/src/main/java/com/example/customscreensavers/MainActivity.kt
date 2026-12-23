package com.example.customscreensavers

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.customscreensavers.model.Exercise
import com.example.customscreensavers.model.ExerciseLibrary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val PREFS_NAME = "custom_screensavers"
const val SELECTED_EXERCISE_ID = "selected_exercise_id"

fun readSelectedExercise(context: Context): Exercise {
    val id = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(SELECTED_EXERCISE_ID, null)
    return ExerciseLibrary.exercises.firstOrNull { it.id == id }
        ?: ExerciseLibrary.exercises.first()
}

fun saveSelectedExercise(context: Context, exercise: Exercise) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(SELECTED_EXERCISE_ID, exercise.id)
        .apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CustomScreensaversTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF151515),
                ) {
                    SetupScreen()
                }
            }
        }
    }
}

@Composable
fun CustomScreensaversTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color.White,
            onPrimary = Color.Black,
            surface = Color(0xFF151515),
            onSurface = Color.White,
            background = Color.Black,
            onBackground = Color.White,
        ),
        content = content,
    )
}

@Composable
private fun SetupScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedExercise by remember {
        mutableStateOf(readSelectedExercise(context))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "CUSTOM SCREENSAVERS",
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Choose the exercise shown on your phone while charging.",
            color = Color(0xFF777777),
            fontSize = 15.sp,
        )
        Spacer(modifier = Modifier.height(28.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ExerciseLibrary.exercises, key = { it.id }) { exercise ->
                FilterChip(
                    selected = selectedExercise.id == exercise.id,
                    onClick = {
                        selectedExercise = exercise
                        saveSelectedExercise(context, exercise)
                    },
                    label = { Text(exercise.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color(0xFF151515),
                        labelColor = Color(0xFF777777),
                        selectedContainerColor = Color.White,
                        selectedLabelColor = Color.Black,
                    ),
                    border = null,
                    shape = RoundedCornerShape(50),
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = {
                context.startActivity(Intent(context, ScreensaverPreviewActivity::class.java))
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black,
            ),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Preview screensaver", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                val settingsIntent = Intent(Settings.ACTION_DREAM_SETTINGS)
                if (settingsIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(settingsIntent)
                } else {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White,
            ),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Open Screensaver settings", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ScreensaverContent(exercise: Exercise, modifier: Modifier = Modifier) {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    var clockMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            clockMillis = System.currentTimeMillis()
        }
    }

    androidx.compose.foundation.layout.Box(modifier = modifier.background(Color.Black)) {
        if (isLandscape) {
            androidx.compose.foundation.layout.Row(modifier = Modifier.fillMaxSize()) {
                CharacterCanvas(exercise, Modifier.weight(1f).fillMaxSize())
                ClockPanel(clockMillis, Modifier.weight(1f).fillMaxSize())
            }
        } else {
            androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                CharacterCanvas(exercise, Modifier.weight(1.12f).fillMaxSize())
                ClockPanel(clockMillis, Modifier.weight(0.88f).fillMaxSize())
            }
        }
    }
}

@Composable
fun ClockPanel(clockMillis: Long, modifier: Modifier = Modifier) {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = clockMillis
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()) }
    val time = timeFormat.format(calendar.time)
    val date = dateFormat.format(calendar.time)
    val parts = time.split(":")

    Column(
        modifier = modifier.padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = parts[0],
            color = Color.White,
            fontSize = 118.sp,
            lineHeight = 104.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = parts[1],
            color = Color.White,
            fontSize = 118.sp,
            lineHeight = 104.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = date.uppercase(Locale.getDefault()),
            color = Color(0xFF777777),
            fontSize = 17.sp,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ExerciseSelector(
    selected: Exercise,
    onSelected: (Exercise) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        items(ExerciseLibrary.exercises, key = { it.id }) { exercise ->
            FilterChip(
                selected = selected.id == exercise.id,
                onClick = { onSelected(exercise) },
                label = {
                    Text(
                        text = exercise.name,
                        fontSize = 12.sp,
                        fontWeight = if (selected.id == exercise.id) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color(0xFF151515),
                    labelColor = Color(0xFF777777),
                    selectedContainerColor = Color.White,
                    selectedLabelColor = Color.Black,
                ),
                border = null,
                shape = RoundedCornerShape(50),
            )
        }
    }
}
