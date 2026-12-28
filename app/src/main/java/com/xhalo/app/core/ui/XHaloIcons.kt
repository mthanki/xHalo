package com.xhalo.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import com.xhalo.app.R
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HaloBrandMark(
    modifier: Modifier = Modifier,
    color: Color = XHaloColors.Amber,
    inkColor: Color = XHaloColors.InkPrimary
) {
    Image(
        painter = painterResource(id = R.drawable.ic_xhalo_mark),
        contentDescription = "XHalo logo",
        modifier = modifier
    )
}

@Composable
fun AlarmGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val r = w * 0.31f
        val c = Offset(w * 0.5f, h * 0.56f)
        drawCircle(color, radius = r, center = c, style = Stroke(stroke))
        // Clock hands
        drawLine(color, c, Offset(c.x, c.y - r * 0.52f), stroke, StrokeCap.Round)
        drawLine(color, c, Offset(c.x + r * 0.38f, c.y + r * 0.18f), stroke, StrokeCap.Round)
        // Top bells
        drawLine(color, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.33f, h * 0.14f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.82f, h * 0.26f), Offset(w * 0.67f, h * 0.14f), stroke, StrokeCap.Round)
        // Tiny feet
        drawLine(color, Offset(w * 0.27f, h * 0.88f), Offset(w * 0.33f, h * 0.78f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.73f, h * 0.88f), Offset(w * 0.67f, h * 0.78f), stroke, StrokeCap.Round)
    }
}

@Composable
fun BoltGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.20f, h * 0.56f)
            lineTo(w * 0.48f, h * 0.56f)
            lineTo(w * 0.42f, h * 0.92f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun MoonGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.76f, h * 0.62f)
            cubicTo(w * 0.56f, h * 0.86f, w * 0.22f, h * 0.74f, w * 0.22f, h * 0.45f)
            cubicTo(w * 0.22f, h * 0.24f, w * 0.37f, h * 0.14f, w * 0.52f, h * 0.14f)
            cubicTo(w * 0.40f, h * 0.30f, w * 0.45f, h * 0.54f, w * 0.66f, h * 0.60f)
            lineTo(w * 0.76f, h * 0.62f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

@Composable
fun SlidersGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        val ys = listOf(0.28f, 0.52f, 0.76f)
        val xs = listOf(0.34f, 0.68f, 0.44f)
        ys.forEachIndexed { idx, yf ->
            val y = h * yf
            drawLine(color, Offset(w * 0.14f, y), Offset(w * 0.86f, y), stroke, StrokeCap.Round)
            drawCircle(XHaloColors.SurfaceElevated, radius = w * 0.11f, center = Offset(w * xs[idx], y))
            drawCircle(color, radius = w * 0.10f, center = Offset(w * xs[idx], y), style = Stroke(stroke))
        }
    }
}

@Composable
fun ChevronLeftGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.62f, h * 0.22f)
            lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.78f)
        }
        drawPath(path, color, style = Stroke(w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ChevronRightGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.38f, h * 0.22f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.38f, h * 0.78f)
        }
        drawPath(path, color, style = Stroke(w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CloseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val p = size.minDimension * 0.26f
        val s = size.minDimension * 0.10f
        drawLine(color, Offset(p, p), Offset(size.width - p, size.height - p), s, StrokeCap.Round)
        drawLine(color, Offset(size.width - p, p), Offset(p, size.height - p), s, StrokeCap.Round)
    }
}

@Composable
fun PlayGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.28f, h * 0.18f)
            lineTo(w * 0.82f, h * 0.50f)
            lineTo(w * 0.28f, h * 0.82f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun PauseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, h * 0.20f),
            size = Size(w * 0.18f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.58f, h * 0.20f),
            size = Size(w * 0.18f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
    }
}

@Composable
fun SunGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = center
        val r = size.minDimension * 0.20f
        val inner = size.minDimension * 0.30f
        val outer = size.minDimension * 0.42f
        val s = size.minDimension * 0.085f
        drawCircle(color, radius = r, center = c, style = Stroke(s))
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            drawLine(
                color,
                Offset(c.x + (cos(angle) * inner).toFloat(), c.y + (sin(angle) * inner).toFloat()),
                Offset(c.x + (cos(angle) * outer).toFloat(), c.y + (sin(angle) * outer).toFloat()),
                s,
                StrokeCap.Round
            )
        }
    }
}

@Composable
fun DimEyeGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.16f, w * 0.88f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.84f, w * 0.12f, h * 0.50f)
            close()
        }
        drawPath(path, color, style = Stroke(s, join = StrokeJoin.Round))
        drawCircle(color, radius = w * 0.12f, center = center)
        drawLine(color, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), s, StrokeCap.Round)
    }
}

@Composable
fun TapWaveGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = center
        val s = size.minDimension * 0.085f
        drawCircle(color, radius = size.minDimension * 0.10f, center = c)
        drawCircle(color.copy(alpha = 0.7f), radius = size.minDimension * 0.25f, center = c, style = Stroke(s))
        drawCircle(color.copy(alpha = 0.35f), radius = size.minDimension * 0.40f, center = c, style = Stroke(s))
    }
}

@Composable
fun GridGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val box = w * 0.28f
        val cr = CornerRadius(w * 0.07f)
        drawRoundRect(color, Offset(w * 0.16f, h * 0.16f), Size(box, box), cr)
        drawRoundRect(color, Offset(w * 0.56f, h * 0.16f), Size(box, box), cr)
        drawRoundRect(color, Offset(w * 0.16f, h * 0.56f), Size(box, box), cr)
        drawRoundRect(color, Offset(w * 0.56f, h * 0.56f), Size(box, box), cr)
    }
}

@Composable
fun ShieldGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.52f)
            quadraticTo(w * 0.82f, h * 0.78f, w * 0.50f, h * 0.90f)
            quadraticTo(w * 0.18f, h * 0.78f, w * 0.16f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.24f)
            close()
        }
        drawPath(path, color, style = Stroke(w * 0.09f, join = StrokeJoin.Round))
    }
}

@Composable
fun ArrowUpGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.25f, h * 0.62f)
            lineTo(w * 0.50f, h * 0.36f)
            lineTo(w * 0.75f, h * 0.62f)
        }
        drawPath(p, color, style = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ArrowDownGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.25f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.64f)
            lineTo(w * 0.75f, h * 0.38f)
        }
        drawPath(p, color, style = Stroke(w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CheckGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.22f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.72f)
            lineTo(w * 0.80f, h * 0.30f)
        }
        drawPath(p, color, style = Stroke(w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ClockFacesGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = center
        val r = size.minDimension * 0.36f
        val s = size.minDimension * 0.09f
        drawCircle(color, radius = r, center = c, style = Stroke(s))
        drawLine(color, c, Offset(c.x, c.y - r * 0.54f), s, StrokeCap.Round)
        drawLine(color, c, Offset(c.x + r * 0.44f, c.y + r * 0.16f), s, StrokeCap.Round)
    }
}
