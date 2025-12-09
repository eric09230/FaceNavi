package com.example.facenavi.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.ui.theme.TechTheme

@Composable
fun ActionButton(
    text: String,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isPrimary) TechTheme.AccentBlue else TechTheme.SurfaceCard
        )
    ) {
        Text(
            text = text,
            color = if (isPrimary) Color.White else TechTheme.AccentBlue,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
