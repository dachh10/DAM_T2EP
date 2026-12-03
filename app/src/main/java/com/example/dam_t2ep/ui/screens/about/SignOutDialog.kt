package com.example.dam_t2ep.ui.screens.about

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R

/**
 * Sign-out confirmation.
 *
 * The wording is the artboard's own, and the statement requires it: "¿Deseas cerrar
 * sesión?" with [Cancelar] [Cerrar sesión].
 *
 * The two actions are not decorative. "Cancelar" and the scrim both dismiss the
 * dialog without closing the session, so confirming is the only way out of it.
 *
 * In a Material 3 `AlertDialog` the confirmation is the trailing action, so
 * "Cancelar" travels as the dismiss action and "Cerrar sesión" as the confirm
 * action to keep the artboard's left-to-right reading order.
 */
@Composable
fun SignOutDialog(
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        icon = {
            Icon(
                painter = painterResource(id = R.drawable.ic_logout),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "¿Deseas cerrar sesión?",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "Tendrás que iniciar sesión nuevamente para ver tus entregas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_logout),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Cerrar sesión")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(text = "Cancelar")
            }
        }
    )
}
