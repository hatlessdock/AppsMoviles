package com.example.colegio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.colegio.data.ReservaRepository
import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.model.Usuario
import com.example.colegio.ui.theme.*
import com.example.colegio.viewmodel.LoginViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vm = LoginViewModel(ReservaRepository(applicationContext))
        setContent {
            ColegioTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = FondoApp
                ) {
                    PantallaLogin(vm, onLogin = { usuario ->
                        vm.onPass("")
                        val destino = when (usuario.rol) {
                            ValidadorUsuario.ROL_ADMIN,
                            ValidadorUsuario.ROL_UTP -> AdminActivity::class.java
                            ValidadorUsuario.ROL_INSPECTOR -> VerEspaciosActivity::class.java
                            else -> UsuarioActivity::class.java
                        }
                        val intent = Intent(this, destino).apply {
                            putExtra("CORREO_USUARIO", usuario.correo)
                            putExtra("ROL_USUARIO", usuario.rol)
                        }
                        startActivity(intent)
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaLogin(vm: LoginViewModel, onLogin: (Usuario) -> Unit) {
    val correoValido = vm.correo.isNotBlank() && ValidadorUsuario.validarCorreo(vm.correo) == null
    val passValida = vm.contrasena.length >= 4

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_marcela_paz),
            contentDescription = "Escudo Escuela Escritora Marcela Paz",
            modifier = Modifier.size(110.dp)
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Escuela Escritora Marcela Paz",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = TealOscuro
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (vm.isRegister) "Crear nueva cuenta" else "Gestión de Espacios Escolares",
            style = MaterialTheme.typography.bodyMedium,
            color = TextoSecundario
        )

        Spacer(Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
            border = BorderStroke(1.dp, BordeTarjeta),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(visible = vm.isRegister) {
                    Column {
                        OutlinedTextField(
                            value = vm.nombre,
                            onValueChange = { vm.onNombre(it) },
                            label = { Text("Nombre completo") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = TealColegio) },
                            trailingIcon = {
                                if (vm.nombre.trim().length >= 3) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VerdeBueno)
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }

                OutlinedTextField(
                    value = vm.correo,
                    onValueChange = { vm.onCorreo(it) },
                    label = { Text("Correo institucional") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = TealColegio) },
                    trailingIcon = {
                        if (correoValido) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VerdeBueno)
                        } else if (vm.correo.isNotBlank()) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = NaranjoPendiente)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = vm.contrasena,
                    onValueChange = { vm.onPass(it) },
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = TealColegio) },
                    trailingIcon = {
                        if (passValida) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VerdeBueno)
                        }
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = vm.isRegister) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                    ) {
                        Text(
                            text = "Selecciona tu rol en la escuela:",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = vm.rol == ValidadorUsuario.ROL_DOCENTE,
                                onClick = { vm.onRol(ValidadorUsuario.ROL_DOCENTE) },
                                label = { Text("Docente") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = vm.rol == ValidadorUsuario.ROL_UTP,
                                onClick = { vm.onRol(ValidadorUsuario.ROL_UTP) },
                                label = { Text("Jefe UTP") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = vm.rol == ValidadorUsuario.ROL_INSPECTOR,
                                onClick = { vm.onRol(ValidadorUsuario.ROL_INSPECTOR) },
                                label = { Text("Inspector") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = vm.rol == ValidadorUsuario.ROL_ADMIN,
                                onClick = { vm.onRol(ValidadorUsuario.ROL_ADMIN) },
                                label = { Text("Admin") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Toda cuenta nueva requiere aprobación de un Administrador.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario
                        )
                    }
                }

                if (vm.error != null) {
                    Spacer(Modifier.height(14.dp))
                    val esExito = vm.error!!.contains("creada", ignoreCase = true) ||
                            vm.error!!.contains("éxito", ignoreCase = true) ||
                            vm.error!!.contains("registrad", ignoreCase = true)

                    Surface(
                        color = if (esExito) VerdeFondo else RojoFondo,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (esExito) VerdeBueno else RojoMalo),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = vm.error!!,
                            color = if (esExito) VerdeBueno else RojoMalo,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (vm.isRegister) vm.registrar()
                        else vm.login()?.let { onLogin(it) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealColegio,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = if (vm.isRegister) "Crear Cuenta" else "Entrar",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(6.dp))

                if (!vm.isRegister) {
                    TextButton(onClick = { vm.abrirRecuperar() }) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            color = TextoSecundario,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                TextButton(onClick = { vm.toggleMode() }) {
                    Text(
                        text = if (vm.isRegister) "¿Ya tienes cuenta? Inicia sesión"
                        else "¿No tienes cuenta? Regístrate",
                        color = TealColegio,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (vm.mostrarRecuperar) {
        AlertDialog(
            onDismissRequest = { vm.cerrarRecuperar() },
            containerColor = FondoTarjeta,
            title = {
                Text(
                    text = "Recuperar Contraseña",
                    color = TealOscuro,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ingresa tu correo registrado y define una nueva contraseña.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                    OutlinedTextField(
                        value = vm.correoRecuperar,
                        onValueChange = { vm.onCorreoRecuperar(it) },
                        label = { Text("Correo institucional") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vm.nuevaPassRecuperar,
                        onValueChange = { vm.onNuevaPassRecuperar(it) },
                        label = { Text("Nueva contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vm.confirmarPassRecuperar,
                        onValueChange = { vm.onConfirmarPassRecuperar(it) },
                        label = { Text("Confirmar contraseña") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (vm.errorRecuperar != null) {
                        Surface(
                            color = RojoFondo,
                            border = BorderStroke(1.dp, RojoMalo),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = vm.errorRecuperar!!,
                                color = RojoMalo,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.confirmarRecuperarContrasena() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealColegio,
                        contentColor = Color.White
                    )
                ) {
                    Text("Actualizar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cerrarRecuperar() }) {
                    Text("Cancelar", color = TextoSecundario)
                }
            }
        )
    }
}