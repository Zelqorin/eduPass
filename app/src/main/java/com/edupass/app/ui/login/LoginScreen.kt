package com.edupass.app.ui.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
<<<<<<< HEAD
import androidx.compose.foundation.layout.ime
=======
import androidx.compose.foundation.layout.imePadding
>>>>>>> dbdf0c4 (redesigned login page and changed the error messages)
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.R
import com.edupass.app.ui.theme.EduPassBlue
import com.edupass.app.ui.theme.EduPassCardBorder
import com.edupass.app.ui.theme.EduPassFieldBg
import com.edupass.app.ui.theme.EduPassFieldBorder
import com.edupass.app.ui.theme.EduPassInfoBg
import com.edupass.app.ui.theme.EduPassInfoBorder
import com.edupass.app.ui.theme.EduPassNavy
import com.edupass.app.ui.theme.EduPassRed
import com.edupass.app.ui.theme.EduPassScreenBg
import com.edupass.app.ui.theme.EduPassTextMuted
import com.edupass.app.ui.theme.EduPassTextPrimary
import com.edupass.app.ui.theme.EduPassTextSecondary
import com.edupass.app.ui.theme.EduPassTheme
import com.edupass.app.ui.theme.EduPassWhite

enum class UserRole(val displayName: String) {
    STUDENT("Student"),
    FACULTY("Faculty"),
    HOD("HOD"),
    PRINCIPAL("Principal")
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onErrorDismiss: () -> Unit = {},
    onSignInClick: (collegeId: String, password: String, role: UserRole) -> Unit = { _, _, _ -> }
) {
    var collegeId by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var selectedRole by rememberSaveable { mutableStateOf(UserRole.STUDENT) }

    val focusManager = LocalFocusManager.current
    val passwordFocusRequester = remember { FocusRequester() }

    val canSubmit = !isLoading && collegeId.isNotBlank() && password.isNotBlank()

    fun submitLogin() {
        if (!canSubmit) return
        focusManager.clearFocus()
        onSignInClick(collegeId.trim(), password, selectedRole)
    }

    val collegeIdPlaceholder = if (selectedRole == UserRole.STUDENT) {
        "e.g. 22CSE1047"
    } else {
        "Enter your College ID"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EduPassScreenBg)
<<<<<<< HEAD
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
=======
>>>>>>> dbdf0c4 (redesigned login page and changed the error messages)
    ) {
        // Subtle curved header backdrop using the original EduPass palette
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            val w = size.width
            val h = size.height
            val curvePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                quadraticTo(w * 0.5f, h * 1.02f, 0f, h * 0.72f)
                close()
            }
            drawPath(
                path = curvePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        EduPassInfoBorder.copy(alpha = 0.65f),
                        EduPassInfoBg.copy(alpha = 0.45f)
                    )
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 1. Centered Brand Identity Header
            BrandHeader()

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Main Sign-In Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = EduPassWhite),
                border = BorderStroke(1.dp, EduPassCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "Welcome back",
                        color = EduPassNavy,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Select your role and enter your details.",
                        color = EduPassTextSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )

                    // Animated Error Banner
                    AnimatedVisibility(
                        visible = !errorMessage.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorBanner(message = errorMessage.orEmpty())
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Step 1: Role Selector (2x2 grid with icons)
                    FieldLabel(label = "Sign in as")
                    Spacer(modifier = Modifier.height(8.dp))
                    RoleSelectorGrid(
                        selectedRole = selectedRole,
                        enabled = !isLoading,
                        onRoleSelected = { role ->
                            selectedRole = role
                            if (errorMessage != null) onErrorDismiss()
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Step 2: College ID Field
                    FieldLabel(label = "College ID")
                    Spacer(modifier = Modifier.height(6.dp))
                    LoginTextField(
                        value = collegeId,
                        onValueChange = {
                            collegeId = it
                            if (errorMessage != null) onErrorDismiss()
                        },
                        placeholder = collegeIdPlaceholder,
                        leadingIcon = LoginIcons.UserBadge,
                        isError = !errorMessage.isNullOrBlank(),
                        enabled = !isLoading,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { passwordFocusRequester.requestFocus() }
                        ),
                        trailingContent = if (collegeId.isNotEmpty() && !isLoading) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button
                                        ) {
                                            collegeId = ""
                                            if (errorMessage != null) onErrorDismiss()
                                        }
                                        .semantics { contentDescription = "Clear College ID" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = LoginIcons.ClearCircle,
                                        contentDescription = null,
                                        tint = EduPassTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            null
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Step 3: Password Field with visibility toggle
                    FieldLabel(label = "Password")
                    Spacer(modifier = Modifier.height(6.dp))
                    LoginTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (errorMessage != null) onErrorDismiss()
                        },
                        placeholder = "Enter your password",
                        leadingIcon = LoginIcons.Lock,
                        isError = !errorMessage.isNullOrBlank(),
                        enabled = !isLoading,
                        modifier = Modifier.focusRequester(passwordFocusRequester),
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (canSubmit) submitLogin() else focusManager.clearFocus()
                            }
                        ),
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button
                                    ) { passwordVisible = !passwordVisible }
                                    .semantics {
                                        contentDescription = if (passwordVisible) {
                                            "Hide password"
                                        } else {
                                            "Show password"
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        LoginIcons.EyeOff
                                    } else {
                                        LoginIcons.Eye
                                    },
                                    contentDescription = null,
                                    tint = if (passwordVisible) EduPassBlue else EduPassTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Primary Action Button
                    val buttonBg by animateColorAsState(
                        targetValue = when {
                            isLoading -> EduPassBlue
                            canSubmit -> EduPassBlue
                            else -> EduPassBlue.copy(alpha = 0.56f)
                        },
                        animationSpec = tween(180),
                        label = "loginButtonBg"
                    )

                    Button(
                        enabled = canSubmit,
                        onClick = { submitLogin() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonBg,
                            contentColor = EduPassWhite,
                            disabledContainerColor = buttonBg,
                            disabledContentColor = EduPassWhite.copy(alpha = 0.92f)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.2.dp,
                                    color = EduPassWhite,
                                    trackColor = EduPassWhite.copy(alpha = 0.25f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Signing in...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "Sign in as ${selectedRole.displayName}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = LoginIcons.ArrowRight,
                                    contentDescription = null,
                                    tint = EduPassWhite.copy(
                                        alpha = if (canSubmit) 1f else 0.92f
                                    ),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Helpful Footer Banner
            HelpNoteBanner(
                text = "Need help signing in? Contact your department or campus admin.",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Screen Components
// ---------------------------------------------------------------------------

@Composable
private fun BrandHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = EduPassWhite,
            border = BorderStroke(1.dp, EduPassCardBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.drawable.ic_edupass_logo),
                    contentDescription = "EduPass VIIT Crest",
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = EduPassNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp
                    )
                ) {
                    append("Edu")
                }
                withStyle(
                    SpanStyle(
                        color = EduPassBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp
                    )
                ) {
                    append("Pass")
                }
            },
            lineHeight = 32.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "VIIT · Campus Permission Portal",
            color = EduPassTextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FieldLabel(label: String) {
    Text(
        text = label,
        color = EduPassNavy,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun ErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EduPassRed.copy(alpha = 0.08f))
            .border(1.dp, EduPassRed.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(EduPassRed.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = LoginIcons.AlertCircle,
                contentDescription = "Error",
                tint = EduPassRed,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = message,
            color = EduPassRed,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            isError -> EduPassRed.copy(alpha = 0.7f)
            isFocused -> EduPassBlue
            else -> EduPassFieldBorder
        },
        animationSpec = tween(150),
        label = "fieldBorderColor"
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (isFocused) EduPassWhite else EduPassFieldBg,
        animationSpec = tween(150),
        label = "fieldBgColor"
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            isError -> EduPassRed
            isFocused -> EduPassBlue
            else -> EduPassTextMuted
        },
        animationSpec = tween(150),
        label = "fieldIconTint"
    )

    val borderWidth = if (isFocused || isError) 1.5.dp else 1.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = if (trailingContent != null) 8.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = EduPassTextMuted,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
                textStyle = TextStyle(
                    color = if (enabled) EduPassTextPrimary else EduPassTextSecondary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                visualTransformation = visualTransformation,
                singleLine = true,
                cursorBrush = SolidColor(EduPassBlue)
            )
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(4.dp))
            trailingContent()
        }
    }
}

@Composable
private fun RoleSelectorGrid(
    selectedRole: UserRole,
    enabled: Boolean,
    onRoleSelected: (UserRole) -> Unit
) {
    val roles = UserRole.entries
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        roles.chunked(2).forEach { rowRoles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowRoles.forEach { role ->
                    RoleOptionCard(
                        role = role,
                        isSelected = role == selectedRole,
                        enabled = enabled,
                        onClick = { onRoleSelected(role) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowRoles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    role: UserRole,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) EduPassInfoBg else EduPassFieldBg,
        animationSpec = tween(150),
        label = "roleBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) EduPassBlue else EduPassFieldBorder,
        animationSpec = tween(150),
        label = "roleBorder"
    )
    val chipBg by animateColorAsState(
        targetValue = if (isSelected) EduPassBlue else EduPassWhite,
        animationSpec = tween(150),
        label = "roleChipBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) EduPassWhite else EduPassTextSecondary,
        animationSpec = tween(150),
        label = "roleIconTint"
    )

    val roleIcon = when (role) {
        UserRole.STUDENT -> LoginIcons.StudentCap
        UserRole.FACULTY -> LoginIcons.Briefcase
        UserRole.HOD -> LoginIcons.Building
        UserRole.PRINCIPAL -> LoginIcons.Shield
    }

    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bgColor)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(enabled = enabled, role = Role.RadioButton) { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(chipBg, CircleShape)
                .border(
                    width = if (isSelected) 0.dp else 1.dp,
                    color = if (isSelected) Color.Transparent else EduPassCardBorder,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = roleIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = role.displayName,
            color = EduPassNavy,
            fontSize = 13.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(EduPassBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LoginIcons.Check,
                    contentDescription = "Selected",
                    tint = EduPassWhite,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

@Composable
private fun HelpNoteBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EduPassInfoBg)
            .border(1.dp, EduPassInfoBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(1.5.dp, EduPassBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "i",
                color = EduPassBlue,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = EduPassTextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

// ---------------------------------------------------------------------------
// Minimal Stroke Vector Icons (zero extra library dependencies)
// ---------------------------------------------------------------------------

private object LoginIcons {
    val UserBadge: ImageVector by lazy {
        ImageVector.Builder(
            name = "UserBadge",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Head circle
                moveTo(12f, 4.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 4.5f)
                // Shoulders arc
                moveTo(5.5f, 19.5f)
                curveTo(5.5f, 15.9f, 8.4f, 13.5f, 12f, 13.5f)
                curveTo(15.6f, 13.5f, 18.5f, 15.9f, 18.5f, 19.5f)
            }
        }.build()
    }

    val Lock: ImageVector by lazy {
        ImageVector.Builder(
            name = "Lock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Body rounded rect
                moveTo(7f, 11f)
                lineTo(17f, 11f)
                quadTo(19f, 11f, 19f, 13f)
                lineTo(19f, 18f)
                quadTo(19f, 20f, 17f, 20f)
                lineTo(7f, 20f)
                quadTo(5f, 20f, 5f, 18f)
                lineTo(5f, 13f)
                quadTo(5f, 11f, 7f, 11f)
                close()
                // Shackle
                moveTo(8f, 11f)
                lineTo(8f, 8f)
                arcTo(4f, 4f, 0f, false, true, 16f, 8f)
                lineTo(16f, 11f)
            }
        }.build()
    }

    val Eye: ImageVector by lazy {
        ImageVector.Builder(
            name = "Eye",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 12f)
                curveTo(4.7f, 7.6f, 8.1f, 5.5f, 12f, 5.5f)
                curveTo(15.9f, 5.5f, 19.3f, 7.6f, 21.5f, 12f)
                curveTo(19.3f, 16.4f, 15.9f, 18.5f, 12f, 18.5f)
                curveTo(8.1f, 18.5f, 4.7f, 16.4f, 2.5f, 12f)
                close()
                moveTo(12f, 9.2f)
                arcTo(2.8f, 2.8f, 0f, true, true, 11.99f, 9.2f)
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy {
        ImageVector.Builder(
            name = "EyeOff",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(10.6f, 6.2f)
                curveTo(11.1f, 6.1f, 11.5f, 6f, 12f, 6f)
                curveTo(15.9f, 6f, 19.3f, 8f, 21.5f, 12f)
                curveTo(20.6f, 13.7f, 19.4f, 15.1f, 18f, 16.2f)
                moveTo(14.3f, 17.8f)
                curveTo(13.6f, 17.9f, 12.8f, 18f, 12f, 18f)
                curveTo(8.1f, 18f, 4.7f, 16f, 2.5f, 12f)
                curveTo(3.6f, 9.9f, 5.1f, 8.2f, 6.9f, 7.1f)
                moveTo(9.9f, 9.9f)
                arcTo(3f, 3f, 0f, false, false, 14.1f, 14.1f)
            }
        }.build()
    }

    val ClearCircle: ImageVector by lazy {
        ImageVector.Builder(
            name = "ClearCircle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(9f, 9f)
                lineTo(15f, 15f)
                moveTo(15f, 9f)
                lineTo(9f, 15f)
            }
        }.build()
    }

    val ArrowRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "ArrowRight",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
                moveTo(13f, 6f)
                lineTo(19f, 12f)
                lineTo(13f, 18f)
            }
        }.build()
    }

    val AlertCircle: ImageVector by lazy {
        ImageVector.Builder(
            name = "AlertCircle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 6f)
                lineTo(12f, 13f)
                moveTo(12f, 17f)
                lineTo(12f, 17.5f)
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder(
            name = "Check",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }.build()
    }

    val StudentCap: ImageVector by lazy {
        ImageVector.Builder(
            name = "StudentCap",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 9.5f)
                lineTo(12f, 5f)
                lineTo(21.5f, 9.5f)
                lineTo(12f, 14f)
                close()
                moveTo(6.5f, 11.6f)
                lineTo(6.5f, 16f)
                curveTo(6.5f, 17.6f, 9f, 19f, 12f, 19f)
                curveTo(15f, 19f, 17.5f, 17.6f, 17.5f, 16f)
                lineTo(17.5f, 11.6f)
                moveTo(21.5f, 9.5f)
                lineTo(21.5f, 15f)
            }
        }.build()
    }

    val Briefcase: ImageVector by lazy {
        ImageVector.Builder(
            name = "Briefcase",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 8f)
                lineTo(19f, 8f)
                quadTo(20.5f, 8f, 20.5f, 9.5f)
                lineTo(20.5f, 17.5f)
                quadTo(20.5f, 19f, 19f, 19f)
                lineTo(5f, 19f)
                quadTo(3.5f, 19f, 3.5f, 17.5f)
                lineTo(3.5f, 9.5f)
                quadTo(3.5f, 8f, 5f, 8f)
                close()
                moveTo(9f, 8f)
                lineTo(9f, 6.2f)
                quadTo(9f, 5f, 10.2f, 5f)
                lineTo(13.8f, 5f)
                quadTo(15f, 5f, 15f, 6.2f)
                lineTo(15f, 8f)
                moveTo(3.5f, 13f)
                lineTo(20.5f, 13f)
            }
        }.build()
    }

    val Building: ImageVector by lazy {
        ImageVector.Builder(
            name = "Building",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f)
                lineTo(20f, 20f)
                moveTo(6f, 20f)
                lineTo(6f, 6f)
                quadTo(6f, 4.5f, 7.5f, 4.5f)
                lineTo(16.5f, 4.5f)
                quadTo(18f, 4.5f, 18f, 6f)
                lineTo(18f, 20f)
                moveTo(10f, 9f)
                lineTo(10.01f, 9f)
                moveTo(14f, 9f)
                lineTo(14.01f, 9f)
                moveTo(10f, 13f)
                lineTo(10.01f, 13f)
                moveTo(14f, 13f)
                lineTo(14.01f, 13f)
                moveTo(10.5f, 20f)
                lineTo(10.5f, 16.5f)
                lineTo(13.5f, 16.5f)
                lineTo(13.5f, 20f)
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder(
            name = "Shield",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                lineTo(19.5f, 6.5f)
                lineTo(19.5f, 11.8f)
                curveTo(19.5f, 16.2f, 16.3f, 19.3f, 12f, 20.8f)
                curveTo(7.7f, 19.3f, 4.5f, 16.2f, 4.5f, 11.8f)
                lineTo(4.5f, 6.5f)
                close()
                moveTo(9f, 12f)
                lineTo(11f, 14f)
                lineTo(15f, 9.8f)
            }
        }.build()
    }
}

@Preview(showBackground = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun LoginScreenPreview() {
    EduPassTheme {
        LoginScreen()
    }
}

@Preview(showBackground = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun LoginScreenErrorPreview() {
    EduPassTheme {
        LoginScreen(errorMessage = "Id or password is incorrect")
    }
}
