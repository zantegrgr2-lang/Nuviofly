package casa.nuviofy.tv.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.ClockFormat
import casa.nuviofy.tv.ui.theme.JetBrainsMonoFamily
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalClockFormat = staticCompositionLocalOf { ClockFormat.AUTO }

fun clockPatternFor(format: ClockFormat, isSystem24Hour: Boolean, compact: Boolean): String = when (format) {
    ClockFormat.AUTO -> if (isSystem24Hour) "HH:mm" else if (compact) "h:mm" else "h:mm a"
    ClockFormat.HOUR_24 -> "HH:mm"
    ClockFormat.HOUR_12 -> if (compact) "h:mm" else "h:mm a"
    ClockFormat.HOUR_24_SECONDS -> if (compact) "HH:mm" else "HH:mm:ss"
    ClockFormat.HOUR_12_SECONDS -> if (compact) "h:mm" else "h:mm:ss a"
}

@Composable
fun OnScreenClockPill(
    modifier: Modifier = Modifier,
    clockFormat: ClockFormat = LocalClockFormat.current,
    compact: Boolean = false,
    subtle: Boolean = false,
    showIcon: Boolean = true
) {
    val context = LocalContext.current
    val isSystem24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val pattern = remember(clockFormat, isSystem24Hour, compact) {
        clockPatternFor(clockFormat, isSystem24Hour, compact)
    }

    var timeText by remember(pattern) {
        mutableStateOf(SimpleDateFormat(pattern, Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(pattern, clockFormat, compact) {
        val formatter = SimpleDateFormat(pattern, Locale.getDefault())
        val stepMs = if (clockFormat.includeSeconds && !compact) 1_000L else 60_000L
        while (true) {
            timeText = formatter.format(Date())
            val millisIntoStep = System.currentTimeMillis() % stepMs
            delay((stepMs - millisIntoStep) + 35L)
        }
    }

    Surface(
        modifier = modifier
            .then(if (compact) Modifier else Modifier.heightIn(min = 36.dp))
            .testTag("on_screen_clock_pill"),
        shape = CircleShape,
        color = ObsidianSurface.copy(alpha = if (subtle) 0.56f else 0.80f),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (subtle) {
                ObsidianOutlineSubtle.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 6.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showIcon && !compact) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TextPrimary.copy(alpha = if (subtle) 0.88f else 1f),
                maxLines = 1
            )
        }
    }
}
