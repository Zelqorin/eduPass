package com.edupass.app.ui.login

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
    PRINCIPAL("Principal"),
    CR("Class Representative")
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onSignInClick: (collegeId: String, password: String) -> Unit = { _, _ -> },
    onCollegeAccountClick: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {}
) {
    var collegeId by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var selectedRole by rememberSaveable { mutableStateOf(UserRole.STUDENT) }
    var rememberMe by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EduPassScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top Header Card
        TopBrandBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        // 2. Greeting Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = "Welcome back",
                color = EduPassNavy,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Sign in to manage campus permissions.",
                color = EduPassTextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )
        }

        // 3. Main Form Card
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
                    .padding(16.dp)
            ) {
                Text(
                    text = "Sign in",
                    color = EduPassNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(14.dp))

                // College ID
                InputFieldLabel(label = "College ID")
                Spacer(modifier = Modifier.height(6.dp))
                LoginInputField(
                    value = collegeId,
                    onValueChange = { collegeId = it },
                    placeholder = "e.g. 22CSE1047",
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                )
                if (selectedRole == UserRole.STUDENT) {
                    Spacer(modifier = Modifier.height(6.dp))
                    StudentDemoQuickPickRow(
                        selectedRoll = collegeId.trim(),
                        onPickRoll = { roll -> collegeId = roll }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Password
                InputFieldLabel(label = "Password")
                Spacer(modifier = Modifier.height(6.dp))
                LoginInputField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Enter your password",
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    onImeAction = { focusManager.clearFocus() }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Role Selector (2x2 grid)
                InputFieldLabel(label = "Sign in as")
                Spacer(modifier = Modifier.height(8.dp))
                RoleSelectorGrid(
                    selectedRole = selectedRole,
                    onRoleSelected = { selectedRole = it }
                )
                
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Remember Me & Forgot Password
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { rememberMe = !rememberMe }
                    ) {
                        CustomCheckbox(checked = rememberMe)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Remember me",
                            color = EduPassTextSecondary,
                            fontSize = 13.sp
                        )
                    }

                    Text(
                        text = "Forgot password?",
                        color = EduPassNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onForgotPasswordClick() }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Button
                Button(
                    enabled = !isLoading,
                    onClick = {
                        focusManager.clearFocus()
                        onSignInClick(collegeId, password)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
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
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = EduPassWhite
                            )
                        } else {
                            Text("Sign in", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("→", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                          }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Secondary Button
                OutlinedButton(
                    onClick = { onCollegeAccountClick() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EduPassCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EduPassWhite,
                        contentColor = EduPassBlue
                    )
                ) {
                    Text(
                        text = "Sign in with College Account",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = EduPassBlue
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Bottom Security Notice Banner
        InfoBanner(
            text = "Your credentials are protected by VIIT.",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ---------------------------------------------------------------------------
// Reusable Screen Components
// ---------------------------------------------------------------------------

@Composable
private fun TopBrandBar(modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EduPassWhite),
        border = BorderStroke(1.dp, EduPassCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_edupass_logo),
                contentDescription = "VIIT Crest",
                modifier = Modifier.size(38.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "EduPass",
                    color = EduPassNavy,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "VIIT",
                    color = EduPassTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun StudentDemoQuickPickRow(
    selectedRoll: String,
    onPickRoll: (String) -> Unit
) {
    val quickPicks = remember {
        listOf(
            "Arjun" to "22CSE1047",
            "Riya" to "22CSE1012",
            "Kiran" to "22CSE1088",
            "Sanya" to "22CSE1055"
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Demo:",
            color = EduPassTextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        quickPicks.forEach { (firstName, roll) ->
            val isPicked = selectedRoll.equals(roll, ignoreCase = true)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isPicked) EduPassInfoBg else EduPassFieldBg)
                    .border(
                        1.dp,
                        if (isPicked) EduPassBlue else EduPassFieldBorder,
                        RoundedCornerShape(50)
                    )
                    .clickable { onPickRoll(roll) }
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$firstName \u00B7 ${roll.takeLast(4)}",
                    color = if (isPicked) EduPassBlue else EduPassTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (isPicked) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun InputFieldLabel(label: String) {
    Text(
        text = label,
        color = EduPassNavy,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun LoginInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onImeAction: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(EduPassFieldBg, RoundedCornerShape(12.dp))
            .border(1.dp, EduPassFieldBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = EduPassTextMuted,
                fontSize = 14.sp
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                color = EduPassTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Normal
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction() }
            ),
            visualTransformation = visualTransformation,
            singleLine = true,
            cursorBrush = SolidColor(EduPassBlue)
        )
    }
}


@Composable
private fun RoleSelectorGrid(
    selectedRole: UserRole,
    onRoleSelected: (UserRole) -> Unit
) {
    val roles = UserRole.entries
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        roles.chunked(2).forEach { rowRoles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowRoles.forEach { role ->
                    RoleOptionButton(
                        role = role,
                        isSelected = role == selectedRole,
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
private fun RoleOptionButton(
    role: UserRole,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) EduPassBlue else EduPassFieldBg
    val borderColor = if (isSelected) EduPassBlue else EduPassFieldBorder
    val textColor = if (isSelected) EduPassWhite else EduPassNavy

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioIndicator(isSelected = isSelected)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = role.displayName,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun RadioIndicator(isSelected: Boolean) {
    val outerColor = if (isSelected) EduPassWhite else EduPassTextMuted
    Box(
        modifier = Modifier
            .size(14.dp)
            .border(1.5.dp, outerColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(EduPassWhite, CircleShape)
            )
        }
    }
}

@Composable
private fun CustomCheckbox(checked: Boolean) {
    val borderColor = if (checked) EduPassBlue else EduPassTextMuted
    val bgColor = if (checked) EduPassBlue else EduPassWhite

    Box(
        modifier = Modifier
            .size(16.dp)
            .background(bgColor, RoundedCornerShape(4.dp))
            .border(1.2.dp, borderColor, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Text(
                text = "✓",
                color = EduPassWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(EduPassInfoBg, RoundedCornerShape(16.dp))
            .border(1.dp, EduPassInfoBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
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
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                color = EduPassTextSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Preview(showBackground = true, device = "spec:width=390dp,height=844dp,dpi=420")
@Composable
fun LoginScreenPreview() {
    EduPassTheme {
        LoginScreen()
    }
}