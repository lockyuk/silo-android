package org.siloserver.silo.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Silo Ops Portal shapes: single top-right 45° cut corner on buttons/panels,
// smooth 10dp rounded corners reserved for artwork cards (SiloOpsCardShape).
val PillShape = SiloOpsButtonShape

val SiloShapes = Shapes(
    extraSmall = SiloOpsCompactShape,
    small = SiloOpsCompactShape,
    medium = SiloOpsButtonShape,
    large = SiloOpsPanelShape,
    extraLarge = SiloOpsPanelShape,
)
