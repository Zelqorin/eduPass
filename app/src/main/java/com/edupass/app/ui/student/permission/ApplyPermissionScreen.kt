package com.edupass.app.ui.student.permission

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.edupass.app.R
import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassFieldBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextPrimary
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import java.time.LocalDate
import java.time.LocalTime

// ---------------------------------------------------------------------------
// Sample Data Model
// ---------------------------------------------------------------------------

data class ApplicantIdentity(
    val studentName: String = "Arjun Kumar",
    val studentId: String = "22CSE1047",
    val department: String = "Computer Science & Engineering",
    val year: String = "3rd Year",
    val section: String = "B"
)

// ---------------------------------------------------------------------------
// Main Screen Composable
// ---------------------------------------------------------------------------

@Composable
fun ApplyPermissionScreen(
    modifier: Modifier = Modifier,
    applicant: ApplicantIdentity = remember { ApplicantIdentity() },
    draft: StudentPermissionDraft = StudentPermissionDraft(),
    onDraftChange: (StudentPermissionDraft) -> Unit = {},
    permissionTypes: List<PermissionTypeDto> = emptyList(),
    isLoadingTypes: Boolean = false,
    typesErrorMessage: String? = null,
    onRetryLoadTypes: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onNextClick: () -> Unit = {}
) {
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = EduPassScreenBg,
        topBar = {
            EduPassTopHeader(
                showBackButton = true,
                onBackClick = onBackClick,
                onNotificationClick = onNotificationClick,
            )
        },
        bottomBar = {
            Surface(
                color = EduPassWhite,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = EduPassCardBorder)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Button(
                            onClick = {
                                val error = validatePermissionDraft(draft)
                                if (error != null) {
                                    validationError = error
                                } else {
                                    validationError = null
                                    onNextClick()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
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
                                    text = "Next step",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "→",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Scrollable Content Column
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(EduPassScreenBg)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Section Subtitle and Screen Heading
            Text(
                text = "NEW PERMISSION",
                color = EduPassTextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Request permission",
                color = EduPassNavy,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Three-Segment Progress Indicator (Step 1 of 3 active)
            ThreeStepProgressIndicator(currentStep = 1)

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Progress Card
            ProgressCard()

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Applicant Identity Card
            ApplicantIdentityCard(applicant = applicant)

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Purpose and Schedule Form Card
            PermissionDetailsCard(
                draft = draft,
                permissionTypes = permissionTypes,
                isLoadingTypes = isLoadingTypes,
                typesErrorMessage = typesErrorMessage,
                onRetryLoadTypes = onRetryLoadTypes,
                onDraftChange = {
                    validationError = null
                    onDraftChange(it)
                }
            )

            if (validationError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = validationError.orEmpty(),
                    color = EduPassRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


// ---------------------------------------------------------------------------
// 3-Segment Progress Bar
// ---------------------------------------------------------------------------

@Composable
private fun ThreeStepProgressIndicator(currentStep: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (step in 1..3) {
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
// Card 1: Progress Card
// ---------------------------------------------------------------------------

@Composable
private fun ProgressCard() {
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
            Text(
                text = "PROGRESS",
                color = EduPassTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Request details",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "1 of 3 · Details first, review before submission",
                color = EduPassTextSecondary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Card 2: Applicant Identity Card
// ---------------------------------------------------------------------------

@Composable
private fun ApplicantIdentityCard(applicant: ApplicantIdentity) {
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
            Text(
                text = "APPLICANT",
                color = EduPassTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Student identity",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Student Name & ID Row
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Student",
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = applicant.studentName,
                        color = EduPassNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Student ID",
                        color = EduPassTextSecondary,
                        fontSize = 12.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = applicant.studentId,
                        color = EduPassNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Department Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Department",
                    color = EduPassNavy,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = applicant.department,
                    color = EduPassTextSecondary,
                    fontSize = 13.5.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(14.dp))

            // Year & Section Row
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Year",
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = applicant.year,
                        color = EduPassTextSecondary,
                        fontSize = 13.5.sp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Section",
                        color = EduPassNavy,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = applicant.section,
                        color = EduPassTextSecondary,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Card 3: Permission Details Form Card
// ---------------------------------------------------------------------------

@Composable
private fun PermissionDetailsCard(
    draft: StudentPermissionDraft,
    permissionTypes: List<PermissionTypeDto>,
    isLoadingTypes: Boolean,
    typesErrorMessage: String?,
    onRetryLoadTypes: () -> Unit,
    onDraftChange: (StudentPermissionDraft) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val reasonBringIntoView = remember { BringIntoViewRequester() }
    val orgBringIntoView = remember { BringIntoViewRequester() }
    val contactBringIntoView = remember { BringIntoViewRequester() }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val openDatePicker: (LocalDate, (LocalDate) -> Unit) -> Unit = { initial, onPicked ->
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                onPicked(LocalDate.of(year, month + 1, dayOfMonth))
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        ).show()
    }

    val openTimePicker: (LocalTime, (LocalTime) -> Unit) -> Unit = { initial, onPicked ->
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                onPicked(LocalTime.of(hourOfDay, minute))
            },
            initial.hour,
            initial.minute,
            false
        ).show()
    }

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
            Text(
                text = "PURPOSE AND SCHEDULE",
                color = EduPassTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Permission details",
                color = EduPassNavy,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Permission Type Dropdown Selector
            Text(
                text = "Permission type",
                color = EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                        .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                        .clickable(enabled = permissionTypes.isNotEmpty()) { dropdownExpanded = true }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isLoadingTypes && permissionTypes.isEmpty() -> "Loading permission types..."
                                draft.permissionTypeName.isNotBlank() -> draft.permissionTypeName
                                permissionTypes.isEmpty() -> "Unavailable"
                                else -> "Select permission type"
                            },
                            color = if (draft.permissionTypeName.isNotBlank()) EduPassTextPrimary else EduPassTextMuted,
                            fontSize = 14.5.sp
                        )
                        if (isLoadingTypes) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = EduPassBlue
                            )
                        } else {
                            Text(
                                text = "v",
                                color = EduPassTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    modifier = Modifier.background(EduPassWhite)
                ) {
                    permissionTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(text = type.name, color = EduPassNavy, fontSize = 14.sp) },
                            onClick = {
                                onDraftChange(draft.withPermissionType(type))
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            if (typesErrorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = typesErrorMessage,
                        color = EduPassRed,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Retry",
                        color = EduPassBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onRetryLoadTypes() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Start Date & End Date Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Start Date
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Start date",
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                openDatePicker(draft.startDate) { picked ->
                                    val adjustedEnd = if (draft.endDate.isBefore(picked)) picked else draft.endDate
                                    onDraftChange(draft.copy(startDate = picked, endDate = adjustedEnd))
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = PermissionDateTimeFormatter.formatDate(draft.startDate),
                            color = EduPassTextPrimary,
                            fontSize = 14.5.sp
                        )
                    }
                }

                // End Date
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "End date",
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                openDatePicker(draft.endDate) { picked ->
                                    onDraftChange(draft.copy(endDate = picked))
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = PermissionDateTimeFormatter.formatDate(draft.endDate),
                            color = EduPassTextPrimary,
                            fontSize = 14.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Start Time & End Time Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Start Time
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Start time",
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                openTimePicker(draft.startTime) { picked ->
                                    onDraftChange(draft.copy(startTime = picked))
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = PermissionDateTimeFormatter.formatTime12h(draft.startTime),
                            color = EduPassTextPrimary,
                            fontSize = 14.5.sp
                        )
                    }
                }

                // End Time
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "End time",
                        color = EduPassNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                openTimePicker(draft.endTime) { picked ->
                                    onDraftChange(draft.copy(endTime = picked))
                                }
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = PermissionDateTimeFormatter.formatTime12h(draft.endTime),
                            color = EduPassTextPrimary,
                            fontSize = 14.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Reason / Description
            Text(
                text = "Reason / Description",
                color = EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .bringIntoViewRequester(reasonBringIntoView)
                    .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                    .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (draft.reason.isEmpty()) {
                    Text(
                        text = "Briefly explain why you need this permission...",
                        color = EduPassTextMuted,
                        fontSize = 14.5.sp
                    )
                }
                BasicTextField(
                    value = draft.reason,
                    onValueChange = { onDraftChange(draft.copy(reason = it)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .onFocusEvent { state ->
                            if (state.isFocused) {
                                coroutineScope.launch { reasonBringIntoView.bringIntoView() }
                            }
                        },
                    textStyle = TextStyle(
                        color = EduPassTextPrimary,
                        fontSize = 14.5.sp
                    ),
                    cursorBrush = SolidColor(EduPassBlue),
                    maxLines = 4
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Organization / Destination
            Text(
                text = "Organization / Destination",
                color = EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bringIntoViewRequester(orgBringIntoView)
                    .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                    .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.organization.isEmpty()) {
                    Text(
                        text = "Company name or event venue",
                        color = EduPassTextMuted,
                        fontSize = 14.5.sp
                    )
                }
                BasicTextField(
                    value = draft.organization,
                    onValueChange = { onDraftChange(draft.copy(organization = it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusEvent { state ->
                            if (state.isFocused) {
                                coroutineScope.launch { orgBringIntoView.bringIntoView() }
                            }
                        },
                    textStyle = TextStyle(color = EduPassTextPrimary, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(EduPassBlue),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Contact Details (Optional)
            Text(
                text = "Contact Details (Optional)",
                color = EduPassNavy,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bringIntoViewRequester(contactBringIntoView)
                    .background(EduPassFieldBg, RoundedCornerShape(12.dp))
                    .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.contactDetails.isEmpty()) {
                    Text(
                        text = "Contact person and phone number",
                        color = EduPassTextMuted,
                        fontSize = 14.5.sp
                    )
                }
                BasicTextField(
                    value = draft.contactDetails,
                    onValueChange = { onDraftChange(draft.copy(contactDetails = it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusEvent { state ->
                            if (state.isFocused) {
                                coroutineScope.launch { contactBringIntoView.bringIntoView() }
                            }
                        },
                    textStyle = TextStyle(color = EduPassTextPrimary, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(EduPassBlue),
                    singleLine = true
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object PermissionIcons {
    val NotificationBell: ImageVector = ImageVector.Builder(
        name = "NotificationBell",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 1.8f
    ) {
        moveTo(18f, 8f)
        curveTo(18f, 5.79f, 16.21f, 4f, 14f, 4f)
        lineTo(10f, 4f)
        curveTo(7.79f, 4f, 6f, 5.79f, 6f, 8f)
        curveTo(6f, 13f, 4f, 15f, 4f, 17f)
        lineTo(20f, 17f)
        curveTo(20f, 15f, 18f, 13f, 18f, 8f)
        close()
        moveTo(10f, 19f)
        curveTo(10f, 20.1f, 10.9f, 21f, 12f, 21f)
        curveTo(13.1f, 21f, 14f, 20.1f, 14f, 19f)
    }.build()

    val BackArrow: ImageVector = ImageVector.Builder(
        name = "BackArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassNavy),
        strokeLineWidth = 1.8f
    ) {
        moveTo(15f, 18f)
        lineTo(9f, 12f)
        lineTo(15f, 6f)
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
fun ApplyPermissionScreenPreview() {
    EduPassTheme {
        ApplyPermissionScreen()
    }
}