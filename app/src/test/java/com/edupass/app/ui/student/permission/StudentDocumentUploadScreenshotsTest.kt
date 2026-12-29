package com.edupass.app.ui.student.permission

import android.net.Uri
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.edupass.app.ui.theme.EduPassTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class StudentDocumentUploadScreenshotsTest {

    init {
        System.setProperty("roborazzi.test.record", "true")
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun captureInitialDocumentUploadScreen() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                DocumentUploadScreen(
                    requiresDocument = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1c_document_upload_initial.png")
    }

    @Test
    fun captureSelectedPdfDocumentPreview() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                DocumentUploadScreen(
                    requiresDocument = true,
                    initialDocument = SelectedDocument(
                        uri = Uri.EMPTY,
                        fileName = "Nexora_Internship_Letter.pdf",
                        formattedSize = "248 KB",
                        sizeBytes = 248 * 1024L,
                        mimeType = "application/pdf"
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1c_document_upload_selected_pdf.png")
    }

    @Test
    fun captureLongFilenameAndImageFallback() {
        composeRule.setContent {
            EduPassTheme(darkTheme = false) {
                DocumentUploadScreen(
                    requiresDocument = false,
                    initialDocument = SelectedDocument(
                        uri = Uri.EMPTY,
                        fileName = "Vignan_Institute_Smart_India_Hackathon_2026_Official_Team_Invitation_Letter_Signed_Final.png",
                        formattedSize = "1.4 MB",
                        sizeBytes = 1468006L,
                        mimeType = "image/png"
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/batch1c_document_upload_long_filename.png")
    }
}
