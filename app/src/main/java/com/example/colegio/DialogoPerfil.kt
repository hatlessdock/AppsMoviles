package com.example.colegio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.colegio.data.ReservaRepository
import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.ui.theme.*

@Composable
fun DialogoPerfil(
    correoUsuario: String,
    repo: ReservaRepository,
    onDismiss: () -> Unit,
    onPerfilActualizado: (String) -> Unit
) {
    val usuarioActual = remember(correoUsuario) { repo.obtenerUsuario(correoUsuario) }
    var nombre by remember { mutableStateOf(usuarioActual?.nombre.orEmpty()) }
    var nuevaContrasena by remember { mutableStateOf("") }
    var confirmarContrasena by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf<String?>(null) }

    val errorNombre = if (nombre.isNotEmpty()) ValidadorUsuario.validarNombrePerfil(nombre) else null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FondoTarjeta,
        title = {
            Text(
                text = "Modificar Perfil",
                color = TealOscuro,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = TealFondoSuave,
                    border = BorderStroke(1.dp, TealColegio),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = correoUsuario,
                            color = TealOscuro,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Rol: ${ValidadorUsuario.etiquetaRol(usuarioActual?.rol.orEmpty())}",
                            color = TextoSecundario,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it; mensajeError = null },
                    label = { Text("Nombre completo") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = TealColegio) },
                    trailingIcon = {
                        if (errorNombre != null) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = RojoMalo)
                        } else if (nombre.trim().length >= 3) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VerdeBueno)
                        }
                    },
                    isError = errorNombre != null,
                    supportingText = {
                        Text(
                            text = errorNombre ?: "Mínimo 3 caracteres",
                            color = if (errorNombre != null) RojoMalo else TextoSecundario
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nuevaContrasena,
                    onValueChange = { nuevaContrasena = it; mensajeError = null },
                    label = { Text("Nueva contraseña (opcional)") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TealColegio) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (nuevaContrasena.isNotBlank()) {
                    OutlinedTextField(
                        value = confirmarContrasena,
                        onValueChange = { confirmarContrasena = it; mensajeError = null },
                        label = { Text("Confirmar nueva contraseña") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TealColegio) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (mensajeError != null) {
                    Surface(
                        color = RojoFondo,
                        border = BorderStroke(1.dp, RojoMalo),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mensajeError!!,
                            color = RojoMalo,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val errNom = ValidadorUsuario.validarNombrePerfil(nombre)
                    if (errNom != null) {
                        mensajeError = errNom
                        return@Button
                    }
                    if (nuevaContrasena.isNotBlank()) {
                        val errPass = ValidadorUsuario.validarConfirmacionContrasena(
                            nuevaContrasena,
                            confirmarContrasena
                        )
                        if (errPass != null) {
                            mensajeError = errPass
                            return@Button
                        }
                    }

                    val res = repo.actualizarPerfil(
                        correo = correoUsuario,
                        nuevoNombre = nombre.trim(),
                        nuevaPass = nuevaContrasena.ifBlank { null }
                    )
                    if (res == "OK") {
                        onPerfilActualizado(nombre.trim())
                    } else {
                        mensajeError = res
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealColegio,
                    contentColor = Color.White
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextoSecundario, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}