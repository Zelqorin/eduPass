package com.edupass.app.ui.student.permission

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.ui.components.EduPassSnackbarHost
import com.edupass.app.ui.components.EduPassSnackbarTone
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.components.showEduPassSnackbar
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassDimens
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassFieldBorder
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassNeutralSoft
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextPrimary
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

// ---------------------------------------------------------------------------
// Data Model
// ---------------------------------------------------------------------------

data class ApplicantIdentity(
    val studentName: String = "Arjun Kumar",
    val studentId: String = "22CSE1047",
    val department: String = "CSE",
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
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    val showFeedback: (String, EduPassSnackbarTone) -> Unit = { message, tone ->
        coroutineScope.launch {
            snackbarHostState.showEduPassSnackbar(message = message, tone = tone)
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
        },
        snackbarHost = {
            EduPassSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.imePadding()
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(EduPassScreenBg)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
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
                text = "Request permission",
                color = EduPassNavy,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Three-Segment Progress Indicator visually connected to the heading
            ThreeStepProgressIndicator(currentStep = 1)

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Compact Progress Card
            ProgressCard()

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Redesigned Applicant Identity Card
            ApplicantIdentityCard(applicant = applicant)

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Purpose and Schedule Form Card
            PermissionDetailsCard(
                draft = draft,
                permissionTypes = permissionTypes,
                isLoadingTypes = isLoadingTypes,
                typesErrorMessage = typesErrorMessage,
                onRetryLoadTypes = onRetryLoadTypes,
                onDraftChange = onDraftChange,
                onFeedback = showFeedback
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Next Step button inside page content (scrolls naturally, never floats over keyboard)
            Button(
                onClick = {
                    focusManager.clearFocus()
                    val today = LocalDate.now(ZoneId.systemDefault())
                    val error = validatePermissionDraft(draft, today)
                    if (error != null) {
                        showFeedback(error, EduPassSnackbarTone.ERROR)
                    } else {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        onNextClick()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(EduPassDimens.ButtonHeight),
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
                        text = "Next step",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "\u2192",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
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
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = "PROGRESS",
                color = EduPassTextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Request details",
                color = EduPassNavy,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "1 of 3 \u00B7 Details first, review before submission",
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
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
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "STUDENT IDENTITY",
                color = EduPassTextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = applicant.studentName,
                color = EduPassNavy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = applicant.studentId,
                color = EduPassTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = EduPassNeutralSoft)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AcademicDetailItem(
                    label = "Department",
                    value = applicant.department,
                    modifier = Modifier.weight(1.1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(EduPassNeutralSoft)
                )
                AcademicDetailItem(
                    label = "Year",
                    value = applicant.year,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(EduPassNeutralSoft)
                )
                AcademicDetailItem(
                    label = "Section",
                    value = applicant.section,
                    modifier = Modifier
                        .weight(0.8f)
                        .padding(start = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun AcademicDetailItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(end = 6.dp)) {
        Text(
            text = label,
            color = EduPassTextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = EduPassNavy,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// Required / Optional Field Label
// ---------------------------------------------------------------------------

@Composable
private fun FieldLabel(
    text: String,
    required: Boolean = false,
    optional: Boolean = false
) {
    val label = buildAnnotatedString {
        withStyle(
            SpanStyle(
                color = EduPassNavy,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        ) {
            append(text)
        }
        if (required) {
            withStyle(
                SpanStyle(
                    color = EduPassRed,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append(" *")
            }
        } else if (optional) {
            withStyle(
                SpanStyle(
                    color = EduPassTextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            ) {
                append(" (Optional)")
            }
        }
    }
    Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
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
    onDraftChange: (StudentPermissionDraft) -> Unit,
    onFeedback: (String, EduPassSnackbarTone) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val reasonBringIntoView = remember { BringIntoViewRequester() }
    val orgBringIntoView = remember { BringIntoViewRequester() }
    val contactBringIntoView = remember { BringIntoViewRequester() }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var dropdownAnchorWidthPx by remember { mutableIntStateOf(0) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (dropdownExpanded) 180f else 0f,
        label = "PermissionTypeChevronRotation"
    )

    val openDatePicker: (LocalDate, LocalDate, (LocalDate) -> Unit) -> Unit =
        { initial, minDate, onPicked ->
            val zoneId = ZoneId.systemDefault()
            val safeInitial = if (initial.isBefore(minDate)) minDate else initial
            val dialog = DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    onPicked(LocalDate.of(year, month + 1, dayOfMonth))
                },
                safeInitial.year,
                safeInitial.monthValue - 1,
                safeInitial.dayOfMonth
            )
            dialog.datePicker.minDate = localDateToPickerMinDateMillis(minDate, zoneId)
            dialog.show()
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
        shape = RoundedCornerShape(EduPassDimens.CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "PURPOSE AND SCHEDULE",
                color = EduPassTextSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Permission details",
                color = EduPassNavy,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Permission Type Dropdown Selector
            FieldLabel(text = "Permission type", required = true)
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                val fieldBorderColor = if (dropdownExpanded) EduPassBlue else EduPassFieldBorder
                val fieldBgColor = if (dropdownExpanded) EduPassWhite else EduPassFieldBg

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .onGloballyPositioned { coordinates ->
                            dropdownAnchorWidthPx = coordinates.size.width
                        }
                        .clip(RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                        .background(fieldBgColor)
                        .border(
                            width = if (dropdownExpanded) 1.5.dp else 1.dp,
                            color = fieldBorderColor,
                            shape = RoundedCornerShape(EduPassDimens.ControlCornerRadius)
                        )
                        .clickable(enabled = permissionTypes.isNotEmpty()) {
                            dropdownExpanded = !dropdownExpanded
                        }
                        .padding(horizontal = 14.dp),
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
                            fontSize = 14.5.sp,
                            fontWeight = if (draft.permissionTypeName.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isLoadingTypes) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = EduPassBlue
                            )
                        } else {
                            Image(
                                imageVector = PermissionFormIcons.ChevronDown,
                                contentDescription = if (dropdownExpanded) "Collapse options" else "Expand options",
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRotation)
                            )
                        }
                    }
                }

                val menuWidthModifier = if (dropdownAnchorWidthPx > 0) {
                    Modifier.width(with(density) { dropdownAnchorWidthPx.toDp() })
                } else {
                    Modifier.fillMaxWidth()
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = EduPassWhite,
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    shadowElevation = 2.dp,
                    modifier = menuWidthModifier
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        permissionTypes.forEach { type ->
                            val isSelected = type.id == draft.permissionTypeId ||
                                (draft.permissionTypeId.isBlank() && type.name == draft.permissionTypeName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) EduPassInfoBg else Color.Transparent)
                                    .clickable {
                                        onDraftChange(draft.withPermissionType(type))
                                        dropdownExpanded = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = type.name,
                                    color = if (isSelected) EduPassBlue else EduPassNavy,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Image(
                                        imageVector = PermissionFormIcons.CheckSelected,
                                        contentDescription = "Selected",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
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

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Start Date & End Date Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel(text = "Start date", required = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    PickerFieldBox(
                        text = PermissionDateTimeFormatter.formatDate(draft.startDate),
                        icon = PermissionFormIcons.Calendar,
                        onClick = {
                            val today = LocalDate.now(ZoneId.systemDefault())
                            openDatePicker(draft.startDate, today) { picked ->
                                val result = applyStartDateChange(draft, picked, today)
                                onDraftChange(result.draft)
                                result.message?.let { message ->
                                    onFeedback(
                                        message,
                                        if (result.isError) EduPassSnackbarTone.ERROR else EduPassSnackbarTone.SUCCESS
                                    )
                                }
                            }
                        }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel(text = "End date", required = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    PickerFieldBox(
                        text = PermissionDateTimeFormatter.formatDate(draft.endDate),
                        icon = PermissionFormIcons.Calendar,
                        onClick = {
                            val today = LocalDate.now(ZoneId.systemDefault())
                            val minimumEnd = minEndDate(draft.startDate, today)
                            openDatePicker(draft.endDate, minimumEnd) { picked ->
                                val result = applyEndDateChange(draft, picked, today)
                                onDraftChange(result.draft)
                                result.message?.let { message ->
                                    onFeedback(message, EduPassSnackbarTone.ERROR)
                                }
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Start Time & End Time Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel(text = "Start time", required = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    PickerFieldBox(
                        text = PermissionDateTimeFormatter.formatTime12h(draft.startTime),
                        icon = PermissionFormIcons.Clock,
                        onClick = {
                            openTimePicker(draft.startTime) { picked ->
                                onDraftChange(draft.copy(startTime = picked))
                            }
                        }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel(text = "End time", required = true)
                    Spacer(modifier = Modifier.height(6.dp))
                    PickerFieldBox(
                        text = PermissionDateTimeFormatter.formatTime12h(draft.endTime),
                        icon = PermissionFormIcons.Clock,
                        onClick = {
                            openTimePicker(draft.endTime) { picked ->
                                onDraftChange(draft.copy(endTime = picked))
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Reason / Description
            FieldLabel(text = "Reason / Description", required = true)
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .bringIntoViewRequester(reasonBringIntoView)
                    .background(EduPassFieldBg, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .border(1.dp, EduPassFieldBorder, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (draft.reason.isEmpty()) {
                    Text(
                        text = "Briefly explain why you need this permission...",
                        color = EduPassTextMuted,
                        fontSize = 14.sp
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
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    cursorBrush = SolidColor(EduPassBlue),
                    maxLines = 4
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Organization / Destination
            FieldLabel(text = "Organization / Destination", required = true)
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bringIntoViewRequester(orgBringIntoView)
                    .background(EduPassFieldBg, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .border(1.dp, EduPassFieldBorder, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.organization.isEmpty()) {
                    Text(
                        text = "Company name or event venue",
                        color = EduPassTextMuted,
                        fontSize = 14.sp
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
                    textStyle = TextStyle(color = EduPassTextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(EduPassBlue),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. Contact Details (Optional)
            FieldLabel(text = "Contact Details", optional = true)
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bringIntoViewRequester(contactBringIntoView)
                    .background(EduPassFieldBg, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .border(1.dp, EduPassFieldBorder, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.contactDetails.isEmpty()) {
                    Text(
                        text = "Contact person and phone number",
                        color = EduPassTextMuted,
                        fontSize = 14.sp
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
                    textStyle = TextStyle(color = EduPassTextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(EduPassBlue),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
private fun PickerFieldBox(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(EduPassDimens.ControlCornerRadius))
            .background(EduPassFieldBg)
            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(EduPassDimens.ControlCornerRadius))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = EduPassTextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Image(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Standalone Vector Icons
// ---------------------------------------------------------------------------

private object PermissionFormIcons {
    val ChevronDown: ImageVector = ImageVector.Builder(
        name = "ChevronDown",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 2f
    ) {
        moveTo(6f, 9f)
        lineTo(12f, 15f)
        lineTo(18f, 9f)
    }.build()

    val CheckSelected: ImageVector = ImageVector.Builder(
        name = "CheckSelected",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassBlue),
        strokeLineWidth = 2.4f
    ) {
        moveTo(5f, 12.5f)
        lineTo(10f, 17.5f)
        lineTo(19f, 7.5f)
    }.build()

    val Calendar: ImageVector = ImageVector.Builder(
        name = "CalendarIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(5f, 6f)
        lineTo(19f, 6f)
        curveTo(20.1f, 6f, 21f, 6.9f, 21f, 8f)
        lineTo(21f, 19f)
        curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f)
        lineTo(3f, 8f)
        curveTo(3f, 6.9f, 3.9f, 6f, 5f, 6f)
        close()
        moveTo(3f, 10f)
        lineTo(21f, 10f)
        moveTo(8f, 3f)
        lineTo(8f, 7f)
        moveTo(16f, 3f)
        lineTo(16f, 7f)
    }.build()

    val Clock: ImageVector = ImageVector.Builder(
        name = "ClockIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        stroke = SolidColor(EduPassTextSecondary),
        strokeLineWidth = 1.8f
    ) {
        moveTo(12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        close()
        moveTo(12f, 7f)
        lineTo(12f, 12f)
        lineTo(16f, 14f)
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
        ApplyPermissionScreen(
            permissionTypes = listOf(
                PermissionTypeDto(id = "1", code = "HACKATHON", name = "Hackathon"),
                PermissionTypeDto(id = "2", code = "INTERNSHIP", name = "Internship"),
                PermissionTypeDto(id = "3", code = "OD", name = "On-Duty (OD)")
            ),
            draft = StudentPermissionDraft(
                permissionTypeId = "1",
                permissionTypeCode = "HACKATHON",
                permissionTypeName = "Hackathon"
            )
        )
    }
}
