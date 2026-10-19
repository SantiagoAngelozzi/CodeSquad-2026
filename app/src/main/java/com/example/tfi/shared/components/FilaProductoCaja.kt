package com.example.tfi.shared.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tfi.core.theme.BeigeTostado
import com.example.tfi.core.theme.MarronOscuro
import com.example.tfi.core.theme.SuperficieCartaOscura
import com.example.tfi.core.theme.TextoSecundario

@Composable
fun FilaProductoCaja(
    nombre: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    detalle: String? = null,
    valor: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SuperficieCartaOscura.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, BeigeTostado.copy(alpha = 0.8f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nombre,
                    color = MarronOscuro,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
                if (detalle != null) {
                    Text(
                        text = detalle,
                        color = TextoSecundario,
                        fontSize = 12.sp
                    )
                }
            }
            if (valor != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = valor,
                    color = MarronOscuro,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
