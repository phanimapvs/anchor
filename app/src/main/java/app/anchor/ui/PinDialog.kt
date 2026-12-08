package app.anchor.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.anchor.data.PinResult
import app.anchor.security.Pin

/** Asks for the current PIN. Wrong guesses are throttled by [check], which persists the lockout. */
@Composable
fun VerifyPinDialog(reason: String, check: (String) -> PinResult, onDismiss: () -> Unit, onOk: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter PIN") },
        text = {
            Column {
                Text(reason)
                Spacer(Modifier.height(12.dp))
                PinField(pin, error) { pin = it; error = null }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (val r = check(pin)) {
                    PinResult.Ok -> onOk()
                    is PinResult.Wrong -> { pin = ""; error = "Wrong PIN. ${r.triesLeft} tries left." }
                    is PinResult.Locked -> { pin = ""; error = "Too many tries. Wait ${formatWait(r.waitMs)}." }
                }
            }) { Text("Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Picks a new PIN: enter it, then repeat it. */
@Composable
fun CreatePinDialog(onDismiss: () -> Unit, onCreated: (String) -> Unit) {
    var first by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (first == null) "Choose a PIN" else "Repeat the PIN") },
        text = {
            Column {
                Text("4 to 6 digits. You'll need it to pause blocking, switch an app off or turn ANCHOR off.")
                Spacer(Modifier.height(12.dp))
                PinField(pin, error) { pin = it; error = null }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val f = first
                when {
                    !Pin.isValid(pin) -> error = "Use 4 to 6 digits"
                    f == null -> { first = pin; pin = "" }
                    f == pin -> onCreated(pin)
                    else -> { first = null; pin = ""; error = "PINs didn't match. Start again." }
                }
            }) { Text(if (first == null) "Next" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PinField(value: String, error: String?, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 6 && v.all(Char::isDigit)) onChange(v) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
    )
}

private fun formatWait(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s < 60) "$s s" else "${(s + 59) / 60} min"
}
