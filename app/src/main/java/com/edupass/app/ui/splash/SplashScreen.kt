package com.edupass.app.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

/**
 * Native Compose Shape creating a smooth curved boundary at the bottom
 * of the upper image container.
 *
 * @param curveDepth Depth of the curve. Positive values curve gently downward
 * into the white container; negative values create an upward dome curve.
 */
class CurvedBottomShape(private val curveDepth: Dp = 28.dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val depthPx = with(density) { curveDepth.toPx() }
        val path = Path().apply {
            reset()
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            if (depthPx >= 0) {
                lineTo(size.width, size.height - depthPx)
                quadraticTo(
                    size.width / 2f,
                    size.height,
                    0f,
                    size.height - depthPx
                )
            } else {
                lineTo(size.width, size.height)
                quadraticTo(
                    size.width / 2f,
                    size.height + depthPx,
                    0f,
                    size.height
                )
            }
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Builds an S-wave filled path extending from the wave top edge down to [bottomY].
 *
 * Shape profile (left -> right):
 * - Starts slightly lower on the left edge
 * - Rises smoothly into a gentle crest around ~17% width
 * - Sweeps down into a soft valley around ~47% width
 * - Rises smoothly up to the highest edge on the right
 */
private fun buildWaveFillPath(
    width: Float,
    topYOffset: Float,
    waveHeight: Float,
    bottomY: Float
): Path = Path().apply {
    val startY = topYOffset + waveHeight * 0.68f
    val leftPeakX = width * 0.17f
    val leftPeakY = topYOffset + waveHeight * 0.34f
    val valleyX = width * 0.47f
    val valleyY = topYOffset + waveHeight * 0.90f
    val rightX = width
    val rightY = topYOffset

    moveTo(0f, startY)
    cubicTo(
        width * 0.06f, topYOffset + waveHeight * 0.44f,
        width * 0.11f, leftPeakY,
        leftPeakX, leftPeakY
    )
    cubicTo(
        width * 0.27f, leftPeakY,
        width * 0.34f, valleyY,
        valleyX, valleyY
    )
    cubicTo(
        width * 0.65f, valleyY,
        width * 0.80f, topYOffset + waveHeight * 0.10f,
        rightX, rightY
    )
    lineTo(width, bottomY)
    lineTo(0f, bottomY)
    close()
}

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EduPassWhite)
    ) {
        // 1. Campus photograph spanning the upper portion behind the wave curve
        Image(
            painter = painterResource(id = R.drawable.campus_photo),
            contentDescription = "Campus Photograph",
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.60f)
                .align(Alignment.TopCenter),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center
        )

        // 2. Layered S-wave divider (soft pale blue accent ribbon + solid white surface)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val waveHeight = size.height * 0.042f
            val ribbonThickness = 8.5.dp.toPx()
            val whiteWaveTopY = size.height * 0.552f

            // Soft pale-blue accent band tracing just above the white curve
            drawPath(
                path = buildWaveFillPath(
                    width = size.width,
                    topYOffset = whiteWaveTopY - ribbonThickness,
                    waveHeight = waveHeight,
                    bottomY = size.height
                ),
                color = EduPassInfoBorder.copy(alpha = 0.90f)
            )

            // Crisp white lower container covering the bottom of the photo with no seam
            drawPath(
                path = buildWaveFillPath(
                    width = size.width,
                    topYOffset = whiteWaveTopY,
                    waveHeight = waveHeight,
                    bottomY = size.height
                ),
                color = EduPassWhite
            )
        }

        // 3. Lower branding, identity, and loading section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.41f)
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // College Logo Asset
            Image(
                painter = painterResource(id = R.drawable.vignan_logo),
                contentDescription = "Vignan's Logo",
                modifier = Modifier
                    .height(64.dp)
                    .fillMaxWidth(0.56f),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.weight(0.75f))

            // EduPass Branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            style = SpanStyle(
                                color = EduPassNavy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 44.sp,
                                letterSpacing = (-0.5).sp
                            )
                        ) {
                            append("Edu")
                        }
                        withStyle(
                            style = SpanStyle(
                                color = EduPassBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 44.sp,
                                letterSpacing = (-0.5).sp
                            )
                        ) {
                            append("Pass")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Subtitle (wraps to 2 lines where required)
                Text(
                    text = "Student Permission & Class-Out Management",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 20.sp
                    ),
                    color = EduPassTextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }

            Spacer(modifier = Modifier.weight(0.9f))

            // Thin blue loading indicator & 3 loading dots
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(130.dp)
                        .height(3.dp)
                        .clip(CircleShape),
                    color = EduPassBlue,
                    trackColor = EduPassBlue.copy(alpha = 0.15f)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    color = EduPassBlue,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=390dp,height=920dp,dpi=420"
)
@Composable
fun SplashScreenPreview() {
    EduPassTheme {
        SplashScreen()
    }
}
