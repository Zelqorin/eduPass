
package com.edupass.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.edupass.app.data.repository.AuthRepository
import com.edupass.app.data.repository.AuthResult
import com.edupass.app.data.remote.dto.StudentProfile
import com.edupass.app.ui.cr.CrPanelScreen
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.dashboard.FacultyDashboardScreen
import com.edupass.app.ui.faculty.live.CurrentlyOutsideScreen
import com.edupass.app.ui.faculty.overview.FacultyOverviewScreen
import com.edupass.app.ui.faculty.profile.FacultyProfileScreen
import com.edupass.app.ui.faculty.reports.FacultyReportsScreen
import com.edupass.app.ui.faculty.requests.PermissionRequestsScreen
import com.edupass.app.ui.faculty.requests.ReviewRequestScreen
import com.edupass.app.ui.faculty.sections.SectionOverviewScreen
import com.edupass.app.ui.login.ChangePasswordScreen
import com.edupass.app.ui.login.LoginScreen
import com.edupass.app.ui.principal.approvals.PrincipalPendingApprovalsScreen
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestData
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestScreen
import com.edupass.app.ui.principal.dashboard.PrincipalDashboardScreen
import com.edupass.app.ui.principal.live.PrincipalCurrentlyOutsideScreen
import com.edupass.app.ui.principal.notifications.PrincipalNotificationsScreen
import com.edupass.app.ui.principal.profile.PrincipalProfileScreen
import com.edupass.app.ui.principal.reports.PrincipalDepartmentActivityScreen
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.splash.SplashScreen
import com.edupass.app.ui.student.dashboard.StudentDashboardScreen
import com.edupass.app.ui.student.notifications.NotificationsScreen
import com.edupass.app.ui.student.passes.DigitalPermissionPassScreen
import com.edupass.app.ui.student.passes.PermissionDetailsScreen
import com.edupass.app.ui.student.permission.ApplyPermissionScreen
import com.edupass.app.ui.student.permission.DocumentUploadScreen
import com.edupass.app.ui.student.permission.RequestReviewScreen
import com.edupass.app.ui.student.profile.StudentProfileData
import com.edupass.app.ui.student.profile.StudentProfileScreen
import com.edupass.app.ui.student.requests.MyRequestsScreen
import com.edupass.app.ui.theme.EduPassTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen {
    Splash,
    Login,
    ChangePassword,

    // Student screens
    StudentDashBoard,
    ApplyPermission,
    DocumentUpload,
    RequestReview,
    MyRequests,
    Notifications,
    Passes,
    PermissionDetails,
    Profile,
    StudentCrPanel,

    // Faculty screens
    FacultyDashboard,
    FacultySectionOverview,
    FacultyPermissionRequests,
    FacultyReviewRequest,
    FacultyLive,
    FacultyOverview,
    FacultyReports,
    FacultyProfile,

    // Principal screens
    PrincipalDashboard,
    PrincipalPendingApprovals,
    PrincipalReviewRequest,
    PrincipalCurrentlyOutside,
    PrincipalDepartmentActivity,
    PrincipalProfile,
    PrincipalNotifications,

    // Admin (reserved for future web dashboard)
    AdminDashboard
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EduPassTheme {

                var currentScreen by remember {
                    mutableStateOf(Screen.Splash)
                }

                var selectedPrincipalRequestId by remember {
                    mutableStateOf("REQ-002")
                }

                var loggedInStudentRoll by remember {
                    mutableStateOf(CrAssignmentStore.DEFAULT_DEMO_STUDENT_ROLL)
                }

                // Authentication
                val authRepository = remember { AuthRepository() }
                val coroutineScope = rememberCoroutineScope()

                var isAuthLoading by remember {
                    mutableStateOf(false)
                }

                var authError by remember {
                    mutableStateOf<String?>(null)
                }

                var accessToken by remember {
                    mutableStateOf<String?>(null)
                }

                var loggedInProfile by remember {
                    mutableStateOf<com.edupass.app.data.remote.dto.UserProfile?>(null)
                }
                
                var loggedInStudentProfile by remember {
                    mutableStateOf<com.edupass.app.data.remote.dto.StudentProfile?>(null)
                }

                // Password change
                var isPasswordChanging by remember {
                    mutableStateOf(false)
                }

                var passwordChangeError by remember {
                    mutableStateOf<String?>(null)
                }

                // Reactive CR lookup bound to the logged-in student roll number.
                val assignedCrSection =
                    CrAssignmentStore.getAssignedSectionForStudent(loggedInStudentRoll)

                val studentRecord = CrAssignmentStore.findStudentByRoll(loggedInStudentRoll)
                    
                val studentFullName =
                    loggedInProfile?.full_name
                        ?.takeIf { it.isNotBlank() }
                        ?: studentRecord?.second?.name
                        ?: "Student"
                        
                val studentDisplayName =
                    studentFullName.substringBefore(" ")                    

                val studentInitials = studentFullName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.take(1).uppercase() }
                    .ifEmpty { "ST" }

                val studentSectionLetter =
                    studentRecord?.first ?: CrAssignmentStore.DEFAULT_SECTION

                val academicProfile = loggedInStudentProfile
                
                val studentYear = academicProfile?.semester?.let {
                    when (it) {
                        1, 2 -> "1st Year"
                        3, 4 -> "2nd Year"
                        5, 6 -> "3rd Year"
                        7, 8 -> "4th Year"
                        else -> "Unknown Year"
                    }
                } ?: "Year Unavailable"
                
                val studentDetailsLine = academicProfile?.let {
                    "$studentYear · ${it.department} · Section ${it.section}"
                } ?: "Academic details unavailable"

                val onPrincipalSectionsUnavailable: () -> Unit = {
                    Toast.makeText(
                        this@MainActivity,
                        "Principal sections view will be available in an upcoming update.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                BackHandler(
                    enabled = currentScreen != Screen.Splash &&
                            currentScreen != Screen.Login &&
                            currentScreen != Screen.ChangePassword &&
                            currentScreen != Screen.StudentDashBoard &&
                            currentScreen != Screen.FacultyDashboard &&
                            currentScreen != Screen.PrincipalDashboard
                ) {
                    when (currentScreen) {

                        // Student back navigation
                        Screen.Notifications ->
                            currentScreen = Screen.StudentDashBoard

                        Screen.PermissionDetails ->
                            currentScreen = Screen.Passes

                        Screen.ApplyPermission ->
                            currentScreen = Screen.StudentDashBoard

                        Screen.DocumentUpload ->
                            currentScreen = Screen.ApplyPermission

                        Screen.RequestReview ->
                            currentScreen = Screen.DocumentUpload

                        Screen.MyRequests,
                        Screen.Passes,
                        Screen.Profile,
                        Screen.StudentCrPanel ->
                            currentScreen = Screen.StudentDashBoard

                        // Faculty back navigation
                        Screen.FacultySectionOverview,
                        Screen.FacultyPermissionRequests,
                        Screen.FacultyLive,
                        Screen.FacultyProfile,
                        Screen.FacultyOverview,
                        Screen.FacultyReports ->
                            currentScreen = Screen.FacultyDashboard

                        Screen.FacultyReviewRequest ->
                            currentScreen = Screen.FacultyPermissionRequests

                        // Principal back navigation
                        Screen.PrincipalReviewRequest ->
                            currentScreen = Screen.PrincipalPendingApprovals

                        Screen.PrincipalPendingApprovals,
                        Screen.PrincipalCurrentlyOutside,
                        Screen.PrincipalDepartmentActivity,
                        Screen.PrincipalProfile,
                        Screen.PrincipalNotifications ->
                            currentScreen = Screen.PrincipalDashboard

                        else -> currentScreen = Screen.StudentDashBoard
                    }
                }

                when (currentScreen) {

                    // -----------------------------------------
                    // SPLASH
                    // -----------------------------------------
                    Screen.Splash -> {
                        SplashScreen()

                        LaunchedEffect(Unit) {
                            delay(2000)
                            currentScreen = Screen.Login
                        }
                    }

                    // -----------------------------------------
                    // LOGIN
                    // -----------------------------------------
                    Screen.Login -> {
                        LoginScreen(
                            isLoading = isAuthLoading,
                            errorMessage = authError,
                            onSignInClick = { collegeId, password ->

                                authError = null
                                isAuthLoading = true

                                coroutineScope.launch {

                                    val result = authRepository.login(
                                        collegeId = collegeId,
                                        password = password
                                    )

                                    result.onSuccess { auth ->

                                        accessToken = auth.accessToken
                                        loggedInProfile = auth.profile
                                        loggedInStudentProfile = auth.studentProfile

                                        val role = auth.profile.role
                                            .trim()
                                            .lowercase()

                                        if (role == "student") {
                                            loggedInStudentRoll =
                                                auth.profile.college_id
                                                    .trim()
                                                    .uppercase()
                                        }

                                        if (
                                            auth.mustChangePassword ||
                                            auth.profile.must_change_password
                                        ) {
                                            currentScreen = Screen.ChangePassword
                                        } else {
                                            currentScreen = when (role) {
                                                "student" ->
                                                    Screen.StudentDashBoard

                                                "faculty" ->
                                                    Screen.FacultyDashboard

                                                "hod" -> {
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        "HOD dashboard is not integrated yet.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    Screen.Login
                                                }

                                                "principal" ->
                                                    Screen.PrincipalDashboard

                                                else -> {
                                                    authError =
                                                        "Your account role is not supported."
                                                    Screen.Login
                                                }
                                            }
                                        }

                                    }.onFailure { error ->
                                        authError = error.message
                                            ?: "Login failed. Please try again."
                                    }

                                    isAuthLoading = false
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // CHANGE PASSWORD
                    // -----------------------------------------
                    Screen.ChangePassword -> {
                        ChangePasswordScreen(
                            loading = isPasswordChanging,
                            errorMessage = passwordChangeError,
                            onSubmit = { currentPassword, newPassword ->

                                val token = accessToken

                                if (token == null) {
                                    passwordChangeError =
                                        "Session expired. Please log in again."
                                    currentScreen = Screen.Login
                                } else {

                                    isPasswordChanging = true
                                    passwordChangeError = null

                                    coroutineScope.launch {

                                        val result =
                                            authRepository.changePassword(
                                                accessToken = token,
                                                currentPassword = currentPassword,
                                                newPassword = newPassword
                                            )

                                        result.onSuccess {

                                            loggedInProfile =
                                                loggedInProfile?.copy(
                                                    must_change_password = false
                                                )

                                            val role = loggedInProfile
                                                ?.role
                                                ?.trim()
                                                ?.lowercase()

                                            currentScreen = when (role) {
                                                "student" ->
                                                    Screen.StudentDashBoard

                                                "faculty" ->
                                                    Screen.FacultyDashboard

                                                "hod" -> {
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        "HOD dashboard is not integrated yet.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                    Screen.Login
                                                }

                                                "principal" ->
                                                    Screen.PrincipalDashboard

                                                else -> Screen.Login
                                            }

                                        }.onFailure { error ->
                                            passwordChangeError =
                                                error.message
                                                    ?: "Password change failed."
                                        }

                                        isPasswordChanging = false
                                    }
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // ADMIN
                    // -----------------------------------------
                    Screen.AdminDashboard -> {
                        Text(text = "Admin Dashboard Coming Soon on Web")
                    }

                    // -----------------------------------------
                    // STUDENT DASHBOARD
                    // -----------------------------------------
                    Screen.StudentDashBoard -> {
                        StudentDashboardScreen(
                            studentName = studentDisplayName,
                            studentDetails = studentDetailsLine,
                            assignedCrSection = assignedCrSection,

                            onOpenCrPanelClick = {
                                if (assignedCrSection != null) {
                                    currentScreen = Screen.StudentCrPanel
                                }
                            },

                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },

                            onApplyPermissionClick = {
                                currentScreen = Screen.ApplyPermission
                            },

                            onMyActivePassClick = {
                                currentScreen = Screen.Passes
                            },

                            onPermissionHistoryClick = {
                                currentScreen = Screen.MyRequests
                            },

                            onRequestsTabClick = {
                                currentScreen = Screen.MyRequests
                            },

                            onPassesTabClick = {
                                currentScreen = Screen.Passes
                            },

                            onProfileTabClick = {
                                currentScreen = Screen.Profile
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT CR PANEL
                    // -----------------------------------------
                    Screen.StudentCrPanel -> {
                        CrPanelScreen(
                            sectionLetter = assignedCrSection,
                            onBackClick = {
                                currentScreen = Screen.StudentDashBoard
                            },
                            onCrRevoked = {
                                currentScreen = Screen.StudentDashBoard
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT APPLY PERMISSION
                    // -----------------------------------------
                    Screen.ApplyPermission -> {
                        ApplyPermissionScreen(
                            onBackClick = {
                                currentScreen = Screen.StudentDashBoard
                            },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onNextClick = {
                                currentScreen = Screen.DocumentUpload
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT DOCUMENT UPLOAD
                    // -----------------------------------------
                    Screen.DocumentUpload -> {
                        DocumentUploadScreen(
                            onBackClick = {
                                currentScreen = Screen.ApplyPermission
                            },
                            onContinueClick = {
                                currentScreen = Screen.RequestReview
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT REQUEST REVIEW
                    // -----------------------------------------
                    Screen.RequestReview -> {
                        RequestReviewScreen(
                            onEditDetailsClick = {
                                currentScreen = Screen.ApplyPermission
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT MY REQUESTS
                    // -----------------------------------------
                    Screen.MyRequests -> {
                        MyRequestsScreen(
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onBottomNavTabSelected = { index ->
                                when (index) {
                                    0 -> currentScreen = Screen.StudentDashBoard
                                    2 -> currentScreen = Screen.Passes
                                    3 -> currentScreen = Screen.Profile
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT PASSES
                    // -----------------------------------------
                    Screen.Passes -> {
                        DigitalPermissionPassScreen(
                            onBackClick = {
                                currentScreen = Screen.StudentDashBoard
                            },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onViewDigitalPassClick = {
                                currentScreen = Screen.PermissionDetails
                            },
                            onBottomNavTabSelected = { index ->
                                when (index) {
                                    0 -> currentScreen = Screen.StudentDashBoard
                                    1 -> currentScreen = Screen.MyRequests
                                    3 -> currentScreen = Screen.Profile
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT PROFILE
                    // -----------------------------------------
                    Screen.Profile -> {
                        StudentProfileScreen(
                            profileData = StudentProfileData(
                                name = studentFullName,
                                initials = studentInitials,
                                course = loggedInStudentProfile?.let {
                                    "B.Tech · ${it.department}"
                                } ?: "Course Unavailable",
                                rollNumber = loggedInStudentProfile?.roll_number ?: loggedInStudentRoll,
                                year = studentYear,
                                section = loggedInStudentProfile?.section ?: "Unavailable",
                                semester = loggedInStudentProfile?.semester?.let { "Semester $it" } ?: "Unavailable"
                            ),

                            onHomeTabClick = {
                                currentScreen = Screen.StudentDashBoard
                            },

                            onRequestsTabClick = {
                                currentScreen = Screen.MyRequests
                            },

                            onPassesTabClick = {
                                currentScreen = Screen.Passes
                            },

                            onProfileTabClick = {
                                currentScreen = Screen.Profile
                            },

                            onSignOutClick = {
                                accessToken = null
                                loggedInProfile = null
                                loggedInStudentProfile = null
                                authError = null
                                passwordChangeError = null
                                currentScreen = Screen.Login
                            },

                            onNotificationPreferencesClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Notification preferences coming soon",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },

                            onPrivacySecurityClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Privacy & security coming soon",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },

                            onHelpSupportClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Support contact: support@viit.ac.in",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT NOTIFICATIONS
                    // -----------------------------------------
                    Screen.Notifications -> {
                        NotificationsScreen(
                            onBackClick = {
                                currentScreen = Screen.StudentDashBoard
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT PERMISSION DETAILS
                    // -----------------------------------------
                    Screen.PermissionDetails -> {
                        PermissionDetailsScreen(
                            onBackClick = {
                                currentScreen = Screen.Passes
                            },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            }
                        )
                    }

                    // -----------------------------------------
                    // FACULTY DASHBOARD
                    // -----------------------------------------
                    Screen.FacultyDashboard -> {
                        FacultyTypography {
                            FacultyDashboardScreen(
                                onPendingRequestsClick = {
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onOutsideClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onReportsClick = {
                                    currentScreen = Screen.FacultyReports
                                },
                                onAttentionClick = {
                                    currentScreen = Screen.FacultyReviewRequest
                                },
                                onQueueClick = {
                                    currentScreen = Screen.FacultyOverview
                                },
                                onHomeTabClick = {
                                    currentScreen = Screen.FacultyDashboard
                                },
                                onSectionsTabClick = {
                                    currentScreen = Screen.FacultySectionOverview
                                },
                                onLiveTabClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onProfileTabClick = {
                                    currentScreen = Screen.FacultyProfile
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY SECTION OVERVIEW
                    // -----------------------------------------
                    Screen.FacultySectionOverview -> {
                        FacultyTypography {
                            SectionOverviewScreen(
                                onSectionClick = {
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onHomeTabClick = {
                                    currentScreen = Screen.FacultyDashboard
                                },
                                onSectionsTabClick = {
                                    currentScreen = Screen.FacultySectionOverview
                                },
                                onLiveTabClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onProfileTabClick = {
                                    currentScreen = Screen.FacultyProfile
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY PERMISSION REQUESTS
                    // -----------------------------------------
                    Screen.FacultyPermissionRequests -> {
                        FacultyTypography {
                            PermissionRequestsScreen(
                                onRequestClick = {
                                    currentScreen = Screen.FacultyReviewRequest
                                },
                                onHomeTabClick = {
                                    currentScreen = Screen.FacultyDashboard
                                },
                                onSectionsTabClick = {
                                    currentScreen = Screen.FacultySectionOverview
                                },
                                onLiveTabClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onProfileTabClick = {
                                    currentScreen = Screen.FacultyProfile
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY REVIEW REQUEST
                    // -----------------------------------------
                    Screen.FacultyReviewRequest -> {
                        FacultyTypography {
                            ReviewRequestScreen()
                        }
                    }

                    // -----------------------------------------
                    // FACULTY LIVE
                    // -----------------------------------------
                    Screen.FacultyLive -> {
                        FacultyTypography {
                            CurrentlyOutsideScreen(
                                onHomeTabClick = {
                                    currentScreen = Screen.FacultyDashboard
                                },
                                onSectionsTabClick = {
                                    currentScreen = Screen.FacultySectionOverview
                                },
                                onLiveTabClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onProfileTabClick = {
                                    currentScreen = Screen.FacultyProfile
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY OVERVIEW
                    // -----------------------------------------
                    Screen.FacultyOverview -> {
                        FacultyTypography {
                            FacultyOverviewScreen(
                                onOpenQueueClick = {
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onRequestClick = {
                                    currentScreen = Screen.FacultyReviewRequest
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY REPORTS
                    // -----------------------------------------
                    Screen.FacultyReports -> {
                        FacultyTypography {
                            FacultyReportsScreen()
                        }
                    }

                    // -----------------------------------------
                    // FACULTY PROFILE
                    // -----------------------------------------
                    Screen.FacultyProfile -> {
                        FacultyTypography {
                            FacultyProfileScreen(
                                onSignOutClick = {
                                    accessToken = null
                                    loggedInProfile = null
                                    authError = null
                                    currentScreen = Screen.Login
                                },
                                onHomeTabClick = {
                                    currentScreen = Screen.FacultyDashboard
                                },
                                onSectionsTabClick = {
                                    currentScreen = Screen.FacultySectionOverview
                                },
                                onLiveTabClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onProfileTabClick = {
                                    currentScreen = Screen.FacultyProfile
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // PRINCIPAL / HOD DASHBOARD
                    // -----------------------------------------
                    Screen.PrincipalDashboard -> {
                        PrincipalDashboardScreen(
                            onReviewApprovalsClick = {
                                currentScreen = Screen.PrincipalPendingApprovals
                            },
                            onViewLiveClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onDepartmentReportsClick = {
                                currentScreen = Screen.PrincipalDepartmentActivity
                            },
                            onApprovalRulesClick = {
                                currentScreen = Screen.PrincipalProfile
                            },
                            onHomeTabClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onSectionsTabClick = onPrincipalSectionsUnavailable,
                            onLiveTabClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onProfileTabClick = {
                                currentScreen = Screen.PrincipalProfile
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL PENDING APPROVALS
                    // -----------------------------------------
                    Screen.PrincipalPendingApprovals -> {
                        PrincipalPendingApprovalsScreen(
                            onRequestClick = { requestId ->
                                selectedPrincipalRequestId = requestId
                                currentScreen = Screen.PrincipalReviewRequest
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL REVIEW REQUEST
                    // -----------------------------------------
                    Screen.PrincipalReviewRequest -> {
                        val reviewData = remember(selectedPrincipalRequestId) {
                            when (selectedPrincipalRequestId) {

                                "REQ-001" -> PrincipalReviewRequestData(
                                    studentName = "Riya Shah",
                                    rollNumber = "22CSE1012",
                                    type = "Workshop",
                                    date = "19 Jun 2025"
                                )

                                "REQ-003" -> PrincipalReviewRequestData(
                                    studentName = "Meera Iyer",
                                    rollNumber = "22CSE1088",
                                    type = "Medical",
                                    date = "18 Jun 2025"
                                )

                                else -> PrincipalReviewRequestData()
                            }
                        }

                        PrincipalReviewRequestScreen(
                            data = reviewData,
                            onDocumentClick = { fileName ->
                                Toast.makeText(
                                    this@MainActivity,
                                    "Opening $fileName",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL CURRENTLY OUTSIDE
                    // -----------------------------------------
                    Screen.PrincipalCurrentlyOutside -> {
                        PrincipalCurrentlyOutsideScreen(
                            onViewPassClick = { passId ->
                                Toast.makeText(
                                    this@MainActivity,
                                    "Pass details for $passId",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onHomeTabClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onSectionsTabClick = onPrincipalSectionsUnavailable,
                            onLiveTabClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onProfileTabClick = {
                                currentScreen = Screen.PrincipalProfile
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL DEPARTMENT ACTIVITY
                    // -----------------------------------------
                    Screen.PrincipalDepartmentActivity -> {
                        PrincipalDepartmentActivityScreen(
                            onLiveSnapshotClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL NOTIFICATIONS
                    // -----------------------------------------
                    Screen.PrincipalNotifications -> {
                        PrincipalNotificationsScreen(
                            onHomeNavClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onMySectionsNavClick = onPrincipalSectionsUnavailable,
                            onLiveNavClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onProfileNavClick = {
                                currentScreen = Screen.PrincipalProfile
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL PROFILE
                    // -----------------------------------------
                    Screen.PrincipalProfile -> {
                        PrincipalProfileScreen(
                            onNotificationPreferencesClick = {
                                currentScreen = Screen.PrincipalNotifications
                            },
                            onApprovalRulesClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Approval rules: Department-wide active",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onDelegationClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Delegation settings configured",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onHelpSupportClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Support contact: support@viit.ac.in",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onSignOutClick = {
                                accessToken = null
                                loggedInProfile = null
                                authError = null
                                currentScreen = Screen.Login
                            },
                            onHomeTabClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onSectionsTabClick = onPrincipalSectionsUnavailable,
                            onLiveTabClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onProfileTabClick = {
                                currentScreen = Screen.PrincipalProfile
                            }
                        )
                    }
                }
            }
        }
    }
}
