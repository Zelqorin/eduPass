package com.edupass.app.ui.student.permission

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.ui.components.EduPassBanner
import com.edupass.app.ui.components.EduPassBannerTone
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassError
import com.edupass.app.ui.theme.EduPassErrorSoft
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassSuccess
import com.edupass.app.ui.theme.EduPassTeal
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

// ---------------------------------------------------------------------------
// Document Model
// ---------------------------------------------------------------------------

data class SelectedDocument(
    val uri: Uri,
    val fileName: String,
    val formattedSize: String,
    val sizeBytes: Long,
    val mimeType: String = "application/pdf",
    val statusText: String = "Ready to upload"
)

private const val MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024 // 10 MB
private val SUPPORTED_MIME_TYPES = setOf("application/pdf", "image/jpeg", "image/png")

// ---------------------------------------------------------------------------
// Main Document Upload Screen
// ---------------------------------------------------------------------------

@Composable
fun DocumentUploadScreen(
    modifier: Modifier = Modifier,
    initialDocument: SelectedDocument? = null,
    requiresDocument: Boolean = false,
    onDocumentChanged: (SelectedDocument?) -> Unit = {},
    onBackClick: () -> Unit = {},
    onContinueClick: (SelectedDocument?) -> Unit = {},
    onNotificationClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedDoc by remember(initialDocument) { mutableStateOf(initialDocument) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Activity Result Launcher for Document Picking (preserves existing behavior)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val resolvedDoc = resolveDocumentDetails(context, uri)
            when {
                resolvedDoc == null -> {
                    errorMessage = "Unable to read the chosen file. Please try again."
                }
                resolvedDoc.mimeType !in SUPPORTED_MIME_TYPES -> {
                    errorMessage = "Unsupported file type. Please choose a PDF, JPG, or PNG file."
                }
                resolvedDoc.sizeBytes <= 0L -> {
                    errorMessage = "Selected file appears to be empty."
                }
                resolvedDoc.sizeBytes > MAX_FILE_SIZE_BYTES -> {
                    errorMessage = "File exceeds 10 MB limit (${resolvedDoc.formattedSize}). Please choose a smaller file."
                }
                else -> {
                    errorMessage = null
                    selectedDoc = resolvedDoc
                    onDocumentChanged(resolvedDoc)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(
                showBackButton = true,
                onBackClick = onBackClick,
                onNotificationClick = onNotificationClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = EduPassDimens.ScreenPadding,
                    end = EduPassDimens.ScreenPadding,
                    top = 12.dp,
                    bottom = 20.dp
                ),
            horizontalAlignment = Alignment.Start
        ) {
            // 1. Section Subtitle and Screen Heading (tight header-to-content spacing)
            Text(
                text = "NEW PERMISSION",
                color = EduPassTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Supporting document",
                color = EduPassNavy,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Three-Segment Progress Indicator (Steps 1 & 2 active)
            ThreeStepProgressIndicator(completedSteps = 2)

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "2 of 3 \u00B7 Supporting document",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (requiresDocument) EduPassErrorSoft else EduPassNeutralSoft)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (requiresDocument) "Required" else "Optional",
                        color = if (requiresDocument) EduPassError else EduPassTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Compact Modern Upload Area
            AddDocumentCard(
                hasSelectedDocument = selectedDoc != null,
                onChooseFileClick = {
                    documentPickerLauncher.launch(
                        arrayOf("application/pdf", "image/jpeg", "image/png")
                    )
                }
            )

            // Validation Error Banner (if any)
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                EduPassBanner(
                    message = errorMessage.orEmpty(),
                    tone = EduPassBannerTone.ERROR
                )
            }

            // 4. Selected Document Preview Card
            if (selectedDoc != null) {
                Spacer(modifier = Modifier.height(12.dp))
                SelectedDocumentCard(
                    document = selectedDoc!!,
                    onDeleteClick = {
                        selectedDoc = null
                        errorMessage = null
                        onDocumentChanged(null)
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Compact Informational Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EduPassInfoBg, RoundedCornerShape(EduPassDimens.BannerCornerRadius))
                    .border(1.dp, EduPassInfoBorder, RoundedCornerShape(EduPassDimens.BannerCornerRadius))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.5.dp, EduPassBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "i",
                            color = EduPassBlue,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (requiresDocument) {
                            "A supporting document is required so faculty can verify this request."
                        } else {
                            "Supporting documents help faculty verify your request."
                        },
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal,
                        lineHeight = 17.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Navigation Buttons: Back and Continue
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(EduPassDimens.ButtonHeightCompact),
                    shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EduPassWhite,
                        contentColor = EduPassBlue
                    )
                ) {
                    Text(
                        text = "Back",
                        color = EduPassBlue,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        if (requiresDocument && selectedDoc == null) {
                            errorMessage = "A supporting document is required for this permission type."
                        } else {
                            onContinueClick(selectedDoc)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(EduPassDimens.ButtonHeightCompact),
                    shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EduPassBlue,
                        contentColor = EduPassWhite
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Continue",
                            color = EduPassWhite,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "\u2192",
                            color = EduPassWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3-Segment Progress Indicator (Steps 1 & 2 completed, step 3 incomplete)
// ---------------------------------------------------------------------------

@Composable
private fun ThreeStepProgressIndicator(completedSteps: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (step in 1..3) {
            val isCompleted = step <= completedSteps
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isCompleted) EduPassBlue else Color(0xFFDCE4EE))
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Card: Compact Modern Upload Area
// ---------------------------------------------------------------------------

@Composable
private fun AddDocumentCard(
    hasSelectedDocument: Boolean,
    onChooseFileClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val dropZoneShape = RoundedCornerShape(14.dp)
        val dashColor = EduPassBlue.copy(alpha = 0.38f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dropZoneShape)
                    .background(EduPassFieldBg)
                    .drawBehind {
                        drawRoundRect(
                            color = dashColor,
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                    }
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (hasSelectedDocument) "Replace supporting document" else "Choose supporting document",
                        onClick = onChooseFileClick
                    )
                    .padding(horizontal = 16.dp, vertical = if (hasSelectedDocument) 14.dp else 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EduPassInfoBg),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        imageVector = UploadScreenIcons.UploadArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (hasSelectedDocument) "Tap to replace file" else "Upload supporting document",
                    color = EduPassNavy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "PDF, JPG or PNG \u00B7 Max 10 MB",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EduPassWhite,
                    border = BorderStroke(1.dp, EduPassInfoBorder)
                ) {
                    Text(
                        text = if (hasSelectedDocument) "Change file" else "Choose file",
                        color = EduPassBlue,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Card: Selected Document Preview
// ---------------------------------------------------------------------------

@Composable
private fun SelectedDocumentCard(
    document: SelectedDocument,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val isImage = document.mimeType.startsWith("image/", ignoreCase = true)
    val isPdf = document.mimeType.equals("application/pdf", ignoreCase = true) ||
        document.fileName.endsWith(".pdf", ignoreCase = true)

    var previewBitmap by remember(document.uri, document.mimeType) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(document.uri, document.mimeType) {
        previewBitmap = if (isImage && document.uri != Uri.EMPTY) {
            loadImageThumbnail(context, document.uri)
        } else {
            null
        }
    }

    val typeLabel = when {
        isPdf -> "PDF Document"
        document.mimeType.equals("image/png", ignoreCase = true) -> "PNG Image"
        document.mimeType.equals("image/jpeg", ignoreCase = true) -> "JPG Image"
        else -> "Document"
    }

    val metadataLine = listOfNotNull(
        document.formattedSize.takeIf { it.isNotBlank() },
        typeLabel
    ).joinToString(" \u00B7 ")

    Card(
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassInfoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Optional inline image thumbnail preview (falls back gracefully if unavailable)
            previewBitmap?.let { bitmap ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EduPassFieldBg)
                        .border(1.dp, EduPassCardBorder, RoundedCornerShape(12.dp))
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Preview of ${document.fileName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Distinct file-type representation badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isPdf -> EduPassErrorSoft
                                isImage -> EduPassInfoBg
                                else -> EduPassNeutralSoft
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isPdf -> Text(
                            text = "PDF",
                            color = EduPassError,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        )
                        isImage -> Image(
                            imageVector = UploadScreenIcons.ImageFileOutline,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        else -> Image(
                            imageVector = UploadScreenIcons.DocumentOutline,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.fileName,
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = metadataLine,
                        color = EduPassTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(EduPassSuccess)
                        )
                        Text(
                            text = document.statusText,
                            color = EduPassTeal,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Accessible red remove/delete action (48dp touch target, compact 36dp chip)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(EduPassDimens.MinTouchTarget)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Remove selected document",
                            onClick = onDeleteClick
                        )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EduPassErrorSoft)
                    ) {
                        Image(
                            imageVector = UploadScreenIcons.TrashBinRed,
                            contentDescription = "Remove file",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Utility: Content Resolver & Thumbnail Helpers
// ---------------------------------------------------------------------------

private suspend fun loadImageThumbnail(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 800
): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return@withContext null

        var sampleSize = 1
        while (boundsOptions.outWidth / sampleSize > maxDimensionPx ||
            boundsOptions.outHeight / sampleSize > maxDimensionPx
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    } catch (_: Exception) {
        null
    }
}

private fun resolveDocumentDetails(context: Context, uri: Uri): SelectedDocument? {
    return try {
        val detectedMime = context.contentResolver.getType(uri)
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                val fileName = if (nameIdx != -1) cursor.getString(nameIdx) ?: "document" else "document"
                val sizeBytes = if (sizeIdx != -1) cursor.getLong(sizeIdx) else 0L
                val mimeType = detectedMime ?: when {
                    fileName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                    fileName.endsWith(".jpg", ignoreCase = true) ||
                        fileName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
                    fileName.endsWith(".png", ignoreCase = true) -> "image/png"
                    else -> "application/octet-stream"
                }
                val formattedSize = formatFileSize(sizeBytes)
                SelectedDocument(
                    uri = uri,
                    fileName = fileName,
                    formattedSize = formattedSize,
                    sizeBytes = sizeBytes,
                    mimeType = mimeType
                )
            } else null
        }
    } catch (_: Exception) {
        null
    }
}

fun readDocumentAsBase64(context: Context, uri: Uri): String? {
    return try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icon Definitions
// ---------------------------------------------------------------------------

private object UploadScreenIcons {
    val UploadArrow: ImageVector = ImageVector.Builder(
        name = "UploadArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.9f
    ) {
        moveTo(4f, 17f)
        lineTo(4f, 19f)
        curveTo(4f, 19.6f, 4.4f, 20f, 5f, 20f)
        lineTo(19f, 20f)
        curveTo(19.6f, 20f, 20f, 19.6f, 20f, 19f)
        lineTo(20f, 17f)
        moveTo(12f, 4f)
        lineTo(12f, 15f)
        moveTo(7f, 9f)
        lineTo(12f, 4f)
        lineTo(17f, 9f)
    }.build()

    val DocumentOutline: ImageVector = ImageVector.Builder(
        name = "DocumentOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(6f, 4f)
        lineTo(14f, 4f)
        lineTo(19f, 9f)
        lineTo(19f, 20f)
        curveTo(19f, 20.6f, 18.6f, 21f, 18f, 21f)
        lineTo(6f, 21f)
        curveTo(5.4f, 21f, 5f, 20.6f, 5f, 20f)
        lineTo(5f, 5f)
        curveTo(5f, 4.4f, 5.4f, 4f, 6f, 4f)
        close()
        moveTo(14f, 4f)
        lineTo(14f, 9f)
        lineTo(19f, 9f)
    }.build()

    val ImageFileOutline: ImageVector = ImageVector.Builder(
        name = "ImageFileOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 1.8f
    ) {
        moveTo(4f, 6f)
        curveTo(4f, 4.9f, 4.9f, 4f, 6f, 4f)
        lineTo(18f, 4f)
        curveTo(19.1f, 4f, 20f, 4.9f, 20f, 6f)
        lineTo(20f, 18f)
        curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f)
        lineTo(6f, 20f)
        curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f)
        close()
        moveTo(4f, 16f)
        lineTo(9f, 11f)
        lineTo(14f, 16f)
        moveTo(13f, 15f)
        lineTo(16f, 12f)
        lineTo(20f, 16f)
        moveTo(8.5f, 9f)
        curveTo(9.05f, 9f, 9.5f, 8.55f, 9.5f, 8f)
        curveTo(9.5f, 7.45f, 9.05f, 7f, 8.5f, 7f)
        curveTo(7.95f, 7f, 7.5f, 7.45f, 7.5f, 8f)
        curveTo(7.5f, 8.55f, 7.95f, 9f, 8.5f, 9f)
        close()
    }.build()

    val TrashBinRed: ImageVector = ImageVector.Builder(
        name = "TrashBinRed",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassRed),
        strokeLineWidth = 1.8f
    ) {
        moveTo(4f, 7f)
        lineTo(20f, 7f)
        moveTo(10f, 11f)
        lineTo(10f, 17f)
        moveTo(14f, 11f)
        lineTo(14f, 17f)
        moveTo(5f, 7f)
        lineTo(6f, 19f)
        curveTo(6f, 19.6f, 6.4f, 20f, 7f, 20f)
        lineTo(17f, 20f)
        curveTo(17.6f, 20f, 18f, 19.6f, 18f, 19f)
        lineTo(19f, 7f)
        moveTo(9f, 7f)
        lineTo(9f, 4f)
        lineTo(15f, 4f)
        lineTo(15f, 7f)
    }.build()
}

// ---------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------

@Preview(
    showBackground = true,
    showSystemUi = true,
    device = "spec:width=390dp,height=844dp,dpi=420"
)
@Composable
fun DocumentUploadScreenPreview() {
    EduPassTheme {
        DocumentUploadScreen(
            initialDocument = SelectedDocument(
                uri = Uri.EMPTY,
                fileName = "Nexora_Internship_Letter.pdf",
                formattedSize = "248 KB",
                sizeBytes = 248 * 1024L
            )
        )
    }
}
