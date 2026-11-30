package com.jeysi.pulse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yourpackage.pulse.ui.theme.PulsePink
import com.yourpackage.pulse.ui.theme.SurfaceWhite

@Composable
fun EmptyStateVectorIllustration(
    modifier: Modifier = Modifier,
    primaryColor: Color = PulsePink
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val center = Offset(width / 2f, height / 2f)

        // Outer soft concentric background ring
        drawCircle(
            color = primaryColor.copy(alpha = 0.12f),
            radius = size.minDimension * 0.45f
        )

        // Middle accent ring
        drawCircle(
            color = primaryColor.copy(alpha = 0.35f),
            radius = size.minDimension * 0.35f,
            style = Stroke(width = 3.dp.toPx())
        )

        // Inner orbital ring
        drawArc(
            color = primaryColor.copy(alpha = 0.6f),
            startAngle = -30f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = Offset(center.x - size.minDimension * 0.28f, center.y - size.minDimension * 0.28f),
            size = Size(size.minDimension * 0.56f, size.minDimension * 0.56f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Center Droplet Path
        val dropWidth = size.minDimension * 0.28f
        val dropHeight = size.minDimension * 0.38f
        val dropCenterY = center.y + dropHeight * 0.05f

        val dropPath = Path().apply {
            moveTo(center.x, dropCenterY - dropHeight / 2f)
            cubicTo(
                center.x + dropWidth * 0.65f, dropCenterY - dropHeight * 0.1f,
                center.x + dropWidth * 0.65f, dropCenterY + dropHeight * 0.45f,
                center.x, dropCenterY + dropHeight * 0.48f
            )
            cubicTo(
                center.x - dropWidth * 0.65f, dropCenterY + dropHeight * 0.45f,
                center.x - dropWidth * 0.65f, dropCenterY - dropHeight * 0.1f,
                center.x, dropCenterY - dropHeight / 2f
            )
            close()
        }

        drawPath(
            path = dropPath,
            color = primaryColor,
            style = Stroke(width = 3.5.dp.toPx())
        )

        drawCircle(
            color = primaryColor.copy(alpha = 0.8f),
            radius = 4.dp.toPx(),
            center = Offset(center.x, dropCenterY + dropHeight * 0.1f)
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    buttonText: String? = null,
    onButtonClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateVectorIllustration(
            modifier = Modifier.size(130.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        if (!buttonText.isNullOrBlank() && onButtonClick != null) {
            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onButtonClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PulsePink,
                    contentColor = SurfaceWhite
                )
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}
