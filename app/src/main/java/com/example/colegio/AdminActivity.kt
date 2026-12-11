package com.example.colegio

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.colegio.data.ColegioCacheLocal
import com.example.colegio.data.ReservaRepository
import com.example.colegio.logic.ValidadorUsuario
import com.example.colegio.model.EstadoSolicitud
import com.example.colegio.model.SolicitudReserva
import com.example.colegio.ui.theme.*
import com.example.colegio.utils.RecursosNativosHelper
import com.example.colegio.viewmodel.ReservaViewModel

private enum class FiltroPanelAdmin { PENDIENTES, VIGENTES, HISTORIAL }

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

private fun extraerFechaIso(fechaTexto: String): String? {
    val limpio = fechaTexto.trim()
    if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(limpio)) return limpio
    val match = Regex("(\\d{2})/(\\d{2})/(\\d{4})").find(limpio) ?: return null
    val (dia, mes, anio) = match.destructured
    return "$anio-$mes-$dia"
}

private fun esFechaPasada(fechaTexto: String, hoyIso: String): Boolean {
    val iso = extraerFechaIso(fechaTexto) ?: return false
    return iso < hoyIso
}

private fun estadoEfectivo(s: SolicitudReserva, hoyIso: String): EstadoSolicitud {
    val pasada = esFechaPasada(s.fechaReserva, hoyIso)
    return when {
        pasada && s.estado == EstadoSolicitud.APROBADA -> EstadoSolicitud.FINALIZADA
        pasada && s.estado == EstadoSolicitud.PENDIENTE -> EstadoSolicitud.RECHAZADA
        else -> s.estado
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
    val hoyIso = remember { ColegioCacheLocal.obtenerFechaHoyIso() }
    val puedeGestionarUsuarios = ValidadorUsuario.puedeGestionarUsuarios(rolUsuario)

    var filtroActivo by remember { mutableStateOf(FiltroPanelAdmin.PENDIENTES) }
    var mostrarPerfil by remember { mutableStateOf(false) }

    val pendientesLista = solicitudes
        .filter { estadoEfectivo(it, hoyIso) == EstadoSolicitud.PENDIENTE }
        .sortedBy { extraerFechaIso(it.fechaReserva) ?: "9999-99-99" }

    val vigentesLista = solicitudes
        .filter { estadoEfectivo(it, hoyIso) == EstadoSolicitud.APROBADA }
        .sortedBy { extraerFechaIso(it.fechaReserva) ?: "9999-99-99" }

    val historialLista = solicitudes
        .filter {
            val est = estadoEfectivo(it, hoyIso)
            est == EstadoSolicitud.FINALIZADA || est == EstadoSolicitud.RECHAZADA
        }
        .sortedByDescending { extraerFechaIso(it.fechaReserva) ?: "0000-00-00" }

    val listaVisible = when (filtroActivo) {
        FiltroPanelAdmin.PENDIENTES -> pendientesLista
        FiltroPanelAdmin.VIGENTES -> vigentesLista
        FiltroPanelAdmin.HISTORIAL -> historialLista
    }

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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BannerEstadoRed(onReintentar = { repo.sincronizarTodo() })
            }

            // Encabezado de rol + botón Matriz
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
                    border = BorderStroke(1.dp, BordeTarjeta),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (puedeGestionarUsuarios) "Administración Escolar" else "Coordinación UTP",
                                    color = TealOscuro,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = correoUsuario,
                                    color = TextoSecundario,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = TealFondoSuave,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, TealColegio)
                            ) {
                                Text(
                                    text = ValidadorUsuario.etiquetaRol(rolUsuario),
                                    color = TealOscuro,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val intent = Intent(ctx, VerEspaciosActivity::class.java).apply {
                                    putExtra("CORREO_USUARIO", correoUsuario)
                                    putExtra("ROL_USUARIO", rolUsuario)
                                }
                                ctx.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = TealFondoSuave,
                                contentColor = TealOscuro
                            ),
                            border = BorderStroke(1.dp, TealColegio)
                        ) {
                            Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Ver Matriz de Ocupación", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Bloque de cuentas pendientes (exclusivo de ADMIN)
            if (puedeGestionarUsuarios) {
                val pendientesUsuarios = vm.usuariosPendientes()
                if (pendientesUsuarios.isNotEmpty()) {
                    item {
                        Text(
                            text = "Cuentas por Autorizar (${pendientesUsuarios.size})",
                            color = RojoMalo,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    items(pendientesUsuarios, key = { it.correo }) { usuario ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
                            border = BorderStroke(1.dp, RojoMalo.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (usuario.nombre.isNotBlank()) {
                                            Text(
                                                text = usuario.nombre,
                                                color = TextoPrincipal,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = usuario.correo,
                                            color = TextoSecundario,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Surface(
                                        color = RojoFondo,
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Text(
                                            text = ValidadorUsuario.etiquetaRol(usuario.rol),
                                            color = RojoMalo,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            vm.aprobarUsuario(usuario.correo)
                                            Toast.makeText(ctx, "Usuario autorizado", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = VerdeBueno,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Autorizar", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            vm.rechazarUsuario(usuario.correo)
                                            Toast.makeText(ctx, "Solicitud denegada", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoMalo),
                                        border = BorderStroke(1.dp, RojoMalo),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Denegar", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tarjetas resumen / pestañas de filtro
            item {
                Text(
                    text = "Gestión de Reservas",
                    color = TextoPrincipal,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TarjetaFiltro(
                        titulo = "Pendientes",
                        cantidad = pendientesLista.size,
                        colorActivo = NaranjoPendiente,
                        seleccionado = filtroActivo == FiltroPanelAdmin.PENDIENTES,
                        onClick = { filtroActivo = FiltroPanelAdmin.PENDIENTES },
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaFiltro(
                        titulo = "Vigentes",
                        cantidad = vigentesLista.size,
                        colorActivo = VerdeBueno,
                        seleccionado = filtroActivo == FiltroPanelAdmin.VIGENTES,
                        onClick = { filtroActivo = FiltroPanelAdmin.VIGENTES },
                        modifier = Modifier.weight(1f)
                    )
                    TarjetaFiltro(
                        titulo = "Historial",
                        cantidad = historialLista.size,
                        colorActivo = TealColegio,
                        seleccionado = filtroActivo == FiltroPanelAdmin.HISTORIAL,
                        onClick = { filtroActivo = FiltroPanelAdmin.HISTORIAL },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Estado vacío limpio
            if (listaVisible.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
                        border = BorderStroke(1.dp, BordeTarjeta),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (filtroActivo) {
                                    FiltroPanelAdmin.PENDIENTES -> "Sin solicitudes pendientes"
                                    FiltroPanelAdmin.VIGENTES -> "Sin reservas vigentes"
                                    FiltroPanelAdmin.HISTORIAL -> "Historial vacío"
                                },
                                color = TealOscuro,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = when (filtroActivo) {
                                    FiltroPanelAdmin.PENDIENTES -> "Todas las solicitudes actuales ya fueron revisadas."
                                    FiltroPanelAdmin.VIGENTES -> "No hay espacios aprobados para hoy o próximos días."
                                    FiltroPanelAdmin.HISTORIAL -> "Aquí aparecerán reservas pasadas, finalizadas o rechazadas."
                                },
                                color = TextoSecundario,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Lista de tarjetas rediseñadas
            items(listaVisible, key = { it.id }) { s ->
                val estadoReal = estadoEfectivo(s, hoyIso)
                val colorEstado = when (estadoReal) {
                    EstadoSolicitud.PENDIENTE -> NaranjoPendiente
                    EstadoSolicitud.APROBADA -> VerdeBueno
                    EstadoSolicitud.RECHAZADA -> RojoMalo
                    EstadoSolicitud.FINALIZADA -> TextoSecundario
                }
                val fondoBadge = when (estadoReal) {
                    EstadoSolicitud.PENDIENTE -> NaranjoPendiente.copy(alpha = 0.14f)
                    EstadoSolicitud.APROBADA -> VerdeFondo
                    EstadoSolicitud.RECHAZADA -> RojoFondo
                    EstadoSolicitud.FINALIZADA -> BordeTarjeta.copy(alpha = 0.5f)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = FondoTarjeta),
                    border = BorderStroke(1.dp, BordeTarjeta),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                    ) {
                        // Franja lateral de color según estado
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(colorEstado)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Cabecera: espacio + pill de estado
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = s.puesto.nombre,
                                    color = TealOscuro,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = fondoBadge,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = estadoReal.name,
                                        color = colorEstado,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (s.esPrioritaria) {
                                Surface(
                                    color = RojoFondo,
                                    border = BorderStroke(1.dp, RojoMalo.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = RojoMalo,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "RESERVA PRIORITARIA",
                                            color = RojoMalo,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            // Bloque de detalles ordenados con íconos
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DateRange,
                                        contentDescription = null,
                                        tint = TealColegio,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = ColegioCacheLocal.formatearFechaVisual(s.fechaReserva, s.esPrioritaria),
                                        color = TextoPrincipal,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = TealColegio,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${s.modulo.nombreBloque} (${s.modulo.rangoTexto})",
                                        color = TextoSecundario,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = TealColegio,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${s.nombreUsuario} •${s.motivoUso}",
                                        color = TextoPrincipal,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            if (s.requiereFlexibilidad && s.motivoFlexibilidad.isNotBlank()) {
                                Surface(
                                    color = NaranjoPendiente.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Flexibilidad: ${s.motivoFlexibilidad}",
                                        color = NaranjoPendiente,
                                        fontWeight = FontWeight.Medium,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            if (s.documentoAdjunto.isNotEmpty()) {
                                Text(
                                    text = "Adjunto: ${s.documentoAdjunto}",
                                    color = TealOscuro,
                                    fontWeight = FontWeight.Medium,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            vm.obtenerFoto(s.id)?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Evidencia adjunta",
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }

                            // Botones de acción para pendientes
                            if (estadoReal == EstadoSolicitud.PENDIENTE) {
                                HorizontalDivider(color = BordeTarjeta)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            vm.aprobarSolicitud(s.id)
                                            RecursosNativosHelper.mostrarNotificacionReserva(
                                                ctx,
                                                "Reserva aprobada",
                                                "El espacio ${s.puesto.nombre} ha sido confirmado."
                                            )
                                            Toast.makeText(ctx, "Solicitud aprobada", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = VerdeBueno,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Aprobar", fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            vm.rechazarSolicitud(s.id)
                                            Toast.makeText(ctx, "Solicitud rechazada", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RojoMalo),
                                        border = BorderStroke(1.dp, RojoMalo),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rechazar", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Botón discreto para que ADMIN pueda limpiar registros antiguos del historial
                            if (puedeGestionarUsuarios && filtroActivo == FiltroPanelAdmin.HISTORIAL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            repo.eliminarSolicitud(s.id)
                                            Toast.makeText(ctx, "Registro eliminado", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = RojoMalo)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Eliminar", fontWeight = FontWeight.SemiBold)
                                    }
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

@Composable
private fun TarjetaFiltro(
    titulo: String,
    cantidad: Int,
    colorActivo: Color,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionado) colorActivo else FondoTarjeta
        ),
        border = BorderStroke(
            width = if (seleccionado) 1.5.dp else 1.dp,
            color = if (seleccionado) colorActivo else BordeTarjeta
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = cantidad.toString(),
                color = if (seleccionado) Color.White else colorActivo,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = titulo,
                color = if (seleccionado) Color.White else TextoSecundario,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}