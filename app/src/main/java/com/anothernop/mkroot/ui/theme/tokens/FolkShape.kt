package com.anothernop.mkroot.ui.theme.tokens

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object FolkShape {

    val Corner12: CornerBasedShape = ContinuousCornerShape(12.dp)


    val Corner16: CornerBasedShape = ContinuousCornerShape(16.dp)


    val Corner20: CornerBasedShape = ContinuousCornerShape(20.dp)


    val Corner24: CornerBasedShape = ContinuousCornerShape(24.dp)


    val Corner28: CornerBasedShape = ContinuousCornerShape(28.dp)


    val Dialog: CornerBasedShape = ContinuousCornerShape(30.dp)


    val CornerFull: RoundedCornerShape = RoundedCornerShape(50)


    val materialShapes: Shapes = Shapes(
        extraSmall = Corner12,
        small = Corner16,
        medium = Corner20,
        large = Corner24,
        extraLarge = Corner28,
    )
}
