package app.anchor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Prominent disclosure shown before sending the person to Accessibility settings, as Google Play requires
 * for apps that use the AccessibilityService API but are not accessibility tools.
 */
@Composable
fun AccessibilityDisclosure(onDecline: () -> Unit, onAgree: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = Palette.card,
        title = { Text("ANCHOR uses Accessibility", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "To block Reels, Shorts and similar feeds, ANCHOR needs Android's Accessibility service permission. " +
                        "ANCHOR is not an accessibility tool; it uses this permission only for blocking.",
                    color = Palette.text,
                )
                Point(Icons.Rounded.Visibility, "What it reads", "The on-screen layout and, in browsers, the address bar, only inside YouTube, Instagram, Facebook, Snapchat, TikTok, Moj, Josh, ShareChat, MX TakaTak, Chingari and your web browsers.")
                Point(Icons.Rounded.Block, "What it does", "When a short-video feed appears, it presses Back or Home for you. Nothing else.")
                Point(Icons.Rounded.VisibilityOff, "What it never reads", "Other apps, your messages, passwords or payments. It never types or taps inside other apps.")
                Point(Icons.Rounded.CloudOff, "Where data goes", "Nowhere. ANCHOR has no internet permission. It only keeps a count of blocks on your phone.")
                Text("You can turn this off any time in Settings › Accessibility.", color = Palette.muted, fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = onAgree) { Text("Agree and continue") } },
        dismissButton = { TextButton(onClick = onDecline) { Text("No thanks") } },
    )
}

@Composable
private fun Point(icon: ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = Palette.mint, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = Palette.text, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Spacer(Modifier.height(2.dp))
            Text(body, color = Palette.muted, fontSize = 13.sp)
        }
    }
}
