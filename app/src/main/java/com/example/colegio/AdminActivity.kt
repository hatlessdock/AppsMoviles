package com.example.colegio

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.colegio.data.ColegioCacheLocal
import com.example.colegio.data.ReservaRepository
import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.model.EstadoSolicitud
import com.example.colegio.ui.theme.*
import com.example.colegio.utils.RecursosNativosHelper
import com.example.colegio.viewmodel.ReservaViewModel

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val correoUsuario = intent.getStringExtra("CORREO_USUARIO") ?: "admin@colegio.cl"
        val rolUsuario = intent.getStringExtra("ROL_USUARIO") ?: ValidadorUsuario.ROL_ADMIN
        val repo = ReservaRepository(applicationContext)
        val vm = ReservaViewModel(repo)
        setContent {
            ColegioTheme {
                PantallaAdmin(vm, repo, correoUsuario, rolUsuario)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAdmin(
    vm: ReservaViewModel,
    repo: ReservaRepository,
    correoUsuario: String,
    rolUsuario: String
) {
    val ctx = LocalContext.current
    val solicitudes = vm.obtenerSolicitudes()
    val puedeGestionarUsuarios = ValidadorUsuario.puedeGestionarUsuarios(rolUsuario)
    var mostrarPerfil by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = FondoApp,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (puedeGestionarUsuarios) "Panel Admin" else "Panel UTP",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    TextButton(onClick = { (ctx as? Activity)?.finish() }) {
                        Text("Salir", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    TextButton(onClick = { mostrarPerfil = true }) {
                        Text("Perfil", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TealColegio,
                    titleContentColor = Color.White
                )
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = TealFondoSuave),
                    border = BorderStroke(1.dp, TealColegio),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (puedeGestionarUsuarios) {
                            "🛡️ Rol: Administrador ($correoUsuario) — Autorización de cuentas y gestión de reservas."
                        } else {
                            "📋 Rol: Jefe UTP ($correoUsuario) — Gestión y validación pedagógica de reservas."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TealOscuro,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(ctx, VerEspaciosActivity::class.java).apply {
                            putExtra("CORREO_USUARIO", correoUsuario)
                            putExtra("ROL_USUARIO", rolUsuario)
                        }
                        ctx.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = FondoTarjeta,
                        contentColor = TealColegio
                    ),
                    border = BorderStroke(1.5.dp, TealColegio)
                ) {
                    Text("Ver Matriz de Ocupación", fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = BordeTarjeta)
            }

            // Bloque exclusivo para el rol ADMIN (UTP no puede aprobar ni denegar usuarios)
            if (puedeGestionarUsuarios) {
                val pendientes = vm.usuariosPendientes()
                if (pendientes.isNotEmpty()) {
                    item {
                        Text(
                            text = "⚠️ Usuarios por Aprobar (${pendientes.size})",
                            color = RojoMalo,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(pendientes, key = { it.correo }) { usuario ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
                            border = BorderStroke(1.5.dp, RojoMalo),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (usuario.nombre.isNotBlank()) {
                                    Text(
                                        text = usuario.nombre,
                                        color = TealOscuro,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = usuario.correo,
                                    color = TextoPrincipal,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Rol solicitado: ${ValidadorUsuario.etiquetaRol(usuario.rol)}",
                                    color = TextoSecundario,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            vm.aprobarUsuario(usuario.correo)
                                            Toast.makeText(ctx, "Usuario autorizado", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = VerdeBueno,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Autorizar", fontWeight = FontWeight.Bold)
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    Button(
                                        onClick = {
                                            vm.rechazarUsuario(usuario.correo)
                                            Toast.makeText(ctx, "Solicitud denegada", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RojoMalo,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Denegar", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    item { HorizontalDivider(Modifier.padding(vertical = 8.dp), color = BordeTarjeta) }
                }
            }

            item {
                Text(
                    text = "Solicitudes de Instalaciones",
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (solicitudes.isEmpty()) {
                item {
                    Text(
                        text = "No hay solicitudes registradas por el momento.",
                        color = TextoSecundario,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            items(solicitudes, key = { it.id }) { s ->
                val colorFondo by animateColorAsState(
                    targetValue = when (s.estado) {
                        EstadoSolicitud.PENDIENTE -> FondoTarjeta
                        EstadoSolicitud.APROBADA -> VerdeFondo
                        EstadoSolicitud.RECHAZADA -> RojoFondo
                        EstadoSolicitud.FINALIZADA -> FondoTarjeta
                    },
                    label = "animColor"
                )
                val colorBorde = when (s.estado) {
                    EstadoSolicitud.PENDIENTE -> NaranjoPendiente
                    EstadoSolicitud.APROBADA -> VerdeBueno
                    EstadoSolicitud.RECHAZADA -> RojoMalo
                    EstadoSolicitud.FINALIZADA -> BordeTarjeta
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = colorFondo),
                    border = BorderStroke(1.5.dp, colorBorde),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${s.puesto.nombre} - ${s.modulo.rangoTexto}",
                            color = TextoPrincipal,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("Profesor: ${s.nombreUsuario} | Actividad: ${s.motivoUso}", color = TextoPrincipal)
                        Text(
                            text = "📅 Fecha: ${ColegioCacheLocal.formatearFechaVisual(s.fechaReserva, s.esPrioritaria)}",
                            color = TextoSecundario,
                            fontWeight = FontWeight.Medium
                        )

                        if (s.esPrioritaria) {
                            Surface(
                                color = RojoFondo,
                                border = BorderStroke(1.dp, RojoMalo),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "🚨 RESERVA PRIORITARIA",
                                    color = RojoMalo,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (s.documentoAdjunto.isNotEmpty()) {
                            Text("📄 Documento: ${s.documentoAdjunto}", color = TealOscuro, fontWeight = FontWeight.Medium)
                        }

                        if (s.requiereFlexibilidad) {
                            Text("⚠️ Flexibilidad: ${s.motivoFlexibilidad}", color = NaranjoPendiente, fontWeight = FontWeight.SemiBold)
                        }

                        vm.obtenerFoto(s.id)?.let {
                            Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.size(100.dp))
                        }

                        Spacer(Modifier.height(4.dp))
                        Surface(
                            color = when (s.estado) {
                                EstadoSolicitud.APROBADA -> VerdeBueno
                                EstadoSolicitud.RECHAZADA -> RojoMalo
                                EstadoSolicitud.PENDIENTE -> NaranjoPendiente
                                EstadoSolicitud.FINALIZADA -> TextoSecundario
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Estado: ${s.estado}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (s.estado == EstadoSolicitud.PENDIENTE) {
                            Row(Modifier.padding(top = 10.dp)) {
                                Button(
                                    onClick = {
                                        vm.aprobarSolicitud(s.id)
                                        RecursosNativosHelper.mostrarNotificacionReserva(
                                            ctx,
                                            "Reserva aprobada",
                                            "El espacio ha sido confirmado y bloqueado."
                                        )
                                        Toast.makeText(ctx, "Solicitud aprobada", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VerdeBueno,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Aprobar", fontWeight = FontWeight.Bold)
                                }

                                Spacer(Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        vm.rechazarSolicitud(s.id)
                                        Toast.makeText(ctx, "Solicitud rechazada", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RojoMalo,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Rechazar", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarPerfil) {
        DialogoPerfil(
            correoUsuario = correoUsuario,
            repo = repo,
            onDismiss = { mostrarPerfil = false },
            onPerfilActualizado = {
                mostrarPerfil = false
                Toast.makeText(ctx, "Perfil actualizado", Toast.LENGTH_SHORT).show()
            }
        )
    }
}