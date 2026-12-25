package com.edupass.app.ui.principal.permission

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassFieldBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextPrimary
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

// ---------------------------------------------------------------------------
// Form State Model
// ---------------------------------------------------------------------------

data class PrincipalPermissionFormState(
    val permissionType: String = "Workshop",
    val date: String = "12 Jun 2025",
    val startTime: String = "11:00 AM",
    val endTime: String = "01:00 PM",
    val destination: String = "TechHub Auditorium",
    val contactPerson: String = "Dr. N. Raman",
    val contactPhone: String = "+91 98765 43210",
    val reason: String = "Attend the Cloud Foundations Workshop and complete the required lab session."
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun PrincipalPermissionDetailsScreen(
    modifier: Modifier = Modifier,
    initialState: PrincipalPermissionFormState = remember { PrincipalPermissionFormState() },
    onBackToType: () -> Unit = {},
    onContinueToDocument: (PrincipalPermissionFormState) -> Unit = {}
) {
    // Form field states
    var permissionType by rememberSaveable { mutableStateOf(initialState.permissionType) }
    var date by rememberSaveable { mutableStateOf(initialState.date) }
    var startTime by rememberSaveable { mutableStateOf(initialState.startTime) }
    var endTime by rememberSaveable { mutableStateOf(initialState.endTime) }
    var destination by rememberSaveable { mutableStateOf(initialState.destination) }
    var contactPerson by rememberSaveable { mutableStateOf(initialState.contactPerson) }
    var contactPhone by rememberSaveable { mutableStateOf(initialState.contactPhone) }
    var reason by rememberSaveable { mutableStateOf(initialState.reason) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(showNotificationBell = false)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.Start
        ) {

            Spacer(modifier = Modifier.height(24.dp))

        // 2. Subtitle & Heading with Document Icon
        Text(
            text = "NEW PERMISSION REQUEST",
            color = EduPassTextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(Color(0xFFEBF3FE), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = PrincipalIcons.DocumentIcon,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Permission details",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Four-Segment Progress Indicator (Step 2 of 4)
        FourStepProgressIndicator(currentStep = 2)

        Spacer(modifier = Modifier.height(20.dp))

        // 4. Main Form Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = EduPassWhite),
            border = BorderStroke(1.dp, EduPassCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Summary Callout Box
                PermissionSummaryBanner()

                Spacer(modifier = Modifier.height(20.dp))

                // Row 1: Permission type and Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FieldLabel("Permission type")
                        Spacer(modifier = Modifier.height(6.dp))
                        PermissionTypeDropdownField(
                            value = permissionType,
                            onValueChange = { permissionType = it }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        FieldLabel("Date")
                        Spacer(modifier = Modifier.height(6.dp))
                        PrincipalInputField(
                            value = date,
                            onValueChange = { date = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Row 2: Start time and End time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FieldLabel("Start time")
                        Spacer(modifier = Modifier.height(6.dp))
                        PrincipalInputField(
                            value = startTime,
                            onValueChange = { startTime = it }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        FieldLabel("End time")
                        Spacer(modifier = Modifier.height(6.dp))
                        PrincipalInputField(
                            value = endTime,
                            onValueChange = { endTime = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Row 3: Destination (Full-width)
                FieldLabel("Destination")
                Spacer(modifier = Modifier.height(6.dp))
                PrincipalInputField(
                    value = destination,
                    onValueChange = { destination = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Row 4: Contact person and Contact phone
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FieldLabel("Contact person")
                        Spacer(modifier = Modifier.height(6.dp))
                        PrincipalInputField(
                            value = contactPerson,
                            onValueChange = { contactPerson = it }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        FieldLabel("Contact phone")
                        Spacer(modifier = Modifier.height(6.dp))
                        PrincipalInputField(
                            value = contactPhone,
                            onValueChange = { contactPhone = it },
                            keyboardType = KeyboardType.Phone
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Row 5: Reason (Multiline Full-width)
                FieldLabel("Reason")
                Spacer(modifier = Modifier.height(6.dp))
                PrincipalMultilineInputField(
                    value = reason,
                    onValueChange = { reason = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Required fields notice
                Text(
                    text = "Required fields are marked automatically",
                    color = EduPassTextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 5. Bottom Actions
        Button(
            onClick = {
                val state = PrincipalPermissionFormState(
                    permissionType = permissionType,
                    date = date,
                    startTime = startTime,
                    endTime = endTime,
                    destination = destination,
                    contactPerson = contactPerson,
                    contactPhone = contactPhone,
                    reason = reason
                )
                onContinueToDocument(state)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EduPassBlue,
                contentColor = EduPassWhite
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Text(
                text = "Continue to document",
                color = EduPassWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onBackToType,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, EduPassCardBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = EduPassWhite,
                contentColor = EduPassBlue
            )
        ) {
            Text(
                text = "Back to type",
                color = EduPassBlue,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
}

// ---------------------------------------------------------------------------
// Header Component
// ---------------------------------------------------------------------------

@Composable
private fun PrincipalHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.ic_edupass_logo),
                contentDescription = "VIIT Crest",
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "EduPass",
                color = EduPassNavy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Principal",
            color = EduPassTextSecondary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// 4-Segment Progress Indicator (Step 2 of 4)
// ---------------------------------------------------------------------------

@Composable
private fun FourStepProgressIndicator(currentStep: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (step in 1..4) {
            val isActive = step <= currentStep
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isActive) EduPassBlue else Color(0xFFDCE4EE))
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Summary Banner
// ---------------------------------------------------------------------------

@Composable
private fun PermissionSummaryBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF0F6FE), RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFD0E1FD), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(Color(0xFFE0EDFD), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = PrincipalIcons.DocumentIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Permission summary",
                    color = EduPassBlue,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Review the request details before continuing.",
                    color = EduPassTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Field Inputs
// ---------------------------------------------------------------------------

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = EduPassNavy,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun PrincipalInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(EduPassFieldBg, RoundedCornerShape(10.dp))
            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                color = EduPassTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            ),
            singleLine = true,
            cursorBrush = SolidColor(EduPassBlue),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
        )
    }
}

@Composable
private fun PermissionTypeDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        "Workshop",
        "Seminar",
        "Internship",
        "Industrial Visit",
        "Hackathon",
        "Other"
    )

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(EduPassFieldBg, RoundedCornerShape(10.dp))
                .border(1.dp, EduPassFieldBorder, RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = value,
                color = EduPassTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(EduPassWhite)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            color = EduPassNavy,
                            fontSize = 14.sp
                        )
                    },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PrincipalMultilineInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(96.dp)
            .background(EduPassFieldBg, RoundedCornerShape(10.dp))
            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopStart
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                color = EduPassTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 20.sp
            ),
            singleLine = false,
            cursorBrush = SolidColor(EduPassBlue)
        )
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object PrincipalIcons {
    val DocumentIcon: ImageVector = ImageVector.Builder(
        name = "DocumentIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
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
        moveTo(9f, 13f)
        lineTo(15f, 13f)
        moveTo(9f, 17f)
        lineTo(13f, 17f)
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
fun PrincipalPermissionDetailsScreenPreview() {
    EduPassTheme {
        PrincipalPermissionDetailsScreen()
    }
}