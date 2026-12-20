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
import androidx.compose.runtime.setValue
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.dashboard.FacultyDashboardScreen
import com.edupass.app.ui.faculty.live.CurrentlyOutsideScreen
import com.edupass.app.ui.faculty.overview.FacultyOverviewScreen
import com.edupass.app.ui.faculty.profile.FacultyProfileScreen
import com.edupass.app.ui.faculty.reports.FacultyReportsScreen
import com.edupass.app.ui.faculty.requests.PermissionRequestsScreen
import com.edupass.app.ui.faculty.requests.ReviewRequestScreen
import com.edupass.app.ui.faculty.sections.SectionOverviewScreen
import com.edupass.app.ui.cr.CrPanelScreen
import com.edupass.app.ui.login.LoginScreen
import com.edupass.app.ui.login.UserRole
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.principal.approvals.PrincipalPendingApprovalsScreen
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestData
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestScreen
import com.edupass.app.ui.principal.dashboard.PrincipalDashboardScreen
import com.edupass.app.ui.principal.live.PrincipalCurrentlyOutsideScreen
import com.edupass.app.ui.principal.notifications.PrincipalNotificationsScreen
import com.edupass.app.ui.principal.profile.PrincipalProfileScreen
import com.edupass.app.ui.principal.reports.PrincipalDepartmentActivityScreen
import com.edupass.app.ui.splash.SplashScreen
import com.edupass.app.ui.student.profile.StudentProfileData
import com.edupass.app.ui.student.profile.StudentProfileScreen
import com.edupass.app.ui.student.dashboard.StudentDashboardScreen
import com.edupass.app.ui.student.notifications.NotificationsScreen
import com.edupass.app.ui.student.passes.DigitalPermissionPassScreen
import com.edupass.app.ui.student.passes.PermissionDetailsScreen
import com.edupass.app.ui.student.permission.ApplyPermissionScreen
import com.edupass.app.ui.student.permission.DocumentUploadScreen
import com.edupass.app.ui.student.permission.RequestReviewScreen
import com.edupass.app.ui.student.requests.MyRequestsScreen
import com.edupass.app.ui.theme.EduPassTheme
import kotlinx.coroutines.delay

enum class Screen {
    Splash,
    Login,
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
                var currentScreen by remember { mutableStateOf(Screen.Splash) }
                var selectedPrincipalRequestId by remember { mutableStateOf("REQ-002") }
                var loggedInStudentRoll by remember { mutableStateOf(CrAssignmentStore.DEFAULT_DEMO_STUDENT_ROLL) }

                // Reactive CR lookup bound directly to the logged-in student roll number.
                val assignedCrSection = CrAssignmentStore.getAssignedSectionForStudent(loggedInStudentRoll)
                val studentRecord = CrAssignmentStore.findStudentByRoll(loggedInStudentRoll)
                val studentDisplayName = studentRecord?.second?.name?.substringBefore(" ") ?: "Arjun"
                val studentFullName = studentRecord?.second?.name ?: "Arjun Kumar"
                val studentInitials = studentFullName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.take(1).uppercase() }
                    .ifEmpty { "ST" }
                val studentSectionLetter = studentRecord?.first ?: CrAssignmentStore.DEFAULT_SECTION
                val studentDetailsLine = "3rd Year \u00B7 ${CrAssignmentStore.DEFAULT_DEPARTMENT} \u00B7 Section $studentSectionLetter"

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
                            currentScreen != Screen.StudentDashBoard &&
                            currentScreen != Screen.FacultyDashboard &&
                            currentScreen != Screen.PrincipalDashboard
                ) {
                    when (currentScreen) {
                        // Student back navigation
                        Screen.Notifications -> currentScreen = Screen.StudentDashBoard
                        Screen.PermissionDetails -> currentScreen = Screen.Passes
                        Screen.ApplyPermission -> currentScreen = Screen.StudentDashBoard
                        Screen.DocumentUpload -> currentScreen = Screen.ApplyPermission
                        Screen.RequestReview -> currentScreen = Screen.DocumentUpload
                        Screen.MyRequests, Screen.Passes, Screen.Profile, Screen.StudentCrPanel -> currentScreen = Screen.StudentDashBoard

                        // Faculty back navigation
                        Screen.FacultySectionOverview,
                        Screen.FacultyPermissionRequests,
                        Screen.FacultyLive,
                        Screen.FacultyProfile,
                        Screen.FacultyOverview,
                        Screen.FacultyReports -> currentScreen = Screen.FacultyDashboard
                        Screen.FacultyReviewRequest -> currentScreen = Screen.FacultyPermissionRequests

                        // Principal back navigation
                        Screen.PrincipalReviewRequest -> currentScreen = Screen.PrincipalPendingApprovals
                        Screen.PrincipalPendingApprovals,
                        Screen.PrincipalCurrentlyOutside,
                        Screen.PrincipalDepartmentActivity,
                        Screen.PrincipalProfile,
                        Screen.PrincipalNotifications -> currentScreen = Screen.PrincipalDashboard

                        else -> currentScreen = Screen.StudentDashBoard
                    }
                }

                when (currentScreen) {
                    Screen.Splash -> {
                        SplashScreen()
                        LaunchedEffect(Unit) {
                            delay(2000)
                            currentScreen = Screen.Login
                        }
                    }

                    Screen.Login -> {
                        LoginScreen(
                            onSignInClick = { collegeId, role ->
                                currentScreen = when {
                                    collegeId.startsWith("HOD", ignoreCase = true) ||
                                    collegeId.contains("principal", ignoreCase = true) ||
                                    collegeId.contains("raman", ignoreCase = true) ||
                                    role == UserRole.PRINCIPAL -> {
                                        Screen.PrincipalDashboard
                                    }
                                    role == UserRole.FACULTY -> Screen.FacultyDashboard
                                    else -> {
                                        loggedInStudentRoll = collegeId.trim()
                                            .uppercase()
                                            .ifEmpty { CrAssignmentStore.DEFAULT_DEMO_STUDENT_ROLL }
                                        Screen.StudentDashBoard
                                    }
                                }
                            }
                        )
                    }

                    Screen.AdminDashboard -> {
                        Text(text = "Admin Dashboard Coming Soon on Web")
                    }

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
                            onNotificationClick = { currentScreen = Screen.Notifications },
                            onApplyPermissionClick = { currentScreen = Screen.ApplyPermission },
                            onMyActivePassClick = { currentScreen = Screen.Passes },
                            onPermissionHistoryClick = { currentScreen = Screen.MyRequests },
                            onRequestsTabClick = { currentScreen = Screen.MyRequests },
                            onPassesTabClick = { currentScreen = Screen.Passes },
                            onProfileTabClick = { currentScreen = Screen.Profile }
                        )
                    }

                    Screen.StudentCrPanel -> {
                        CrPanelScreen(
                            sectionLetter = assignedCrSection,
                            onBackClick = { currentScreen = Screen.StudentDashBoard },
                            onCrRevoked = { currentScreen = Screen.StudentDashBoard }
                        )
                    }

                    Screen.ApplyPermission -> {
                        ApplyPermissionScreen(
                            onBackClick = { currentScreen = Screen.StudentDashBoard },
                            onNotificationClick = { currentScreen = Screen.Notifications },
                            onNextClick = { currentScreen = Screen.DocumentUpload }
                        )
                    }

                    Screen.DocumentUpload -> {
                        DocumentUploadScreen(
                            onBackClick = { currentScreen = Screen.ApplyPermission },
                            onContinueClick = { currentScreen = Screen.RequestReview }
                        )
                    }

                    Screen.RequestReview -> {
                        RequestReviewScreen(
                            onEditDetailsClick = { currentScreen = Screen.ApplyPermission }
                        )
                    }

                    Screen.MyRequests -> {
                        MyRequestsScreen(
                            onNotificationClick = { currentScreen = Screen.Notifications },
                            onBottomNavTabSelected = { index ->
                                when (index) {
                                    0 -> currentScreen = Screen.StudentDashBoard
                                    2 -> currentScreen = Screen.Passes
                                    3 -> currentScreen = Screen.Profile
                                }
                            }
                        )
                    }

                    Screen.Passes -> {
                        DigitalPermissionPassScreen(
                            onBackClick = { currentScreen = Screen.StudentDashBoard },
                            onNotificationClick = { currentScreen = Screen.Notifications },
                            onViewDigitalPassClick = { currentScreen = Screen.PermissionDetails },
                            onBottomNavTabSelected = { index ->
                                when (index) {
                                    0 -> currentScreen = Screen.StudentDashBoard
                                    1 -> currentScreen = Screen.MyRequests
                                    3 -> currentScreen = Screen.Profile
                                }
                            }
                        )
                    }

                    Screen.Profile -> {
                        StudentProfileScreen(
                            profileData = StudentProfileData(
                                name = studentFullName,
                                initials = studentInitials,
                                rollNumber = loggedInStudentRoll,
                                section = studentSectionLetter
                            ),
                            onHomeTabClick = { currentScreen = Screen.StudentDashBoard },
                            onRequestsTabClick = { currentScreen = Screen.MyRequests },
                            onPassesTabClick = { currentScreen = Screen.Passes },
                            onProfileTabClick = { currentScreen = Screen.Profile },
                            onSignOutClick = { currentScreen = Screen.Login },
                            onNotificationPreferencesClick = {
                                Toast.makeText(this@MainActivity, "Notification preferences coming soon", Toast.LENGTH_SHORT).show()
                            },
                            onPrivacySecurityClick = {
                                Toast.makeText(this@MainActivity, "Privacy & security coming soon", Toast.LENGTH_SHORT).show()
                            },
                            onHelpSupportClick = {
                                Toast.makeText(this@MainActivity, "Support contact: support@viit.ac.in", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Screen.Notifications -> {
                        NotificationsScreen(
                            onBackClick = { currentScreen = Screen.StudentDashBoard }
                        )
                    }

                    Screen.PermissionDetails -> {
                        PermissionDetailsScreen(
                            onBackClick = { currentScreen = Screen.Passes },
                            onNotificationClick = { currentScreen = Screen.Notifications }
                        )
                    }

                    Screen.FacultyDashboard -> {
                        FacultyTypography {
                            FacultyDashboardScreen(
                                onPendingRequestsClick = { currentScreen = Screen.FacultyPermissionRequests },
                                onOutsideClick = { currentScreen = Screen.FacultyLive },
                                onReportsClick = { currentScreen = Screen.FacultyReports },
                                onAttentionClick = { currentScreen = Screen.FacultyReviewRequest },
                                onQueueClick = { currentScreen = Screen.FacultyOverview },
                                onHomeTabClick = { currentScreen = Screen.FacultyDashboard },
                                onSectionsTabClick = { currentScreen = Screen.FacultySectionOverview },
                                onLiveTabClick = { currentScreen = Screen.FacultyLive },
                                onProfileTabClick = { currentScreen = Screen.FacultyProfile }
                            )
                        }
                    }

                    Screen.FacultySectionOverview -> {
                        FacultyTypography {
                            SectionOverviewScreen(
                                onSectionClick = { currentScreen = Screen.FacultyPermissionRequests },
                                onHomeTabClick = { currentScreen = Screen.FacultyDashboard },
                                onSectionsTabClick = { currentScreen = Screen.FacultySectionOverview },
                                onLiveTabClick = { currentScreen = Screen.FacultyLive },
                                onProfileTabClick = { currentScreen = Screen.FacultyProfile }
                            )
                        }
                    }

                    Screen.FacultyPermissionRequests -> {
                        FacultyTypography {
                            PermissionRequestsScreen(
                                onRequestClick = { currentScreen = Screen.FacultyReviewRequest },
                                onHomeTabClick = { currentScreen = Screen.FacultyDashboard },
                                onSectionsTabClick = { currentScreen = Screen.FacultySectionOverview },
                                onLiveTabClick = { currentScreen = Screen.FacultyLive },
                                onProfileTabClick = { currentScreen = Screen.FacultyProfile }
                            )
                        }
                    }

                    Screen.FacultyReviewRequest -> {
                        FacultyTypography {
                            ReviewRequestScreen()
                        }
                    }

                    Screen.FacultyLive -> {
                        FacultyTypography {
                            CurrentlyOutsideScreen(
                                onHomeTabClick = { currentScreen = Screen.FacultyDashboard },
                                onSectionsTabClick = { currentScreen = Screen.FacultySectionOverview },
                                onLiveTabClick = { currentScreen = Screen.FacultyLive },
                                onProfileTabClick = { currentScreen = Screen.FacultyProfile }
                            )
                        }
                    }

                    Screen.FacultyOverview -> {
                        FacultyTypography {
                            FacultyOverviewScreen(
                                onOpenQueueClick = { currentScreen = Screen.FacultyPermissionRequests },
                                onRequestClick = { currentScreen = Screen.FacultyReviewRequest }
                            )
                        }
                    }

                    Screen.FacultyReports -> {
                        FacultyTypography {
                            FacultyReportsScreen()
                        }
                    }

                    Screen.FacultyProfile -> {
                        FacultyTypography {
                            FacultyProfileScreen(
                                onSignOutClick = { currentScreen = Screen.Login },
                                onHomeTabClick = { currentScreen = Screen.FacultyDashboard },
                                onSectionsTabClick = { currentScreen = Screen.FacultySectionOverview },
                                onLiveTabClick = { currentScreen = Screen.FacultyLive },
                                onProfileTabClick = { currentScreen = Screen.FacultyProfile }
                            )
                        }
                    }

                    Screen.PrincipalDashboard -> {
                        PrincipalDashboardScreen(
                            onReviewApprovalsClick = { currentScreen = Screen.PrincipalPendingApprovals },
                            onViewLiveClick = { currentScreen = Screen.PrincipalCurrentlyOutside },
                            onDepartmentReportsClick = { currentScreen = Screen.PrincipalDepartmentActivity },
                            onApprovalRulesClick = { currentScreen = Screen.PrincipalProfile },
                            onHomeTabClick = { currentScreen = Screen.PrincipalDashboard },
                            onSectionsTabClick = onPrincipalSectionsUnavailable,
                            onLiveTabClick = { currentScreen = Screen.PrincipalCurrentlyOutside },
                            onProfileTabClick = { currentScreen = Screen.PrincipalProfile }
                        )
                    }

                    Screen.PrincipalPendingApprovals -> {
                        PrincipalPendingApprovalsScreen(
                            onRequestClick = { requestId ->
                                selectedPrincipalRequestId = requestId
                                currentScreen = Screen.PrincipalReviewRequest
                            }
                        )
                    }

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
                                Toast.makeText(this@MainActivity, "Opening $fileName", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Screen.PrincipalCurrentlyOutside -> {
                        PrincipalCurrentlyOutsideScreen(
                            onViewPassClick = { passId ->
                                Toast.makeText(this@MainActivity, "Pass details for $passId", Toast.LENGTH_SHORT).show()
                            },
                            onHomeTabClick = { currentScreen = Screen.PrincipalDashboard },
                            onSectionsTabClick = onPrincipalSectionsUnavailable,
                            onLiveTabClick = { currentScreen = Screen.PrincipalCurrentlyOutside },
                            onProfileTabClick = { currentScreen = Screen.PrincipalProfile }
                        )
                    }

                    Screen.PrincipalDepartmentActivity -> {
                        PrincipalDepartmentActivityScreen(
                            onLiveSnapshotClick = { currentScreen = Screen.PrincipalCurrentlyOutside }
                        )
                    }

                    Screen.PrincipalNotifications -> {
                        PrincipalNotificationsScreen(
                            onHomeNavClick = { currentScreen = Screen.PrincipalDashboard },
                            onMySectionsNavClick = onPrincipalSectionsUnavailable,
                            onLiveNavClick = { currentScreen = Screen.PrincipalCurrentlyOutside },
                            onProfileNavClick = { currentScreen = Screen.PrincipalProfile }
                        )
                    }

                    Screen.PrincipalProfile -> {
                        PrincipalProfileScreen(
                            onNotificationPreferencesClick = { currentScreen = Screen.PrincipalNotifications },
                            onApprovalRulesClick = {
                                Toast.makeText(this@MainActivity, "Approval rules: Department-wide active", Toast.LENGTH_SHORT).show()
                            },
                            onDelegationClick = {
                                Toast.makeText(this@MainActivity, "Delegation settings configured", Toast.LENGTH_SHORT).show()
                            },
                            onHelpSupportClick = {
                                Toast.makeText(this@MainActivity, "Support contact: support@viit.ac.in", Toast.LENGTH_SHORT).show()
                            },
                            onSignOutClick = { currentScreen = Screen.Login },
                            onHomeTabClick = { currentScreen = Screen.PrincipalDashboard },
                            onSectionsTabClick = onPrincipalSectionsUnavailable,
                            onLiveTabClick = { currentScreen = Screen.PrincipalCurrentlyOutside },
                            onProfileTabClick = { currentScreen = Screen.PrincipalProfile }
                        )
                    }
                }
            }
        }
    }
}