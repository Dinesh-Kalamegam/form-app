package com.example.customscreensavers

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.customscreensavers.model.Exercise
import com.example.customscreensavers.model.ExerciseLibrary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CustomScreensaversTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black,
                ) {
                    ScreensaverScreen()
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
fun ScreensaverScreen() {
    var selectedExercise by remember { mutableStateOf(ExerciseLibrary.exercises.first()) }
    var clockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            clockMillis = System.currentTimeMillis()
        }
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                CharacterCanvas(
                    exercise = selectedExercise,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
                ClockPanel(
                    clockMillis = clockMillis,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                CharacterCanvas(
                    exercise = selectedExercise,
                    modifier = Modifier.weight(1.12f).fillMaxSize(),
                )
                ClockPanel(
                    clockMillis = clockMillis,
                    modifier = Modifier.weight(0.88f).fillMaxSize(),
                )
            }
        }

        ExerciseSelector(
            selected = selectedExercise,
            onSelected = { selectedExercise = it },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
        )
    }
}

@Composable
private fun ClockPanel(clockMillis: Long, modifier: Modifier = Modifier) {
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
