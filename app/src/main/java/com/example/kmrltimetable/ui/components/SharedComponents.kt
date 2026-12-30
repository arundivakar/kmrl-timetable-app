package com.example.kmrltimetable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kmrltimetable.data.model.MetroPlatform
import com.example.kmrltimetable.ui.theme.*

@Composable
fun EmptyState(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.5f).padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(80.dp).background(KmrlTeal.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Train, contentDescription = null, tint = KmrlTeal, modifier = Modifier.size(40.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(4.dp))
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Source and destination of the selected route. Both names get equal width, so long names wrap instead of colliding. */
@Composable
fun RouteEndpoints(fromName: String, toName: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RouteEndpoint("Source", fromName, Alignment.Start, TextAlign.Start, Modifier.weight(1f))
        Box(
            modifier = Modifier.padding(horizontal = 12.dp).size(32.dp).background(KmrlTeal, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "to", tint = Color.White, modifier = Modifier.size(18.dp))
        }
        RouteEndpoint("Destination", toName, Alignment.End, TextAlign.End, Modifier.weight(1f))
    }
}

@Composable
private fun RouteEndpoint(label: String, name: String, alignment: Alignment.Horizontal, textAlign: TextAlign, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            name.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = KmrlTeal,
            fontWeight = FontWeight.Bold,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Platform indicator: teal for PF 01 (DOWN), lime for PF 02 (UP). */
@Composable
fun PlatformBadge(platform: MetroPlatform, modifier: Modifier = Modifier) {
    val accent = if (platform == MetroPlatform.PF_01) KmrlTeal else MaterialTheme.colorScheme.limeAccent
    Surface(modifier = modifier, shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.14f)) {
        Text(
            platform.label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            fontSize = 11.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}
