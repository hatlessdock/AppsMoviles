package com.example.colegio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.colegio.data.ColegioCacheLocal
import com.example.colegio.ui.theme.NaranjoPendiente
import com.example.colegio.ui.theme.TextoPrincipal

@Composable
fun BannerEstadoRed(
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mensaje = ColegioCacheLocal.mensajeConexion
    AnimatedVisibility(visible = ColegioCacheLocal.modoOffline && mensaje != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = NaranjoPendiente.copy(alpha = 0.14f)),
            border = BorderStroke(1.dp, NaranjoPendiente),
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = NaranjoPendiente,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = mensaje.orEmpty(),
                    color = TextoPrincipal,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onReintentar,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = NaranjoPendiente,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reintentar", color = NaranjoPendiente, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}