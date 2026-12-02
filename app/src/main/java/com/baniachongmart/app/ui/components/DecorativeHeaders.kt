package com.baniachongmart.app.ui.components

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.baniachongmart.app.R

/**
 * Rich dark-green curved header with leaf artwork matching the reference Cart & Account headers.
 */
@Composable
fun GreenCurvedHeader(
    title: String,
    modifier: Modifier = Modifier,
    extraBottomSpace: Dp = 26.dp
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(Unit) {
            val window = (view.context as? Activity)?.window
            val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            val originalLightStatusBars = insetsController?.isAppearanceLightStatusBars ?: false
            insetsController?.isAppearanceLightStatusBars = false
            onDispose {
                insetsController?.isAppearanceLightStatusBars = originalLightStatusBars
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        // Dark green curved backdrop
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
        ) {
            val w = size.width
            val h = size.height
            val curveHeight = 28.dp.toPx()

            val greenPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h - curveHeight * 0.45f)
                cubicTo(
                    w * 0.72f, h - curveHeight * 1.45f,
                    w * 0.28f, h + curveHeight * 0.35f,
                    0f, h - curveHeight * 0.55f
                )
                close()
            }
            drawPath(
                path = greenPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF075D2F),
                        Color(0xFF0B6E3A),
                        Color(0xFF0E7A40)
                    )
                )
            )
        }

        // Top-right green leaf cluster
        Image(
            painter = painterResource(id = R.drawable.bg_curved_header_leaves),
            contentDescription = null,
            contentScale = ContentScale.FillHeight,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .height(118.dp)
        )

        // Subtle left leaf peek matching mockup
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 2.dp)
                .size(width = 48.dp, height = 38.dp)
        ) {
            val leaf = Path().apply {
                moveTo(0f, size.height * 0.2f)
                cubicTo(
                    size.width * 0.55f, size.height * 0.25f,
                    size.width * 0.85f, size.height * 0.55f,
                    size.width * 0.95f, size.height * 0.95f
                )
                cubicTo(
                    size.width * 0.45f, size.height * 0.92f,
                    size.width * 0.12f, size.height * 0.65f,
                    0f, size.height * 0.35f
                )
                close()
            }
            drawPath(leaf, color = Color(0xFF4ADE80).copy(alpha = 0.45f))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = extraBottomSpace)
        ) {
            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.2).sp
            )
        }
    }
}

/**
 * Translucent bottom mint waves & corner leaf artwork matching the reference screens above Bottom Nav.
 */
@Composable
fun BottomMintWaveBackdrop(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
    ) {
        val w = size.width
        val h = size.height

        // Soft back mint wave
        val backWave = Path().apply {
            moveTo(0f, h * 0.55f)
            cubicTo(
                w * 0.22f, h * 0.15f,
                w * 0.52f, h * 0.78f,
                w, h * 0.32f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backWave, color = Color(0xFFDDF3E5).copy(alpha = 0.7f))

        // Foreground pale mint wave
        val frontWave = Path().apply {
            moveTo(0f, h * 0.75f)
            cubicTo(
                w * 0.35f, h * 0.42f,
                w * 0.72f, h * 0.92f,
                w, h * 0.52f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontWave, color = Color(0xFFEAF7EE).copy(alpha = 0.9f))

        // Left decorative leaf pair
        val leftLeaf1 = Path().apply {
            moveTo(0f, h * 0.30f)
            cubicTo(w * 0.08f, h * 0.42f, w * 0.12f, h * 0.68f, w * 0.07f, h * 0.95f)
            cubicTo(w * 0.01f, h * 0.75f, 0f, h * 0.52f, 0f, h * 0.30f)
            close()
        }
        drawPath(leftLeaf1, color = Color(0xFF84CC16).copy(alpha = 0.62f))

        val leftLeaf2 = Path().apply {
            moveTo(w * 0.04f, h * 0.96f)
            cubicTo(w * 0.09f, h * 0.68f, w * 0.16f, h * 0.58f, w * 0.19f, h * 0.76f)
            cubicTo(w * 0.15f, h * 0.90f, w * 0.09f, h * 0.96f, w * 0.04f, h * 0.96f)
            close()
        }
        drawPath(leftLeaf2, color = Color(0xFF4ADE80).copy(alpha = 0.58f))

        // Right decorative leaf pair
        val rightLeaf1 = Path().apply {
            moveTo(w, h * 0.25f)
            cubicTo(w * 0.90f, h * 0.36f, w * 0.87f, h * 0.65f, w * 0.92f, h * 0.95f)
            cubicTo(w * 0.98f, h * 0.78f, w, h * 0.50f, w, h * 0.25f)
            close()
        }
        drawPath(rightLeaf1, color = Color(0xFF22C55E).copy(alpha = 0.55f))

        val rightLeaf2 = Path().apply {
            moveTo(w * 0.94f, h * 0.96f)
            cubicTo(w * 0.89f, h * 0.66f, w * 0.82f, h * 0.56f, w * 0.79f, h * 0.74f)
            cubicTo(w * 0.84f, h * 0.90f, w * 0.89f, h * 0.96f, w * 0.94f, h * 0.96f)
            close()
        }
        drawPath(rightLeaf2, color = Color(0xFF84CC16).copy(alpha = 0.65f))
    }
}
