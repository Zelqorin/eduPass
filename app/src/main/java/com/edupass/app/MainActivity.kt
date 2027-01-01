
package com.edupass.app

import android.content.ActivityNotFoundException
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import android.Manifest
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.edupass.app.ui.components.LocalUnreadNotificationCount
import com.edupass.app.ui.components.ServerWakeupDialog
import com.edupass.app.data.auth.PersistedSession
import com.edupass.app.data.auth.SessionManager
import com.edupass.app.data.auth.SessionRestoreResult
import com.edupass.app.data.fcm.FcmTokenManager
import com.edupass.app.data.remote.ApiClient
import com.edupass.app.data.remote.ServerWakeupManager
import com.edupass.app.data.remote.dto.ActivePassDto
import com.edupass.app.data.remote.dto.CrRequestDto
import com.edupass.app.data.remote.dto.CrSectionSummaryDto
import com.edupass.app.data.remote.dto.CrStatusDto
import com.edupass.app.data.remote.dto.FacultyDashboardDto
import com.edupass.app.data.remote.dto.FacultyOutsideStudentDto
import com.edupass.app.data.remote.dto.HodDashboardDto
import com.edupass.app.data.remote.dto.FacultyProfileDto
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.data.remote.dto.FacultySectionDto
import com.edupass.app.data.remote.dto.FacultySectionStudentDto
import com.edupass.app.data.remote.dto.NotificationDto
import com.edupass.app.data.remote.dto.PermissionCreateRequest
import com.edupass.app.data.remote.dto.PermissionRequestDto
import com.edupass.app.data.remote.dto.PermissionTypeDto
import com.edupass.app.data.remote.dto.PrincipalDashboardDto
import com.edupass.app.data.remote.dto.PrincipalDepartmentActivityDto
import com.edupass.app.data.remote.dto.PrincipalOutsideStudentDto
import com.edupass.app.data.remote.dto.PrincipalProfileDto
import com.edupass.app.data.remote.dto.PrincipalRequestDetailDto
import com.edupass.app.data.remote.dto.PrincipalRequestSummaryDto
import com.edupass.app.data.remote.dto.StudentProfile
import com.edupass.app.data.repository.AuthRepository
import com.edupass.app.data.repository.AuthResult
import com.edupass.app.data.repository.CrNotAssignedException
import com.edupass.app.data.repository.CrRepository
import com.edupass.app.data.repository.FacultyRepository
import com.edupass.app.data.repository.HodRepository
import com.edupass.app.data.repository.NotificationRepository
import com.edupass.app.data.repository.PrincipalRepository
import com.edupass.app.data.repository.RequestUnavailableException
import com.edupass.app.data.repository.SessionExpiredException
import com.edupass.app.data.repository.StudentPermissionRepository
import com.edupass.app.ui.cr.CrPanelScreen
import com.edupass.app.ui.faculty.FacultyFormatters
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.dashboard.FacultyDashboardScreen
import com.edupass.app.ui.faculty.live.CurrentlyOutsideScreen
import com.edupass.app.ui.faculty.notifications.FacultyNotificationsScreen
import com.edupass.app.ui.faculty.overview.FacultyOverviewScreen
import com.edupass.app.ui.faculty.profile.FacultyProfileScreen
import com.edupass.app.ui.faculty.reports.FacultyReportsScreen
import com.edupass.app.ui.faculty.requests.FacultyRequestFilter
import com.edupass.app.ui.faculty.requests.PermissionRequestsScreen
import com.edupass.app.ui.faculty.requests.ReviewRequestScreen
import com.edupass.app.ui.faculty.requests.cleanSectionDisplayName
import com.edupass.app.ui.faculty.sections.MAX_CRS_PER_SECTION
import com.edupass.app.ui.faculty.sections.SectionOverviewScreen
import com.edupass.app.ui.hod.HodPortal
import com.edupass.app.ui.login.ChangePasswordScreen
import com.edupass.app.ui.login.LoginScreen
import com.edupass.app.ui.login.UserRole
import com.edupass.app.ui.principal.approvals.PrincipalPendingApprovalsScreen
import com.edupass.app.ui.principal.approvals.PrincipalQueueFilter
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestScreen
import com.edupass.app.ui.principal.dashboard.PrincipalDashboardScreen
import com.edupass.app.ui.principal.live.PrincipalCurrentlyOutsideScreen
import com.edupass.app.ui.principal.notifications.PrincipalNotificationsScreen
import com.edupass.app.ui.principal.profile.PrincipalProfileData
import com.edupass.app.ui.principal.profile.PrincipalProfileScreen
import com.edupass.app.ui.principal.reports.PrincipalDepartmentActivityScreen
import com.edupass.app.ui.shared.CrAssignmentStore
import com.edupass.app.ui.splash.SplashScreen
import com.edupass.app.ui.student.dashboard.RecentRequest
import com.edupass.app.ui.student.dashboard.RequestIconType
import com.edupass.app.ui.student.dashboard.RequestStatus
import com.edupass.app.ui.student.dashboard.StudentDashboardScreen
import com.edupass.app.ui.student.notifications.NotificationsScreen
import com.edupass.app.ui.student.passes.DigitalPassData
import com.edupass.app.ui.notifications.NotificationNavigator
import com.edupass.app.ui.student.passes.DigitalPermissionPassScreen
import com.edupass.app.ui.student.passes.PermissionDetailsScreen
import com.edupass.app.ui.student.passes.PermissionPassDetails
import com.edupass.app.ui.student.passes.activePassStatusLabel
import com.edupass.app.ui.student.passes.formatPassValidityDate
import com.edupass.app.ui.student.passes.isPassCurrentlyActive
import com.edupass.app.ui.student.permission.ApplicantIdentity
import com.edupass.app.ui.student.permission.ApplyPermissionScreen
import com.edupass.app.ui.student.permission.DocumentUploadScreen
import com.edupass.app.ui.student.permission.PermissionDateTimeFormatter
import com.edupass.app.ui.student.permission.RequestReviewData
import com.edupass.app.ui.student.permission.RequestReviewScreen
import com.edupass.app.ui.student.permission.StudentPermissionDraft
import com.edupass.app.ui.student.permission.StudentRequestDetailScreen
import com.edupass.app.ui.student.permission.normalizeDraftDatesForToday
import com.edupass.app.ui.student.permission.readDocumentAsBase64
import com.edupass.app.ui.student.profile.StudentProfileData
import com.edupass.app.ui.student.profile.StudentProfileScreen
import com.edupass.app.ui.student.requests.MyRequestsScreen
import com.edupass.app.ui.student.requests.PermissionRequestItem
import com.edupass.app.ui.student.requests.RequestFilterStatus
import com.edupass.app.ui.theme.EduPassTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.HttpException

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
    StudentRequestDetail,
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
    FacultyNotifications,

    // HOD screens
    HodDashboard,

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

    private val TAG_FCM = "MainActivityFCM"

    // Callback set from Compose side to handle notification taps on warm start
    var onNotificationTapReceived: ((Intent) -> Unit)? = null

    private fun hasNotificationTapExtra(intent: Intent): Boolean {
        return intent.getBooleanExtra("from_notification", false) ||
            intent.getStringExtra("click_action") == "NOTIFICATIONS" ||
            !intent.getStringExtra("request_id").isNullOrBlank()
    }

    // Notification permission launcher (Android 13+). Registered in onCreate
    // before setContent so registration happens while the Activity is CREATED
    // (before STARTED). Calling registerForActivityResult from inside Compose
    // content after the Activity has started throws IllegalStateException.
    private lateinit var notificationPermissionLauncher: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Register the notification permission ActivityResult launcher here,
        // before setContent. registerForActivityResult must be called while the
        // Activity is still CREATED (before STARTED). Registering it from
        // inside Compose content (after the Activity has reached RESUMED)
        // throws IllegalStateException: LifecycleOwners must call register
        // before they are STARTED.
        notificationPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            val prefs = getSharedPreferences("edupass_notifications", Context.MODE_PRIVATE)
            if (!granted) {
                prefs.edit().putBoolean("permission_denied", true).apply()
                Log.d(TAG_FCM, "Notification permission denied; notifications will not be displayed.")
            } else {
                prefs.edit().putBoolean("permission_denied", false).apply()
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val intent = intent
        val notificationEventType = intent.getStringExtra("event_type")
        val notificationRequestId = intent.getStringExtra("request_id")
        val navigateFromNotification = hasNotificationTapExtra(intent)

        val sessionManager = SessionManager.get(applicationContext)
        ApiClient.attachSessionManager(sessionManager)

        setContent {
            EduPassTheme(darkTheme = false) {

                var selectedPrincipalRequestId by remember {
                    mutableStateOf("REQ-002")
                }

                var loggedInStudentRoll by remember {
                    mutableStateOf(CrAssignmentStore.DEFAULT_DEMO_STUDENT_ROLL)
                }

                // Authentication
                val authRepository = remember { AuthRepository() }
                val coroutineScope = rememberCoroutineScope()

                val openSupportEmail: () -> Unit = {
                    val supportEmail = "viitsmartpass@gmail.com"
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$supportEmail"))
                    try {
                        startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            this@MainActivity,
                            "No email app found. Contact: $supportEmail",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                // FCM token manager
                val fcmTokenManager = remember { FcmTokenManager.get(this) }

                // Notification permission launcher is registered as an
                // Activity property in onCreate (before setContent) and reused
                // here via the notificationPermissionLauncher property.

                var isAuthLoading by remember {
                    mutableStateOf(false)
                }

                var authError by remember {
                    mutableStateOf<String?>(null)
                }

                var accessToken by remember {
                    mutableStateOf<String?>(null)
                }

                var navigateToNotifications by remember {
                    mutableStateOf(false)
                }

                // Pending notification tap data preserved through session restoration and login
                var pendingNotificationEventType by remember {
                    mutableStateOf(if (navigateFromNotification) notificationEventType else null)
                }
                var pendingNotificationRequestId by remember {
                    mutableStateOf(if (navigateFromNotification) notificationRequestId else null)
                }
                var pendingNotificationNavigate by remember {
                    mutableStateOf(navigateFromNotification)
                }

                var isSessionRestoring by remember {
                    mutableStateOf(true)
                }

                var currentScreen by remember {
                    mutableStateOf(Screen.Splash)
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

                // Student permission workflow state
                val studentPermissionRepository = remember { StudentPermissionRepository() }

                var permissionTypes by remember { mutableStateOf<List<PermissionTypeDto>>(emptyList()) }
                var isLoadingPermissionTypes by remember { mutableStateOf(false) }
                var permissionTypesError by remember { mutableStateOf<String?>(null) }

                var permissionDraft by remember { mutableStateOf(StudentPermissionDraft()) }
                var isSubmittingPermission by remember { mutableStateOf(false) }
                var submitPermissionError by remember { mutableStateOf<String?>(null) }

                var recentRequests by remember { mutableStateOf<List<RecentRequest>>(emptyList()) }
                var isLoadingRecentRequests by remember { mutableStateOf(false) }
                var recentRequestsError by remember { mutableStateOf<String?>(null) }

                var myRequests by remember { mutableStateOf<List<PermissionRequestItem>>(emptyList()) }
                var isLoadingMyRequests by remember { mutableStateOf(false) }
                var myRequestsError by remember { mutableStateOf<String?>(null) }
                var myRequestsSearchQuery by remember { mutableStateOf("") }
                var myRequestsFilter by remember { mutableStateOf<RequestFilterStatus?>(RequestFilterStatus.PENDING) }

                // Student request detail state (for viewing a specific request from MyRequests or notification tap)
                var selectedStudentRequestId by remember { mutableStateOf<String?>(null) }
                var studentRequestDetail by remember { mutableStateOf<PermissionRequestDto?>(null) }
                var isLoadingStudentRequestDetail by remember { mutableStateOf(false) }
                var isStudentRequestDetailUnavailable by remember { mutableStateOf(false) }
                var studentRequestDetailError by remember { mutableStateOf<String?>(null) }
                var studentRequestDetailReturnScreen by remember { mutableStateOf(Screen.MyRequests) }
                var permissionDetailsReturnScreen by remember { mutableStateOf(Screen.Passes) }

                var activePasses by remember { mutableStateOf<List<ActivePassDto>>(emptyList()) }
                var isLoadingPasses by remember { mutableStateOf(false) }
                var passesError by remember { mutableStateOf<String?>(null) }
                var selectedPassRequestId by remember { mutableStateOf<String?>(null) }

                var qrToken by remember { mutableStateOf<String?>(null) }
                var isLoadingQr by remember { mutableStateOf(false) }
                var qrError by remember { mutableStateOf<String?>(null) }

                // Real CR Workspace state (backed by GET /api/v1/cr/*)
                val crRepository = remember { CrRepository() }
                var studentCrStatus by remember { mutableStateOf<CrStatusDto?>(null) }
                var crSectionSummary by remember { mutableStateOf<CrSectionSummaryDto?>(null) }
                var crRequests by remember { mutableStateOf<List<CrRequestDto>>(emptyList()) }
                var isLoadingCrPanel by remember { mutableStateOf(false) }
                var crPanelError by remember { mutableStateOf<String?>(null) }

                fun resetStudentWorkflowState() {
                    permissionTypes = emptyList()
                    permissionTypesError = null
                    permissionDraft = StudentPermissionDraft()
                    isSubmittingPermission = false
                    submitPermissionError = null
                    recentRequests = emptyList()
                    recentRequestsError = null
                    myRequests = emptyList()
                    myRequestsError = null
                    myRequestsSearchQuery = ""
                    myRequestsFilter = RequestFilterStatus.PENDING
                    selectedStudentRequestId = null
                    studentRequestDetail = null
                    isLoadingStudentRequestDetail = false
                    isStudentRequestDetailUnavailable = false
                    studentRequestDetailError = null
                    studentRequestDetailReturnScreen = Screen.MyRequests
                    permissionDetailsReturnScreen = Screen.Passes
                    activePasses = emptyList()
                    passesError = null
                    selectedPassRequestId = null
                    qrToken = null
                    qrError = null
                    studentCrStatus = null
                    crSectionSummary = null
                    crRequests = emptyList()
                    isLoadingCrPanel = false
                    crPanelError = null
                }

                // Faculty workflow state
                val facultyRepository = remember { FacultyRepository() }

                var facultyProfile by remember { mutableStateOf<FacultyProfileDto?>(null) }
                var facultyDashboard by remember { mutableStateOf<FacultyDashboardDto?>(null) }
                var isLoadingFacultyDashboard by remember { mutableStateOf(false) }
                var facultyDashboardError by remember { mutableStateOf<String?>(null) }

                var facultySections by remember { mutableStateOf<List<FacultySectionDto>>(emptyList()) }
                var isLoadingFacultySections by remember { mutableStateOf(false) }
                var facultySectionsError by remember { mutableStateOf<String?>(null) }
                var selectedFacultySection by remember { mutableStateOf<FacultySectionDto?>(null) }

                // Faculty Assign CR real roster & mutation state
                var selectedCrSectionId by remember { mutableStateOf<String?>(null) }
                var facultySectionStudents by remember { mutableStateOf<List<FacultySectionStudentDto>>(emptyList()) }
                var isLoadingFacultySectionStudents by remember { mutableStateOf(false) }
                var facultySectionStudentsError by remember { mutableStateOf<String?>(null) }
                var facultySectionStudentsLoadToken by remember { mutableStateOf(0) }
                var isMutatingCr by remember { mutableStateOf(false) }
                var mutatingCrStudentId by remember { mutableStateOf<String?>(null) }
                var crFeedbackMessage by remember { mutableStateOf<String?>(null) }
                var crFeedbackIsWarning by remember { mutableStateOf(false) }

                var facultyRequests by remember { mutableStateOf<List<FacultyRequestSummaryDto>>(emptyList()) }
                var isLoadingFacultyRequests by remember { mutableStateOf(false) }
                var facultyRequestsError by remember { mutableStateOf<String?>(null) }
                var facultyRequestSearch by remember { mutableStateOf("") }
                var facultyRequestFilter by remember { mutableStateOf<FacultyRequestFilter?>(FacultyRequestFilter.PENDING) }
                var facultyRequestsSelectedTab by remember { mutableStateOf(0) }
                var facultyRequestsLoadToken by remember { mutableStateOf(0) }

                var selectedFacultyRequestId by remember { mutableStateOf<String?>(null) }
                var facultyRequestDetail by remember { mutableStateOf<FacultyRequestDetailDto?>(null) }
                var isLoadingFacultyDetail by remember { mutableStateOf(false) }
                var facultyDetailError by remember { mutableStateOf<String?>(null) }
                var isSubmittingFacultyDecision by remember { mutableStateOf(false) }
                var facultyDecisionError by remember { mutableStateOf<String?>(null) }

                var facultyOutsideStudents by remember { mutableStateOf<List<FacultyOutsideStudentDto>>(emptyList()) }
                var isLoadingFacultyOutside by remember { mutableStateOf(false) }
                var facultyOutsideError by remember { mutableStateOf<String?>(null) }

                val notificationRepository = remember { NotificationRepository() }
                var unreadNotificationCount by remember { mutableIntStateOf(0) }
                var facultyNotifications by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
                var isLoadingFacultyNotifications by remember { mutableStateOf(false) }
                var isClearingFacultyNotifications by remember { mutableStateOf(false) }
                var facultyNotificationsError by remember { mutableStateOf<String?>(null) }
                var facultyNotificationsLoadToken by remember { mutableStateOf(0) }
                var facultyNotificationsReturnScreen by remember { mutableStateOf(Screen.FacultyDashboard) }

                fun resetFacultyWorkflowState() {
                    facultyProfile = null
                    facultyDashboard = null
                    facultyDashboardError = null
                    facultySections = emptyList()
                    facultySectionsError = null
                    selectedFacultySection = null
                    selectedCrSectionId = null
                    facultySectionStudents = emptyList()
                    isLoadingFacultySectionStudents = false
                    facultySectionStudentsError = null
                    facultySectionStudentsLoadToken = 0
                    isMutatingCr = false
                    mutatingCrStudentId = null
                    crFeedbackMessage = null
                    crFeedbackIsWarning = false
                    facultyRequests = emptyList()
                    facultyRequestsError = null
                    facultyRequestSearch = ""
                    facultyRequestFilter = FacultyRequestFilter.PENDING
                    facultyRequestsSelectedTab = 0
                    facultyRequestsLoadToken = 0
                    selectedFacultyRequestId = null
                    facultyRequestDetail = null
                    facultyDetailError = null
                    isSubmittingFacultyDecision = false
                    facultyDecisionError = null
                    facultyOutsideStudents = emptyList()
                    facultyOutsideError = null
                    facultyNotifications = emptyList()
                    isLoadingFacultyNotifications = false
                    isClearingFacultyNotifications = false
                    facultyNotificationsError = null
                    facultyNotificationsLoadToken = 0
                    facultyNotificationsReturnScreen = Screen.FacultyDashboard
                }

                // HOD workflow state
                val hodRepository = remember { HodRepository() }

                var hodDashboard by remember { mutableStateOf<HodDashboardDto?>(null) }
                var isLoadingHodDashboard by remember { mutableStateOf(false) }
                var hodError by remember { mutableStateOf<String?>(null) }

                // HOD requests & decision state (isolated from Faculty state)
                var hodRequests by remember { mutableStateOf<List<FacultyRequestSummaryDto>>(emptyList()) }
                var isLoadingHodRequests by remember { mutableStateOf(false) }
                var hodRequestsError by remember { mutableStateOf<String?>(null) }
                var hodRequestDetail by remember { mutableStateOf<FacultyRequestDetailDto?>(null) }
                var isLoadingHodDetail by remember { mutableStateOf(false) }
                var hodDetailError by remember { mutableStateOf<String?>(null) }
                var isSubmittingHodDecision by remember { mutableStateOf(false) }
                var hodDecisionError by remember { mutableStateOf<String?>(null) }

                // HOD department activity state
                var hodDeptActivity by remember { mutableStateOf<PrincipalDepartmentActivityDto?>(null) }
                var isLoadingHodDeptActivity by remember { mutableStateOf(false) }
                var hodDeptActivityError by remember { mutableStateOf<String?>(null) }

                // HOD notification / deep-link state
                var selectedHodRequestId by remember { mutableStateOf<String?>(null) }
                var pendingHodOpenRequests by remember { mutableStateOf(false) }

                fun resetHodWorkflowState() {
                    hodDashboard = null
                    isLoadingHodDashboard = false
                    hodError = null
                    hodRequests = emptyList()
                    isLoadingHodRequests = false
                    hodRequestsError = null
                    hodRequestDetail = null
                    isLoadingHodDetail = false
                    hodDetailError = null
                    isSubmittingHodDecision = false
                    hodDecisionError = null
                    hodDeptActivity = null
                    isLoadingHodDeptActivity = false
                    hodDeptActivityError = null
                    selectedHodRequestId = null
                    pendingHodOpenRequests = false
                }

                // Principal workflow state
                val principalRepository = remember { PrincipalRepository() }

                var principalProfile by remember { mutableStateOf<PrincipalProfileDto?>(null) }
                var principalDashboard by remember { mutableStateOf<PrincipalDashboardDto?>(null) }
                var isLoadingPrincipalDashboard by remember { mutableStateOf(false) }
                var principalDashboardError by remember { mutableStateOf<String?>(null) }

                var principalRequests by remember { mutableStateOf<List<PrincipalRequestSummaryDto>>(emptyList()) }
                var isLoadingPrincipalRequests by remember { mutableStateOf(false) }
                var principalRequestsError by remember { mutableStateOf<String?>(null) }
                var principalQueueFilter by remember { mutableStateOf(PrincipalQueueFilter.AWAITING_PRINCIPAL) }
                var principalSearchQuery by remember { mutableStateOf("") }

                var principalRequestDetail by remember { mutableStateOf<PrincipalRequestDetailDto?>(null) }
                var isLoadingPrincipalDetail by remember { mutableStateOf(false) }
                var principalDetailError by remember { mutableStateOf<String?>(null) }
                var isSubmittingPrincipalDecision by remember { mutableStateOf(false) }
                var principalDecisionError by remember { mutableStateOf<String?>(null) }

                var principalOutsideStudents by remember { mutableStateOf<List<PrincipalOutsideStudentDto>>(emptyList()) }
                var isLoadingPrincipalOutside by remember { mutableStateOf(false) }
                var principalOutsideError by remember { mutableStateOf<String?>(null) }

                var principalDeptActivity by remember { mutableStateOf<PrincipalDepartmentActivityDto?>(null) }
                var isLoadingPrincipalActivity by remember { mutableStateOf(false) }
                var principalActivityError by remember { mutableStateOf<String?>(null) }
                var principalActivityDeptId by remember { mutableStateOf<String?>(null) }
                var principalActivityMonth by remember { mutableStateOf<String?>(null) }
                var principalNotificationsReturnScreen by remember { mutableStateOf(Screen.PrincipalDashboard) }

                fun resetPrincipalWorkflowState() {
                    principalProfile = null
                    principalDashboard = null
                    principalDashboardError = null
                    principalRequests = emptyList()
                    principalRequestsError = null
                    principalQueueFilter = PrincipalQueueFilter.AWAITING_PRINCIPAL
                    principalSearchQuery = ""
                    principalRequestDetail = null
                    principalDetailError = null
                    isSubmittingPrincipalDecision = false
                    principalDecisionError = null
                    principalOutsideStudents = emptyList()
                    principalOutsideError = null
                    principalDeptActivity = null
                    principalActivityError = null
                    principalActivityDeptId = null
                    principalActivityMonth = null
                    principalNotificationsReturnScreen = Screen.PrincipalDashboard
                }

                fun applySessionToMemory(session: PersistedSession) {
                    accessToken = session.accessToken
                    loggedInProfile = session.profile
                    loggedInStudentProfile = session.studentProfile
                    if (session.profile.role.equals("student", ignoreCase = true)) {
                        loggedInStudentRoll = session.profile.college_id.trim().uppercase()
                    }
                    fcmTokenManager.setAccessToken(session.accessToken)
                }

                fun clearInMemorySessionAndWorkflows() {
                    accessToken = null
                    loggedInProfile = null
                    loggedInStudentProfile = null
                    loggedInStudentRoll = ""
                    unreadNotificationCount = 0
                    authError = null
                    passwordChangeError = null
                    resetStudentWorkflowState()
                    resetFacultyWorkflowState()
                    resetPrincipalWorkflowState()
                    resetHodWorkflowState()
                }

                fun performLogout(resetWorkflows: () -> Unit = {}) {
                    val currentAccessToken = accessToken
                    val currentFcmToken = fcmTokenManager.getCurrentToken()
                    sessionManager.clearSessionSync()
                    pendingNotificationEventType = null
                    pendingNotificationRequestId = null
                    pendingNotificationNavigate = false
                    navigateToNotifications = false
                    accessToken = null
                    loggedInProfile = null
                    loggedInStudentProfile = null
                    loggedInStudentRoll = ""
                    unreadNotificationCount = 0
                    authError = null
                    passwordChangeError = null
                    resetWorkflows()
                    currentScreen = Screen.Login

                    coroutineScope.launch {
                        if (currentAccessToken != null && currentFcmToken != null) {
                            fcmTokenManager.unregister(currentAccessToken)
                        } else {
                            fcmTokenManager.clear()
                        }
                    }
                }

                // Keep in-memory accessToken in sync when OkHttp refreshes tokens transparently.
                LaunchedEffect(sessionManager) {
                    sessionManager.currentSession.collect { session ->
                        if (session != null && accessToken != null && session.accessToken != accessToken) {
                            accessToken = session.accessToken
                            loggedInProfile = session.profile
                            fcmTokenManager.setAccessToken(session.accessToken)
                        }
                    }
                }

                // Redirect to login only on unrecoverable auth failure (e.g. revoked refresh token).
                LaunchedEffect(sessionManager) {
                    sessionManager.unrecoverableAuthFailure.collect {
                        if (currentScreen != Screen.Splash && currentScreen != Screen.Login) {
                            clearInMemorySessionAndWorkflows()
                            Toast.makeText(
                                this@MainActivity,
                                "Session expired. Please sign in again.",
                                Toast.LENGTH_LONG
                            ).show()
                            currentScreen = Screen.Login
                        }
                    }
                }

                fun handleSessionExpiredIfNeeded(error: Throwable): Boolean {
                    if (error is SessionExpiredException) {
                        // Only force logout when SessionManager confirmed no recoverable session remains.
                        // Transient refresh failures (e.g. offline/5xx) keep the stored session intact.
                        if (sessionManager.currentSession.value == null) {
                            clearInMemorySessionAndWorkflows()
                            Toast.makeText(
                                this@MainActivity,
                                error.message ?: "Session expired. Please sign in again.",
                                Toast.LENGTH_LONG
                            ).show()
                            currentScreen = Screen.Login
                            return true
                        }
                    }
                    return false
                }

                fun mapToRecentRequest(dto: PermissionRequestDto): RecentRequest {
                    val typeName = dto.permission_types?.name?.trim()?.takeIf { it.isNotBlank() } ?: "Permission"
                    val typeCode = dto.permission_types?.code?.trim()?.uppercase().orEmpty()
                    val iconType = when {
                        typeCode.contains("INTERNSHIP") -> RequestIconType.INTERNSHIP
                        typeCode.contains("HACKATHON") -> RequestIconType.HACKATHON
                        typeCode.contains("MEDICAL") || typeCode.contains("EMERGENCY") -> RequestIconType.MEDICAL
                        typeCode == "OD" || typeCode.contains("ON_DUTY") -> RequestIconType.ON_DUTY
                        typeCode.contains("WORKSHOP") || typeCode.contains("SEMINAR") -> RequestIconType.WORKSHOP
                        else -> RequestIconType.GENERAL
                    }
                    val status = when (dto.status.lowercase()) {
                        "approved", "completed" -> RequestStatus.APPROVED
                        "rejected", "cancelled" -> RequestStatus.REJECTED
                        else -> RequestStatus.PENDING
                    }
                    return RecentRequest(
                        id = dto.id,
                        title = typeName,
                        timeSlot = PermissionDateTimeFormatter.formatIsoRecentRequestSchedule(dto.start_at, dto.end_at),
                        status = status,
                        iconType = iconType
                    )
                }

                fun mapToRequestItem(dto: PermissionRequestDto): PermissionRequestItem {
                    val typeName = dto.permission_types?.name?.trim()?.takeIf { it.isNotBlank() } ?: "Permission"
                    val category = (dto.permission_types?.code ?: typeName).replace("_", " ").uppercase()
                    val organizationOrDestination = dto.organization_name?.trim()?.takeIf { it.isNotBlank() }
                        ?: dto.destination?.trim()?.takeIf { it.isNotBlank() }
                        ?: "Campus / Off-Campus"
                    return PermissionRequestItem(
                        id = dto.id,
                        category = category,
                        title = typeName,
                        destination = organizationOrDestination,
                        dateTime = PermissionDateTimeFormatter.formatIsoRangeCompact(dto.start_at, dto.end_at),
                        status = RequestFilterStatus.fromApi(dto.status)
                    )
                }

                fun loadPermissionTypes() {
                    val token = accessToken ?: return
                    isLoadingPermissionTypes = true
                    permissionTypesError = null
                    coroutineScope.launch {
                        val result = studentPermissionRepository.getPermissionTypes(token)
                        result.onSuccess { types ->
                            permissionTypes = types
                            if (permissionDraft.permissionTypeId.isBlank() && types.isNotEmpty()) {
                                permissionDraft = permissionDraft.withPermissionType(types.first())
                            }
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                permissionTypesError = err.message ?: "Unable to load permission types."
                            }
                        }
                        isLoadingPermissionTypes = false
                    }
                }

                fun loadRecentRequests() {
                    val token = accessToken ?: return
                    isLoadingRecentRequests = true
                    recentRequestsError = null
                    coroutineScope.launch {
                        val result = studentPermissionRepository.getMyPermissions(token, limit = 3)
                        result.onSuccess { list ->
                            recentRequests = list.map(::mapToRecentRequest)
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                recentRequestsError = err.message ?: "Unable to load recent requests."
                            }
                        }
                        isLoadingRecentRequests = false
                    }
                }

                fun loadMyRequests(
                    statusFilter: RequestFilterStatus? = myRequestsFilter,
                    query: String = myRequestsSearchQuery
                ) {
                    val token = accessToken ?: return
                    isLoadingMyRequests = true
                    myRequestsError = null
                    coroutineScope.launch {
                        val result = studentPermissionRepository.getMyPermissions(
                            accessToken = token,
                            status = statusFilter?.apiValue,
                            search = query.trim().ifBlank { null }
                        )
                        result.onSuccess { list ->
                            myRequests = list.map(::mapToRequestItem)
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                myRequestsError = err.message ?: "Unable to load permission history."
                            }
                        }
                        isLoadingMyRequests = false
                    }
                }

                fun isAuthenticatedStudent(): Boolean =
                    accessToken != null &&
                        loggedInProfile?.role?.equals("student", ignoreCase = true) == true &&
                        loggedInProfile?.must_change_password != true

                fun loadActivePasses() {
                    val token = accessToken ?: return
                    isLoadingPasses = true
                    passesError = null
                    coroutineScope.launch {
                        val result = studentPermissionRepository.getActivePasses(token)
                        result.onSuccess { passes ->
                            activePasses = passes
                            if (selectedPassRequestId == null && passes.isNotEmpty()) {
                                selectedPassRequestId = passes.first().request_id
                            }
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                passesError = err.message ?: "Unable to load active passes."
                            }
                        }
                        isLoadingPasses = false
                    }
                }

                fun loadStudentRequestDetail(requestId: String) {
                    if (!isAuthenticatedStudent()) return
                    val token = accessToken ?: return
                    val cleanId = requestId.trim()
                    if (cleanId.isEmpty()) {
                        selectedStudentRequestId = null
                        studentRequestDetail = null
                        isLoadingStudentRequestDetail = false
                        isStudentRequestDetailUnavailable = true
                        studentRequestDetailError = "This permission request identifier is missing or invalid."
                        return
                    }
                    selectedStudentRequestId = cleanId
                    isLoadingStudentRequestDetail = true
                    isStudentRequestDetailUnavailable = false
                    studentRequestDetailError = null
                    coroutineScope.launch {
                        val result = studentPermissionRepository.getPermissionDetail(token, cleanId)
                        if (selectedStudentRequestId != cleanId || !isAuthenticatedStudent()) {
                            return@launch
                        }
                        result.onSuccess { dto ->
                            studentRequestDetail = dto
                            isStudentRequestDetailUnavailable = false
                            studentRequestDetailError = null
                            if (dto.status.equals("approved", ignoreCase = true) &&
                                activePasses.none { it.request_id == dto.id } &&
                                !isLoadingPasses
                            ) {
                                loadActivePasses()
                            }
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                isStudentRequestDetailUnavailable = err is RequestUnavailableException
                                studentRequestDetailError = err.message ?: "Unable to load request details."
                            }
                        }
                        isLoadingStudentRequestDetail = false
                    }
                }

                fun openStudentRequestDetail(
                    requestId: String?,
                    returnTo: Screen = Screen.MyRequests
                ) {
                    if (!isAuthenticatedStudent()) return
                    val cleanId = requestId?.trim()
                    studentRequestDetailReturnScreen = returnTo
                    studentRequestDetail = null
                    studentRequestDetailError = null
                    isStudentRequestDetailUnavailable = false
                    currentScreen = Screen.StudentRequestDetail
                    if (cleanId.isNullOrEmpty()) {
                        selectedStudentRequestId = null
                        isLoadingStudentRequestDetail = false
                        isStudentRequestDetailUnavailable = true
                        studentRequestDetailError = "This permission request identifier is missing or invalid."
                    } else {
                        loadStudentRequestDetail(cleanId)
                    }
                }

                fun loadQrToken(requestId: String) {
                    val token = accessToken ?: return
                    isLoadingQr = true
                    qrError = null
                    qrToken = null
                    coroutineScope.launch {
                        val result = studentPermissionRepository.getQrToken(token, requestId)
                        if (selectedPassRequestId != requestId) {
                            return@launch
                        }
                        result.onSuccess { response ->
                            qrToken = response.qr_token
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                qrError = err.message ?: "Unable to generate QR token."
                            }
                        }
                        isLoadingQr = false
                    }
                }

                // Initialize Firebase Cloud Messaging on app start
                LaunchedEffect(Unit) {
                    fcmTokenManager.initialize(accessToken)

                    // Request notification permission on Android 13+ (API 33+)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val prefs = getSharedPreferences("edupass_notifications", Context.MODE_PRIVATE)
                        val previouslyDenied = prefs.getBoolean("permission_denied", false)

                        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            if (!previouslyDenied) {
                                notificationPermissionLauncher.launch(
                                    android.Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                            // If previously denied, do not re-prompt. The user can
                            // enable notifications from system settings.
                        }
                    }
                }

                fun loadStudentCrData(refreshStatus: Boolean = true) {
                    val token = accessToken ?: return
                    isLoadingCrPanel = true
                    crPanelError = null
                    coroutineScope.launch {
                        var isActiveCr = loggedInStudentProfile?.is_cr == true
                        if (refreshStatus) {
                            crRepository.getStatus(token).onSuccess { status ->
                                studentCrStatus = status
                                isActiveCr = status.is_cr
                            }.onFailure { err ->
                                if (handleSessionExpiredIfNeeded(err)) {
                                    isLoadingCrPanel = false
                                    return@launch
                                }
                            }
                        }
                        if (!isActiveCr) {
                            crSectionSummary = null
                            crRequests = emptyList()
                            isLoadingCrPanel = false
                            return@launch
                        }
                        val secResult = crRepository.getSection(token)
                        secResult.onSuccess { summary ->
                            crSectionSummary = summary
                        }.onFailure { err ->
                            when {
                                handleSessionExpiredIfNeeded(err) -> {
                                    isLoadingCrPanel = false
                                    return@launch
                                }
                                err is CrNotAssignedException -> {
                                    studentCrStatus = CrStatusDto(is_cr = false)
                                    crSectionSummary = null
                                    crRequests = emptyList()
                                    isLoadingCrPanel = false
                                    return@launch
                                }
                                else -> {
                                    crPanelError = err.message ?: "Unable to load section details."
                                }
                            }
                        }
                        crRepository.getRequests(token).onSuccess { list ->
                            crRequests = list
                        }.onFailure { err ->
                            if (err is CrNotAssignedException) {
                                studentCrStatus = CrStatusDto(is_cr = false)
                                crSectionSummary = null
                                crRequests = emptyList()
                            } else if (!handleSessionExpiredIfNeeded(err) && crPanelError == null) {
                                crPanelError = err.message ?: "Unable to load permission letters."
                            }
                        }
                        isLoadingCrPanel = false
                    }
                }

                fun refreshUnreadNotificationCount() {
                    val token = accessToken ?: return
                    coroutineScope.launch {
                        notificationRepository.getNotifications(
                            accessToken = token,
                            page = 1,
                            pageSize = 50
                        ).onSuccess { list ->
                            unreadNotificationCount = list.count { !it.is_read }
                        }
                    }
                }

                val isStudentSession = accessToken != null &&
                    loggedInProfile?.role?.equals("student", ignoreCase = true) == true &&
                    loggedInProfile?.must_change_password != true

                LaunchedEffect(isStudentSession) {
                    if (isStudentSession) {
                        loadPermissionTypes()
                        loadRecentRequests()
                        loadActivePasses()
                        loadStudentCrData(refreshStatus = true)
                        refreshUnreadNotificationCount()
                    }
                }

                LaunchedEffect(currentScreen, isStudentSession) {
                    if (isStudentSession) {
                        when (currentScreen) {
                            Screen.StudentDashBoard -> {
                                loadRecentRequests()
                                loadStudentCrData(refreshStatus = true)
                                refreshUnreadNotificationCount()
                            }
                            Screen.StudentCrPanel -> loadStudentCrData(refreshStatus = true)
                            Screen.MyRequests -> loadMyRequests()
                            Screen.Passes -> loadActivePasses()
                            Screen.ApplyPermission -> {
                                if (permissionTypes.isEmpty()) loadPermissionTypes()
                            }
                            else -> {}
                        }
                    }
                }

                LaunchedEffect(myRequestsSearchQuery, myRequestsFilter, currentScreen) {
                    if (isStudentSession && currentScreen == Screen.MyRequests) {
                        if (myRequestsSearchQuery.isNotEmpty()) delay(250)
                        loadMyRequests(myRequestsFilter, myRequestsSearchQuery)
                    }
                }

                fun loadFacultyProfile() {
                    val token = accessToken ?: return
                    coroutineScope.launch {
                        facultyRepository.getProfile(token).onSuccess {
                            facultyProfile = it
                        }.onFailure { err ->
                            handleSessionExpiredIfNeeded(err)
                        }
                    }
                }

                fun loadFacultyDashboard() {
                    val token = accessToken ?: return
                    isLoadingFacultyDashboard = true
                    facultyDashboardError = null
                    coroutineScope.launch {
                        facultyRepository.getDashboard(token).onSuccess {
                            facultyDashboard = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                facultyDashboardError = err.message ?: "Unable to load faculty dashboard."
                            }
                        }
                        isLoadingFacultyDashboard = false
                    }
                }

                fun loadHodDashboard() {
                    val token = accessToken ?: return
                    isLoadingHodDashboard = true
                    hodError = null
                    coroutineScope.launch {
                        hodRepository.getHodDashboard(token).onSuccess {
                            hodDashboard = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                hodError = err.message ?: "Unable to load HOD dashboard."
                            }
                        }
                        isLoadingHodDashboard = false
                    }
                }

                fun loadHodRequests() {
                    val token = accessToken ?: return
                    isLoadingHodRequests = true
                    hodRequestsError = null
                    coroutineScope.launch {
                        hodRepository.getRequests(accessToken = token).onSuccess {
                            hodRequests = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                hodRequestsError = err.message ?: "Unable to load department requests."
                            }
                        }
                        isLoadingHodRequests = false
                    }
                }

                fun loadHodRequestDetail(requestId: String) {
                    val token = accessToken ?: return
                    val cleanId = requestId.trim()
                    if (cleanId.isEmpty()) {
                        hodRequestDetail = null
                        isLoadingHodDetail = false
                        hodDetailError = "This permission request identifier is missing or invalid."
                        return
                    }
                    isLoadingHodDetail = true
                    hodDetailError = null
                    hodDecisionError = null
                    coroutineScope.launch {
                        hodRepository.getRequestDetail(token, cleanId).onSuccess {
                            if (selectedHodRequestId != null && selectedHodRequestId != cleanId) return@onSuccess
                            hodRequestDetail = it
                        }.onFailure { err ->
                            if (selectedHodRequestId != null && selectedHodRequestId != cleanId) return@onFailure
                            if (!handleSessionExpiredIfNeeded(err)) {
                                hodDetailError = err.message ?: "Unable to load request details."
                            }
                        }
                        if (selectedHodRequestId == null || selectedHodRequestId == cleanId) {
                            isLoadingHodDetail = false
                        }
                    }
                }

                fun loadHodDepartmentActivity() {
                    val token = accessToken ?: return
                    val hodDeptId = loggedInProfile?.department_id
                    if (hodDeptId == null || hodDeptId.isBlank()) {
                        hodDeptActivityError = "No department assigned to this account."
                        return
                    }
                    isLoadingHodDeptActivity = true
                    hodDeptActivityError = null
                    coroutineScope.launch {
                        principalRepository.getDepartmentActivity(token, hodDeptId, null).onSuccess {
                            hodDeptActivity = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                hodDeptActivityError = err.message ?: "Unable to load department activity."
                            }
                        }
                        isLoadingHodDeptActivity = false
                    }
                }

                fun loadFacultySections() {
                    val token = accessToken ?: return
                    isLoadingFacultySections = true
                    facultySectionsError = null
                    coroutineScope.launch {
                        facultyRepository.getSections(token).onSuccess {
                            facultySections = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                facultySectionsError = err.message ?: "Unable to load assigned sections."
                            }
                        }
                        isLoadingFacultySections = false
                    }
                }

                fun loadFacultySectionStudents(sectionId: String) {
                    val token = accessToken ?: return
                    val loadToken = ++facultySectionStudentsLoadToken
                    isLoadingFacultySectionStudents = true
                    facultySectionStudentsError = null
                    facultySectionStudents = emptyList()
                    coroutineScope.launch {
                        facultyRepository.getSectionStudents(token, sectionId).onSuccess { list ->
                            if (loadToken == facultySectionStudentsLoadToken) {
                                facultySectionStudents = list
                            }
                        }.onFailure { err ->
                            if (loadToken == facultySectionStudentsLoadToken && !handleSessionExpiredIfNeeded(err)) {
                                facultySectionStudentsError = err.message ?: "Unable to load students for this section."
                            }
                        }
                        if (loadToken == facultySectionStudentsLoadToken) {
                            isLoadingFacultySectionStudents = false
                        }
                    }
                }

                fun assignFacultyCr(section: FacultySectionDto, student: FacultySectionStudentDto) {
                    val token = accessToken ?: return
                    if (isMutatingCr) return
                    val currentCrCount = facultySectionStudents.count { it.is_cr }
                    if (currentCrCount >= MAX_CRS_PER_SECTION) {
                        crFeedbackMessage = "Maximum $MAX_CRS_PER_SECTION CRs allowed per section. Remove one first."
                        crFeedbackIsWarning = true
                        return
                    }
                    isMutatingCr = true
                    mutatingCrStudentId = student.student_id
                    crFeedbackMessage = null
                    crFeedbackIsWarning = false
                    coroutineScope.launch {
                        facultyRepository.assignCr(token, student.student_id, section.id).onSuccess {
                            facultySectionStudents = facultySectionStudents.map {
                                if (it.student_id == student.student_id) it.copy(is_cr = true) else it
                            }
                            val newCount = facultySectionStudents.count { it.is_cr }
                            val name = student.full_name.ifBlank { "Student" }
                            crFeedbackMessage = "$name assigned as CR ($newCount/$MAX_CRS_PER_SECTION)"
                            crFeedbackIsWarning = false
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                crFeedbackMessage = err.message ?: "Unable to assign CR."
                                crFeedbackIsWarning = true
                            }
                        }
                        mutatingCrStudentId = null
                        isMutatingCr = false
                    }
                }

                fun removeFacultyCr(section: FacultySectionDto, student: FacultySectionStudentDto) {
                    val token = accessToken ?: return
                    if (isMutatingCr) return
                    isMutatingCr = true
                    mutatingCrStudentId = student.student_id
                    crFeedbackMessage = null
                    crFeedbackIsWarning = false
                    coroutineScope.launch {
                        facultyRepository.removeCr(token, student.student_id).onSuccess {
                            facultySectionStudents = facultySectionStudents.map {
                                if (it.student_id == student.student_id) it.copy(is_cr = false) else it
                            }
                            val name = student.full_name.ifBlank { "Student" }
                            crFeedbackMessage = "$name removed from CRs"
                            crFeedbackIsWarning = false
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                crFeedbackMessage = err.message ?: "Unable to remove CR."
                                crFeedbackIsWarning = true
                            }
                        }
                        mutatingCrStudentId = null
                        isMutatingCr = false
                    }
                }

                fun loadFacultyRequests(
                    sectionId: String? = selectedFacultySection?.id,
                    filter: FacultyRequestFilter? = facultyRequestFilter,
                    query: String = facultyRequestSearch
                ) {
                    val token = accessToken ?: return
                    val loadToken = ++facultyRequestsLoadToken
                    isLoadingFacultyRequests = true
                    facultyRequestsError = null
                    coroutineScope.launch {
                        facultyRepository.getRequests(
                            accessToken = token,
                            sectionId = sectionId,
                            status = filter?.apiStatus,
                            awaitingMyAction = (filter == FacultyRequestFilter.PENDING),
                            search = query.trim().ifBlank { null }
                        ).onSuccess {
                            if (loadToken == facultyRequestsLoadToken) {
                                facultyRequests = it
                            }
                        }.onFailure { err ->
                            if (loadToken == facultyRequestsLoadToken && !handleSessionExpiredIfNeeded(err)) {
                                facultyRequestsError = err.message ?: "Unable to load permission requests."
                            }
                        }
                        if (loadToken == facultyRequestsLoadToken) {
                            isLoadingFacultyRequests = false
                        }
                    }
                }

                fun isAuthenticatedFaculty(): Boolean =
                    accessToken != null &&
                        loggedInProfile?.role?.equals("faculty", ignoreCase = true) == true &&
                        loggedInProfile?.must_change_password != true

                fun isAuthenticatedHod(): Boolean =
                    accessToken != null &&
                        loggedInProfile?.role?.equals("hod", ignoreCase = true) == true &&
                        loggedInProfile?.must_change_password != true

                fun loadFacultyRequestDetail(requestId: String) {
                    val token = accessToken ?: return
                    val isFacultyRole = loggedInProfile?.role?.equals("faculty", ignoreCase = true) == true
                    val cleanId = requestId.trim()
                    if (cleanId.isEmpty()) {
                        facultyRequestDetail = null
                        isLoadingFacultyDetail = false
                        facultyDetailError = "This permission request identifier is missing or invalid."
                        return
                    }
                    isLoadingFacultyDetail = true
                    facultyDetailError = null
                    facultyDecisionError = null
                    coroutineScope.launch {
                        facultyRepository.getRequestDetail(token, cleanId).onSuccess {
                            if (isFacultyRole && selectedFacultyRequestId != cleanId) return@onSuccess
                            facultyRequestDetail = it
                        }.onFailure { err ->
                            if (isFacultyRole && selectedFacultyRequestId != cleanId) return@onFailure
                            if (!handleSessionExpiredIfNeeded(err)) {
                                facultyDetailError = err.message ?: "Unable to load request details."
                            }
                        }
                        if (!isFacultyRole || selectedFacultyRequestId == cleanId) {
                            isLoadingFacultyDetail = false
                        }
                    }
                }

                fun openFacultyRequestDetail(requestId: String?) {
                    if (!isAuthenticatedFaculty()) return
                    val cleanId = requestId?.trim()
                    facultyRequestDetail = null
                    facultyDetailError = null
                    facultyDecisionError = null
                    currentScreen = Screen.FacultyReviewRequest
                    if (cleanId.isNullOrEmpty()) {
                        selectedFacultyRequestId = null
                        isLoadingFacultyDetail = false
                        facultyDetailError = "This permission request identifier is missing or invalid."
                    } else {
                        selectedFacultyRequestId = cleanId
                        loadFacultyRequestDetail(cleanId)
                    }
                }

                fun openHodRequestsQueue() {
                    if (!isAuthenticatedHod()) return
                    selectedHodRequestId = null
                    hodRequestDetail = null
                    hodDetailError = null
                    hodDecisionError = null
                    pendingHodOpenRequests = true
                    currentScreen = Screen.HodDashboard
                    loadHodDashboard()
                    loadHodRequests()
                }

                fun openHodRequestDetail(requestId: String?) {
                    if (!isAuthenticatedHod()) return
                    val cleanId = requestId?.trim()
                    hodRequestDetail = null
                    hodDetailError = null
                    hodDecisionError = null
                    pendingHodOpenRequests = true
                    currentScreen = Screen.HodDashboard
                    loadHodDashboard()
                    loadHodRequests()
                    if (cleanId.isNullOrEmpty()) {
                        selectedHodRequestId = null
                        isLoadingHodDetail = false
                        hodDetailError = "This permission request identifier is missing or invalid."
                    } else {
                        selectedHodRequestId = cleanId
                        loadHodRequestDetail(cleanId)
                    }
                }

                fun loadPrincipalRequestDetail(requestId: String) {
                    val token = accessToken ?: return
                    isLoadingPrincipalDetail = true
                    principalDetailError = null
                    principalDecisionError = null
                    coroutineScope.launch {
                        principalRepository.getRequestDetail(token, requestId).onSuccess {
                            principalRequestDetail = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                principalDetailError = err.message ?: "Unable to load request details."
                            }
                        }
                        isLoadingPrincipalDetail = false
                    }
                }

                fun openPrincipalNotifications() {
                    if (currentScreen != Screen.PrincipalNotifications) {
                        principalNotificationsReturnScreen = currentScreen
                    }
                    currentScreen = Screen.PrincipalNotifications
                }

                fun openPrincipalRequestDetail(requestId: String) {
                    selectedPrincipalRequestId = requestId
                    principalRequestDetail = null
                    principalDetailError = null
                    principalDecisionError = null
                    currentScreen = Screen.PrincipalReviewRequest
                    loadPrincipalRequestDetail(requestId)
                }

                fun navigateFromNotification(
                    eventType: String?,
                    requestId: String?,
                    roleOverride: String? = null,
                    returnToForStudent: Screen = Screen.MyRequests
                ): Boolean {
                    val effectiveRole = (roleOverride ?: loggedInProfile?.role)?.trim()?.lowercase()
                    val cleanRequestId = requestId?.trim()?.takeIf { it.isNotEmpty() }
                    val key = NotificationNavigator.destinationKey(
                        eventType = eventType,
                        requestId = cleanRequestId,
                        userRole = effectiveRole
                    )
                    if (key == NotificationNavigator.DEST_HOD_REQUEST_DETAIL) {
                        if (effectiveRole == "hod") {
                            openHodRequestDetail(cleanRequestId)
                            return true
                        }
                        return false
                    }
                    if (key == NotificationNavigator.DEST_HOD_REQUESTS) {
                        if (effectiveRole == "hod") {
                            openHodRequestsQueue()
                            return true
                        }
                        return false
                    }
                    val target = when (key) {
                        NotificationNavigator.DEST_STUDENT_REQUEST_DETAIL -> Screen.StudentRequestDetail
                        NotificationNavigator.DEST_FACULTY_REVIEW_REQUEST -> Screen.FacultyReviewRequest
                        NotificationNavigator.DEST_PASSES -> Screen.Passes
                        NotificationNavigator.DEST_MY_REQUESTS -> Screen.MyRequests
                        NotificationNavigator.DEST_FACULTY_REQUESTS -> Screen.FacultyPermissionRequests
                        NotificationNavigator.DEST_PRINCIPAL_APPROVALS -> Screen.PrincipalPendingApprovals
                        NotificationNavigator.DEST_NOTIFICATIONS -> when (effectiveRole) {
                            "faculty" -> Screen.FacultyNotifications
                            "principal" -> Screen.PrincipalNotifications
                            else -> Screen.Notifications
                        }
                        else -> null
                    }
                    return when (target) {
                        Screen.StudentRequestDetail -> {
                            if (effectiveRole == "student") {
                                openStudentRequestDetail(cleanRequestId, returnTo = returnToForStudent)
                                true
                            } else {
                                false
                            }
                        }
                        Screen.FacultyReviewRequest -> {
                            if (effectiveRole == "faculty") {
                                openFacultyRequestDetail(cleanRequestId)
                                true
                            } else {
                                false
                            }
                        }
                        Screen.Passes -> {
                            if (effectiveRole == "student") {
                                selectedPassRequestId = cleanRequestId
                                currentScreen = Screen.Passes
                                loadActivePasses()
                                true
                            } else {
                                false
                            }
                        }
                        Screen.PrincipalPendingApprovals -> {
                            if (effectiveRole == "principal") {
                                if (cleanRequestId != null) {
                                    openPrincipalRequestDetail(cleanRequestId)
                                } else {
                                    principalQueueFilter = PrincipalQueueFilter.AWAITING_PRINCIPAL
                                    currentScreen = Screen.PrincipalPendingApprovals
                                }
                                true
                            } else {
                                false
                            }
                        }
                        Screen.PrincipalNotifications -> {
                            if (effectiveRole == "principal") {
                                openPrincipalNotifications()
                                true
                            } else {
                                false
                            }
                        }
                        null -> false
                        else -> {
                            currentScreen = target
                            if (target == Screen.MyRequests) {
                                selectedPassRequestId = cleanRequestId
                            }
                            if (target == Screen.FacultyPermissionRequests) {
                                selectedFacultyRequestId = cleanRequestId
                            }
                            true
                        }
                    }
                }

                // Handle warm-start notification taps using the NEW intent extras
                onNotificationTapReceived = { newIntent ->
                    val newEventType = newIntent.getStringExtra("event_type")
                    val newRequestId = newIntent.getStringExtra("request_id")
                    if (isSessionRestoring || currentScreen == Screen.Splash) {
                        // Preserve notification data while startup session restoration completes.
                        pendingNotificationEventType = newEventType
                        pendingNotificationRequestId = newRequestId
                        pendingNotificationNavigate = true
                    } else if (accessToken != null && loggedInProfile != null && loggedInProfile?.must_change_password != true) {
                        navigateFromNotification(
                            eventType = newEventType,
                            requestId = newRequestId,
                            returnToForStudent = Screen.MyRequests
                        )
                    } else {
                        pendingNotificationEventType = newEventType
                        pendingNotificationRequestId = newRequestId
                        pendingNotificationNavigate = true
                        if (loggedInProfile?.must_change_password != true) {
                            currentScreen = Screen.Login
                        }
                    }
                    navigateToNotifications = false
                }

                LaunchedEffect(isStudentSession, loggedInProfile?.role, accessToken, pendingNotificationNavigate, currentScreen) {
                    val hasReadySession = accessToken != null &&
                        loggedInProfile != null &&
                        loggedInProfile?.must_change_password != true
                    val isSupportedDeepLinkRole = loggedInProfile?.role?.trim()?.lowercase() in setOf("student", "faculty", "hod", "principal")
                    if (hasReadySession && isSupportedDeepLinkRole && pendingNotificationNavigate &&
                        currentScreen != Screen.Splash && currentScreen != Screen.Login && currentScreen != Screen.ChangePassword
                    ) {
                        pendingNotificationNavigate = false
                        val pendingEventType = pendingNotificationEventType
                        val pendingRequestId = pendingNotificationRequestId
                        pendingNotificationEventType = null
                        pendingNotificationRequestId = null
                        navigateFromNotification(
                            eventType = pendingEventType,
                            requestId = pendingRequestId,
                            returnToForStudent = Screen.MyRequests
                        )
                    }
                }

                fun loadFacultyCurrentlyOutside() {
                    val token = accessToken ?: return
                    isLoadingFacultyOutside = true
                    facultyOutsideError = null
                    coroutineScope.launch {
                        facultyRepository.getCurrentlyOutside(token).onSuccess {
                            facultyOutsideStudents = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                facultyOutsideError = err.message ?: "Unable to load live outside students."
                            }
                        }
                        isLoadingFacultyOutside = false
                    }
                }

                fun openFacultyNotifications() {
                    if (currentScreen != Screen.FacultyNotifications) {
                        facultyNotificationsReturnScreen = currentScreen
                    }
                    facultyNotifications = emptyList()
                    facultyNotificationsError = null
                    isLoadingFacultyNotifications = true
                    currentScreen = Screen.FacultyNotifications
                }

                fun loadFacultyNotifications() {
                    val token = accessToken ?: return
                    val loadToken = ++facultyNotificationsLoadToken
                    isLoadingFacultyNotifications = true
                    facultyNotificationsError = null
                    coroutineScope.launch {
                        notificationRepository.getNotifications(
                            accessToken = token,
                            page = 1,
                            pageSize = 50
                        ).onSuccess {
                            if (loadToken == facultyNotificationsLoadToken) {
                                facultyNotifications = it
                                unreadNotificationCount = it.count { dto -> !dto.is_read }
                            }
                        }.onFailure { err ->
                            if (loadToken == facultyNotificationsLoadToken && !handleSessionExpiredIfNeeded(err)) {
                                facultyNotificationsError = err.message ?: "Unable to load notifications."
                            }
                        }
                        if (loadToken == facultyNotificationsLoadToken) {
                            isLoadingFacultyNotifications = false
                        }
                    }
                }

                fun markFacultyNotificationAsRead(notificationId: String) {
                    val token = accessToken ?: return
                    coroutineScope.launch {
                        notificationRepository.markAsRead(token, notificationId).onSuccess {
                            val updated = facultyNotifications.map {
                                if (it.id == notificationId) it.copy(is_read = true) else it
                            }
                            facultyNotifications = updated
                            unreadNotificationCount = updated.count { dto -> !dto.is_read }
                        }
                    }
                }

                fun clearAllFacultyNotifications() {
                    val token = accessToken ?: return
                    if (isClearingFacultyNotifications) return
                    isClearingFacultyNotifications = true
                    coroutineScope.launch {
                        notificationRepository.clearAll(token).onSuccess {
                            facultyNotifications = emptyList()
                            unreadNotificationCount = 0
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                Toast.makeText(
                                    this@MainActivity,
                                    err.message ?: "Unable to clear notifications.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        isClearingFacultyNotifications = false
                    }
                }

                val isFacultySession = accessToken != null &&
                    loggedInProfile?.role?.equals("faculty", ignoreCase = true) == true &&
                    loggedInProfile?.must_change_password != true

                LaunchedEffect(isFacultySession) {
                    if (isFacultySession) {
                        loadFacultyProfile()
                        loadFacultyDashboard()
                        loadFacultySections()
                        refreshUnreadNotificationCount()
                    }
                }

                LaunchedEffect(currentScreen, isFacultySession) {
                    if (isFacultySession) {
                        when (currentScreen) {
                            Screen.FacultyDashboard -> {
                                loadFacultyDashboard()
                                refreshUnreadNotificationCount()
                            }
                            Screen.FacultySectionOverview -> loadFacultySections()
                            Screen.FacultyPermissionRequests -> loadFacultyRequests()
                            Screen.FacultyLive -> loadFacultyCurrentlyOutside()
                            Screen.FacultyProfile -> loadFacultyProfile()
                            Screen.FacultyNotifications -> loadFacultyNotifications()
                            else -> {}
                        }
                    }
                }

                LaunchedEffect(facultyRequestSearch, facultyRequestFilter, selectedFacultySection, currentScreen) {
                    if (isFacultySession && currentScreen == Screen.FacultyPermissionRequests) {
                        if (facultyRequestSearch.isNotEmpty()) delay(250)
                        loadFacultyRequests(selectedFacultySection?.id, facultyRequestFilter, facultyRequestSearch)
                    }
                }

                val isHodSession = accessToken != null &&
                    loggedInProfile?.role?.equals("hod", ignoreCase = true) == true &&
                    loggedInProfile?.must_change_password != true

                LaunchedEffect(isHodSession) {
                    if (isHodSession) {
                        loadHodDashboard()
                        loadHodRequests()
                        refreshUnreadNotificationCount()
                    }
                }

                LaunchedEffect(currentScreen, isHodSession) {
                    if (isHodSession && currentScreen == Screen.HodDashboard) {
                        loadHodDashboard()
                        refreshUnreadNotificationCount()
                    }
                }

                fun loadPrincipalProfile() {
                    val token = accessToken ?: return
                    coroutineScope.launch {
                        principalRepository.getProfile(token).onSuccess {
                            principalProfile = it
                        }.onFailure { err ->
                            handleSessionExpiredIfNeeded(err)
                        }
                    }
                }

                fun loadPrincipalDashboard() {
                    val token = accessToken ?: return
                    isLoadingPrincipalDashboard = true
                    principalDashboardError = null
                    coroutineScope.launch {
                        principalRepository.getDashboard(token).onSuccess {
                            principalDashboard = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                principalDashboardError = err.message ?: "Unable to load Principal dashboard."
                            }
                        }
                        isLoadingPrincipalDashboard = false
                    }
                }

                fun loadPrincipalRequests(
                    filter: PrincipalQueueFilter = principalQueueFilter,
                    query: String = principalSearchQuery
                ) {
                    val token = accessToken ?: return
                    isLoadingPrincipalRequests = true
                    principalRequestsError = null
                    val awaitingAction = filter == PrincipalQueueFilter.AWAITING_PRINCIPAL
                    val statusParam = when (filter) {
                        PrincipalQueueFilter.AWAITING_PRINCIPAL -> "pending"
                        PrincipalQueueFilter.APPROVED -> "approved"
                        PrincipalQueueFilter.REJECTED -> "rejected"
                        PrincipalQueueFilter.ALL -> null
                    }
                    coroutineScope.launch {
                        principalRepository.getRequests(
                            accessToken = token,
                            awaitingMyAction = awaitingAction,
                            status = statusParam,
                            search = query.trim().ifBlank { null }
                        ).onSuccess {
                            principalRequests = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                principalRequestsError = err.message ?: "Unable to load Principal requests."
                            }
                        }
                        isLoadingPrincipalRequests = false
                    }
                }

                fun loadPrincipalOutside() {
                    val token = accessToken ?: return
                    isLoadingPrincipalOutside = true
                    principalOutsideError = null
                    coroutineScope.launch {
                        principalRepository.getCurrentlyOutside(token).onSuccess {
                            principalOutsideStudents = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                principalOutsideError = err.message ?: "Unable to load currently outside students."
                            }
                        }
                        isLoadingPrincipalOutside = false
                    }
                }

                fun loadPrincipalDepartmentActivity(
                    deptId: String? = principalActivityDeptId,
                    month: String? = principalActivityMonth
                ) {
                    val token = accessToken ?: return
                    isLoadingPrincipalActivity = true
                    principalActivityError = null
                    coroutineScope.launch {
                        principalRepository.getDepartmentActivity(
                            accessToken = token,
                            departmentId = deptId,
                            month = month
                        ).onSuccess {
                            principalDeptActivity = it
                        }.onFailure { err ->
                            if (!handleSessionExpiredIfNeeded(err)) {
                                principalActivityError = err.message ?: "Unable to load department activity."
                            }
                        }
                        isLoadingPrincipalActivity = false
                    }
                }

                val isPrincipalSession = accessToken != null &&
                    loggedInProfile?.role?.equals("principal", ignoreCase = true) == true &&
                    loggedInProfile?.must_change_password != true

                LaunchedEffect(isPrincipalSession) {
                    if (isPrincipalSession) {
                        loadPrincipalProfile()
                        loadPrincipalDashboard()
                        loadPrincipalDepartmentActivity()
                        refreshUnreadNotificationCount()
                    }
                }

                LaunchedEffect(currentScreen, isPrincipalSession) {
                    if (isPrincipalSession) {
                        when (currentScreen) {
                            Screen.PrincipalDashboard -> {
                                loadPrincipalDashboard()
                                refreshUnreadNotificationCount()
                            }
                            Screen.PrincipalPendingApprovals -> loadPrincipalRequests()
                            Screen.PrincipalCurrentlyOutside -> {
                                loadPrincipalOutside()
                                if (principalDeptActivity == null) loadPrincipalDepartmentActivity()
                            }
                            Screen.PrincipalDepartmentActivity -> loadPrincipalDepartmentActivity()
                            Screen.PrincipalProfile -> loadPrincipalProfile()
                            else -> {}
                        }
                    }
                }

                LaunchedEffect(principalSearchQuery, principalQueueFilter, currentScreen) {
                    if (isPrincipalSession && currentScreen == Screen.PrincipalPendingApprovals) {
                        if (principalSearchQuery.isNotEmpty()) delay(250)
                        loadPrincipalRequests(principalQueueFilter, principalSearchQuery)
                    }
                }

                // Real CR assignment status from backend (GET /api/v1/cr/status + student profile)
                val studentIsCr = studentCrStatus?.is_cr ?: (loggedInStudentProfile?.is_cr == true)
                val crDepartmentCode = crSectionSummary?.department_code?.ifBlank { null }
                    ?: studentCrStatus?.department_code?.ifBlank { null }
                    ?: loggedInStudentProfile?.department_code?.ifBlank { null }
                    ?: ""
                val crSectionNameRaw = crSectionSummary?.section_name?.ifBlank { null }
                    ?: studentCrStatus?.section_name?.ifBlank { null }
                    ?: loggedInStudentProfile?.section
                    ?: ""
                val assignedCrSection: String? = if (studentIsCr) {
                    cleanSectionDisplayName(crSectionNameRaw).ifBlank { crSectionNameRaw.ifBlank { "Section" } }
                } else {
                    null
                }

                val studentFullName =
                    loggedInProfile?.full_name
                        ?.takeIf { it.isNotBlank() }
                        ?: "Student"

                val studentDisplayName = studentFullName
                    .trim()
                    .substringAfter(" ", missingDelimiterValue = studentFullName.trim())
                    .trim()
                    .ifBlank { studentFullName.trim() }

                val studentInitials = studentFullName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.take(1).uppercase() }
                    .ifEmpty { "ST" }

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
                    val deptCode = it.department_code.trim().ifBlank { it.department }
                    "$studentYear · $deptCode · Section ${it.section}"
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
                            currentScreen != Screen.HodDashboard &&
                            currentScreen != Screen.PrincipalDashboard
                ) {
                    when (currentScreen) {

                        // Student back navigation
                        Screen.Notifications ->
                            currentScreen = Screen.StudentDashBoard

                        Screen.PermissionDetails ->
                            currentScreen = permissionDetailsReturnScreen

                        Screen.StudentRequestDetail ->
                            currentScreen = studentRequestDetailReturnScreen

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

                        // Faculty / HOD guard back navigation
                        Screen.FacultySectionOverview,
                        Screen.FacultyPermissionRequests,
                        Screen.FacultyLive,
                        Screen.FacultyProfile,
                        Screen.FacultyOverview,
                        Screen.FacultyReports ->
                            currentScreen = if (loggedInProfile?.role?.equals("hod", ignoreCase = true) == true) {
                                Screen.HodDashboard
                            } else {
                                Screen.FacultyDashboard
                            }

                        Screen.FacultyReviewRequest ->
                            currentScreen = if (loggedInProfile?.role?.equals("hod", ignoreCase = true) == true) {
                                Screen.HodDashboard
                            } else {
                                Screen.FacultyPermissionRequests
                            }

                        Screen.FacultyNotifications ->
                            currentScreen = facultyNotificationsReturnScreen

                        // Principal back navigation
                        Screen.PrincipalReviewRequest ->
                            currentScreen = Screen.PrincipalPendingApprovals

                        Screen.PrincipalPendingApprovals,
                        Screen.PrincipalCurrentlyOutside,
                        Screen.PrincipalDepartmentActivity,
                        Screen.PrincipalProfile ->
                            currentScreen = Screen.PrincipalDashboard

                        Screen.PrincipalNotifications ->
                            currentScreen = principalNotificationsReturnScreen

                        else -> currentScreen = Screen.StudentDashBoard
                    }
                }

                val isServerWakingUp by ServerWakeupManager.isServerWakingUp.collectAsState()

                CompositionLocalProvider(
                    LocalUnreadNotificationCount provides unreadNotificationCount
                ) {
                if (isServerWakingUp) {
                    ServerWakeupDialog()
                }
                when (currentScreen) {

                    // -----------------------------------------
                    // SPLASH
                    // -----------------------------------------
                    Screen.Splash -> {
                        SplashScreen()

                        LaunchedEffect(Unit) {
                            val startTimeMs = System.currentTimeMillis()
                            val restoreResult = sessionManager.restoreSession()
                            val restoredSession = when (restoreResult) {
                                is SessionRestoreResult.Restored -> restoreResult.session
                                is SessionRestoreResult.TransientError -> restoreResult.session
                                SessionRestoreResult.NoSession,
                                SessionRestoreResult.AuthFailed -> null
                            }

                            // Keep a brief splash on normal launch; skip extra wait on notification tap.
                            if (!pendingNotificationNavigate) {
                                val elapsed = System.currentTimeMillis() - startTimeMs
                                val remaining = 1200L - elapsed
                                if (remaining > 0) delay(remaining)
                            }

                            isSessionRestoring = false

                            if (restoredSession == null) {
                                currentScreen = Screen.Login
                                return@LaunchedEffect
                            }

                            val actualRole = restoredSession.profile.role.trim().lowercase()
                            val supportedRoles = setOf("student", "faculty", "hod", "principal")
                            if (actualRole !in supportedRoles) {
                                sessionManager.clearSession()
                                currentScreen = Screen.Login
                                return@LaunchedEffect
                            }

                            applySessionToMemory(restoredSession)

                            if (restoreResult is SessionRestoreResult.Restored) {
                                coroutineScope.launch {
                                    fcmTokenManager.registerAfterLogin(restoredSession.accessToken)
                                }
                            }

                            if (restoredSession.mustChangePassword || restoredSession.profile.must_change_password) {
                                currentScreen = Screen.ChangePassword
                                return@LaunchedEffect
                            }

                            val defaultScreen = when (actualRole) {
                                "student" -> Screen.StudentDashBoard
                                "faculty" -> Screen.FacultyDashboard
                                "hod" -> Screen.HodDashboard
                                "principal" -> Screen.PrincipalDashboard
                                else -> Screen.Login
                            }

                            if (pendingNotificationNavigate) {
                                pendingNotificationNavigate = false
                                val pendingEventType = pendingNotificationEventType
                                val pendingRequestId = pendingNotificationRequestId
                                pendingNotificationEventType = null
                                pendingNotificationRequestId = null
                                val handled = navigateFromNotification(
                                    eventType = pendingEventType,
                                    requestId = pendingRequestId,
                                    roleOverride = actualRole,
                                    returnToForStudent = Screen.MyRequests
                                )
                                if (!handled) {
                                    currentScreen = defaultScreen
                                }
                            } else {
                                currentScreen = defaultScreen
                            }
                        }
                    }

                    // -----------------------------------------
                    // LOGIN
                    // -----------------------------------------
                    Screen.Login -> {
                        LoginScreen(
                            isLoading = isAuthLoading,
                            errorMessage = authError,
                            onErrorDismiss = { authError = null },
                            onSignInClick = { collegeId, password, selectedRole ->

                                authError = null

                                coroutineScope.launch {

                                    isAuthLoading = true
                                    try {
                                        val result = authRepository.login(
                                            collegeId = collegeId,
                                            password = password
                                        )

                                        result.onSuccess { auth ->

                                            val actualRole = auth.profile.role
                                                .trim()
                                                .lowercase()
                                            val expectedRole = selectedRole.name.lowercase()

                                            val supportedRoles =
                                                setOf("student", "faculty", "hod", "principal")

                                            // Unsupported mobile role (e.g. Admin): discard session,
                                            // stay on Login, never reveal a matched dashboard.
                                            if (!supportedRoles.contains(actualRole)) {
                                                accessToken = null
                                                loggedInProfile = null
                                                loggedInStudentProfile = null
                                                loggedInStudentRoll = ""
                                                authError = "Login Failed"
                                                return@onSuccess
                                            }

                                            // Role mismatch: discard session, stay on Login,
                                            // do not leak account role details.
                                            if (actualRole != expectedRole) {
                                                accessToken = null
                                                loggedInProfile = null
                                                loggedInStudentProfile = null
                                                loggedInStudentRoll = ""
                                                authError = "Id or password is incorrect"
                                                return@onSuccess
                                            }

                                            val persistedSession = PersistedSession(
                                                accessToken = auth.accessToken,
                                                refreshToken = auth.refreshToken,
                                                tokenType = auth.tokenType,
                                                expiresAtEpochSeconds = auth.expiresAtEpochSeconds,
                                                mustChangePassword = auth.mustChangePassword || auth.profile.must_change_password,
                                                profile = auth.profile,
                                                studentProfile = auth.studentProfile
                                            )
                                            sessionManager.saveSession(persistedSession)
                                            applySessionToMemory(persistedSession)

                                            // Register FCM token after role validation succeeds.
                                            fcmTokenManager.registerAfterLogin(auth.accessToken)

                                            if (
                                                auth.mustChangePassword ||
                                                auth.profile.must_change_password
                                            ) {
                                                currentScreen = Screen.ChangePassword
                                            } else {
                                                val defaultScreen = when (actualRole) {
                                                    "student" ->
                                                        Screen.StudentDashBoard

                                                    "faculty" ->
                                                        Screen.FacultyDashboard

                                                    "hod" -> Screen.HodDashboard

                                                    "principal" ->
                                                        Screen.PrincipalDashboard

                                                    else -> {
                                                        authError = "Login Failed"
                                                        Screen.Login
                                                    }
                                                }

                                                // After successful login, honor a pending
                                                // notification tap from a cold-start or logged-out push.
                                                if (pendingNotificationNavigate) {
                                                    pendingNotificationNavigate = false
                                                    val pendingEventType = pendingNotificationEventType
                                                    val pendingRequestId = pendingNotificationRequestId
                                                    pendingNotificationEventType = null
                                                    pendingNotificationRequestId = null
                                                    val handled = navigateFromNotification(
                                                        eventType = pendingEventType,
                                                        requestId = pendingRequestId,
                                                        roleOverride = actualRole,
                                                        returnToForStudent = Screen.MyRequests
                                                    )
                                                    if (!handled) {
                                                        currentScreen = defaultScreen
                                                    }
                                                } else {
                                                    currentScreen = defaultScreen
                                                }
                                            }
                                        }

                                        .onFailure { error ->
                                            authError = if (
                                                error is HttpException &&
                                                (error.code() == 401 || error.code() == 403)
                                            ) {
                                                "Id or password is incorrect"
                                            } else {
                                                "Login Failed"
                                            }
                                        }
                                    } finally {
                                        isAuthLoading = false
                                    }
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
                                            sessionManager.updateMustChangePassword(false)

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

                                                "hod" -> Screen.HodDashboard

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
                            crDepartmentCode = crDepartmentCode,
                            crStudentCount = crSectionSummary?.total_students,
                            crPermissionCount = crRequests.size.takeIf { crSectionSummary != null },
                            recentRequests = recentRequests,
                            isLoadingRequests = isLoadingRecentRequests,
                            requestsErrorMessage = recentRequestsError,
                            onRetryRequestsClick = { loadRecentRequests() },

                            onOpenCrPanelClick = {
                                if (studentIsCr) {
                                    loadStudentCrData(refreshStatus = true)
                                    currentScreen = Screen.StudentCrPanel
                                }
                            },

                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },

                            onApplyPermissionClick = {
                                submitPermissionError = null
                                permissionDraft = normalizeDraftDatesForToday(permissionDraft)
                                currentScreen = Screen.ApplyPermission
                            },

                            onMyActivePassClick = {
                                currentScreen = Screen.Passes
                            },

                            onPermissionHistoryClick = {
                                currentScreen = Screen.MyRequests
                            },

                            onViewAllRequestsClick = {
                                currentScreen = Screen.MyRequests
                            },

                            onRequestItemClick = { req ->
                                if (req.status == RequestStatus.APPROVED) {
                                    currentScreen = Screen.Passes
                                } else {
                                    currentScreen = Screen.MyRequests
                                }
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
                            isCr = studentIsCr,
                            crStatus = studentCrStatus,
                            sectionSummary = crSectionSummary,
                            requests = crRequests,
                            fallbackDepartmentCode = crDepartmentCode,
                            fallbackSectionName = crSectionNameRaw,
                            isLoading = isLoadingCrPanel,
                            errorMessage = crPanelError,
                            onRetryClick = { loadStudentCrData(refreshStatus = true) },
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
                        val applicantIdentity = ApplicantIdentity(
                            studentName = studentFullName,
                            studentId = loggedInStudentProfile?.roll_number ?: loggedInStudentRoll,
                            department = loggedInStudentProfile?.department_code?.trim()
                                ?.ifBlank { loggedInStudentProfile?.department.orEmpty() }
                                ?.ifBlank { "Unavailable" }
                                ?: "Unavailable",
                            year = studentYear,
                            section = loggedInStudentProfile?.section ?: "Unavailable"
                        )
                        ApplyPermissionScreen(
                            applicant = applicantIdentity,
                            draft = permissionDraft,
                            onDraftChange = { permissionDraft = it },
                            permissionTypes = permissionTypes,
                            isLoadingTypes = isLoadingPermissionTypes,
                            typesErrorMessage = permissionTypesError,
                            onRetryLoadTypes = { loadPermissionTypes() },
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
                            initialDocument = permissionDraft.selectedDocument,
                            requiresDocument = permissionDraft.requiresDocument,
                            onDocumentChanged = { doc ->
                                permissionDraft = permissionDraft.copy(
                                    selectedDocument = doc,
                                    documentUploaded = false
                                )
                            },
                            onBackClick = {
                                currentScreen = Screen.ApplyPermission
                            },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onContinueClick = { doc ->
                                permissionDraft = permissionDraft.copy(selectedDocument = doc)
                                submitPermissionError = null
                                currentScreen = Screen.RequestReview
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT REQUEST REVIEW
                    // -----------------------------------------
                    Screen.RequestReview -> {
                        val studentIdDisplay = loggedInStudentProfile?.roll_number ?: loggedInStudentRoll
                        val studentDeptCode = loggedInStudentProfile?.department_code?.trim()
                            ?.ifBlank { loggedInStudentProfile?.department.orEmpty() }
                            .orEmpty()
                        val requiresPrincipal = permissionDraft.workflowSteps.any {
                            it.approver_role.equals("principal", ignoreCase = true)
                        } || permissionDraft.permissionTypeCode.equals("INTERNSHIP", ignoreCase = true)
                        val isDocumentRetry = permissionDraft.createdRequestId != null &&
                            permissionDraft.selectedDocument != null &&
                            !permissionDraft.documentUploaded

                        RequestReviewScreen(
                            reviewData = RequestReviewData(
                                studentNameWithId = "$studentFullName · $studentIdDisplay",
                                studentName = studentFullName,
                                studentId = studentIdDisplay,
                                departmentCode = studentDeptCode,
                                academicYear = studentYear,
                                section = loggedInStudentProfile?.section.orEmpty(),
                                permissionType = permissionDraft.permissionTypeName,
                                schedule = PermissionDateTimeFormatter.formatScheduleSummary(
                                    permissionDraft.startDate,
                                    permissionDraft.endDate,
                                    permissionDraft.startTime,
                                    permissionDraft.endTime
                                ),
                                startDate = permissionDraft.startDate,
                                endDate = permissionDraft.endDate,
                                startTime = permissionDraft.startTime,
                                endTime = permissionDraft.endTime,
                                destination = permissionDraft.organization,
                                reason = permissionDraft.reason,
                                contactDetails = permissionDraft.contactDetails.trim().ifBlank { null },
                                documentName = permissionDraft.selectedDocument?.fileName,
                                requiresPrincipalApproval = requiresPrincipal,
                                workflowSteps = permissionDraft.workflowSteps,
                                completedStageCount = if (permissionDraft.createdRequestId != null) 1 else 0
                            ),
                            isSubmitting = isSubmittingPermission,
                            errorMessage = submitPermissionError,
                            isDocumentRetry = isDocumentRetry,
                            onBackClick = {
                                currentScreen = Screen.DocumentUpload
                            },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onEditDetailsClick = {
                                currentScreen = Screen.ApplyPermission
                            },
                            onSubmitRequestClick = {
                                val token = accessToken
                                if (token == null) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Session expired. Please sign in again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    currentScreen = Screen.Login
                                } else if (!isSubmittingPermission) {
                                    isSubmittingPermission = true
                                    submitPermissionError = null

                                    coroutineScope.launch {
                                        var requestId = permissionDraft.createdRequestId
                                        if (requestId == null) {
                                            val createRequest = PermissionCreateRequest(
                                                permission_type_id = permissionDraft.permissionTypeId,
                                                reason = permissionDraft.reason.trim(),
                                                destination = permissionDraft.organization.trim().ifBlank { null },
                                                organization_name = permissionDraft.organization.trim().ifBlank { null },
                                                contact_number = permissionDraft.contactDetails.trim().ifBlank { null },
                                                start_at = PermissionDateTimeFormatter.toIsoOffsetString(
                                                    permissionDraft.startDate,
                                                    permissionDraft.startTime
                                                ),
                                                end_at = PermissionDateTimeFormatter.toIsoOffsetString(
                                                    permissionDraft.endDate,
                                                    permissionDraft.endTime
                                                )
                                            )
                                            val createResult = studentPermissionRepository.submitPermission(
                                                accessToken = token,
                                                request = createRequest
                                            )
                                            val created = createResult.getOrElse { err ->
                                                if (!handleSessionExpiredIfNeeded(err)) {
                                                    submitPermissionError = err.message ?: "Failed to submit permission request."
                                                }
                                                isSubmittingPermission = false
                                                return@launch
                                            }
                                            requestId = created.request_id
                                            permissionDraft = permissionDraft.copy(createdRequestId = requestId)
                                        }

                                        val doc = permissionDraft.selectedDocument
                                        if (doc != null && !permissionDraft.documentUploaded) {
                                            val base64 = readDocumentAsBase64(this@MainActivity, doc.uri)
                                            if (base64 == null) {
                                                submitPermissionError =
                                                    "Request created, but failed to read the selected document. Please retry."
                                                isSubmittingPermission = false
                                                return@launch
                                            }
                                            val uploadResult = studentPermissionRepository.uploadDocument(
                                                accessToken = token,
                                                requestId = requestId,
                                                fileName = doc.fileName,
                                                contentType = doc.mimeType,
                                                contentBase64 = base64
                                            )
                                            if (uploadResult.isFailure) {
                                                val err = uploadResult.exceptionOrNull()!!
                                                if (!handleSessionExpiredIfNeeded(err)) {
                                                    submitPermissionError =
                                                        "Request saved, but document upload failed: ${err.message}. Tap Retry to upload."
                                                }
                                                isSubmittingPermission = false
                                                return@launch
                                            }
                                            permissionDraft = permissionDraft.copy(documentUploaded = true)
                                        }

                                        isSubmittingPermission = false
                                        submitPermissionError = null
                                        val firstType = permissionTypes.firstOrNull()
                                        permissionDraft = if (firstType != null) {
                                            StudentPermissionDraft().withPermissionType(firstType)
                                        } else {
                                            StudentPermissionDraft()
                                        }
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Permission request submitted successfully.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        loadRecentRequests()
                                        loadMyRequests()
                                        currentScreen = Screen.MyRequests
                                    }
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT MY REQUESTS
                    // -----------------------------------------
                    Screen.MyRequests -> {
                        MyRequestsScreen(
                            requests = myRequests,
                            isLoading = isLoadingMyRequests,
                            errorMessage = myRequestsError,
                            searchQuery = myRequestsSearchQuery,
                            onSearchQueryChange = { myRequestsSearchQuery = it },
                            selectedFilter = myRequestsFilter,
                            onSelectedFilterChange = { newFilter ->
                                myRequestsFilter = newFilter
                                loadMyRequests(statusFilter = newFilter)
                            },
                            onRetryClick = { loadMyRequests() },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onRequestClick = { item ->
                                openStudentRequestDetail(item.id, returnTo = Screen.MyRequests)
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
                            passes = activePasses,
                            selectedPassRequestId = selectedPassRequestId,
                            onPassSelected = { selectedPassRequestId = it },
                            isLoading = isLoadingPasses,
                            errorMessage = passesError,
                            onRetryClick = { loadActivePasses() },
                            onBackClick = {
                                currentScreen = Screen.StudentDashBoard
                            },
                            onNotificationClick = {
                                currentScreen = Screen.Notifications
                            },
                            onViewDigitalPassClick = { reqId ->
                                val targetPass = activePasses.firstOrNull {
                                    it.request_id == reqId && isPassCurrentlyActive(it)
                                }
                                if (targetPass != null) {
                                    selectedPassRequestId = targetPass.request_id
                                    permissionDetailsReturnScreen = Screen.Passes
                                    currentScreen = Screen.PermissionDetails
                                    loadQrToken(targetPass.request_id)
                                } else {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "This pass is no longer active.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    loadActivePasses()
                                }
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
                    // STUDENT REQUEST DETAIL
                    // -----------------------------------------
                    Screen.StudentRequestDetail -> {
                        if (!isStudentSession) {
                            LaunchedEffect(loggedInProfile?.role, accessToken) {
                                currentScreen = when (loggedInProfile?.role?.trim()?.lowercase()) {
                                    "faculty" -> Screen.FacultyDashboard
                                    "hod" -> Screen.HodDashboard
                                    "principal" -> Screen.PrincipalDashboard
                                    else -> Screen.Login
                                }
                            }
                        } else {
                            val targetRequestId = studentRequestDetail?.id ?: selectedStudentRequestId
                            val matchingActivePass = targetRequestId?.let { id ->
                                activePasses.firstOrNull { it.request_id == id }
                            }
                            StudentRequestDetailScreen(
                                requestId = targetRequestId,
                                detail = studentRequestDetail,
                                activePass = matchingActivePass,
                                isLoading = isLoadingStudentRequestDetail,
                                isUnavailable = isStudentRequestDetailUnavailable,
                                errorMessage = studentRequestDetailError,
                                isLoadingPass = isLoadingPasses,
                                passErrorMessage = passesError,
                                onRetryClick = {
                                    selectedStudentRequestId?.let { loadStudentRequestDetail(it) }
                                },
                                onRetryPassClick = { loadActivePasses() },
                                onViewDigitalPassClick = { reqId ->
                                    selectedPassRequestId = reqId
                                    permissionDetailsReturnScreen = Screen.StudentRequestDetail
                                    currentScreen = Screen.PermissionDetails
                                    loadQrToken(reqId)
                                },
                                onBackClick = {
                                    currentScreen = studentRequestDetailReturnScreen
                                },
                                onNotificationClick = {
                                    currentScreen = Screen.Notifications
                                }
                            )
                        }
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
                                performLogout {
                                    resetStudentWorkflowState()
                                    resetHodWorkflowState()
                                }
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

                            onHelpSupportClick = openSupportEmail
                        )
                    }

                    // -----------------------------------------
                    // STUDENT NOTIFICATIONS
                    // -----------------------------------------
                    Screen.Notifications -> {
                        NotificationsScreen(
                            accessToken = accessToken,
                            userRole = "student",
                            onBackClick = {
                                currentScreen = Screen.StudentDashBoard
                            },
                            onUnreadCountChanged = { unreadNotificationCount = it },
                            onNotificationItemClick = { item ->
                                // Mark as read handled inside NotificationsScreen
                                navigateFromNotification(
                                    eventType = item.eventType,
                                    requestId = item.requestId,
                                    returnToForStudent = Screen.Notifications
                                )
                            }
                        )
                    }

                    // -----------------------------------------
                    // STUDENT PERMISSION DETAILS
                    // -----------------------------------------
                    Screen.PermissionDetails -> {
                        val requestedPassId = selectedPassRequestId?.trim()?.takeIf { it.isNotEmpty() }
                        val activePass = requestedPassId?.let { id ->
                            activePasses.firstOrNull { it.request_id == id }
                        }

                        val passDetails = activePass?.let { pass ->
                            val lastApproval = pass.approvals.maxByOrNull { it.step_order }
                            val verifierNotice = if (lastApproval?.approver_name != null) {
                                val roleText = lastApproval.approver_role?.uppercase() ?: "APPROVER"
                                "Verified by ${lastApproval.approver_name} · $roleText"
                            } else {
                                "Approved digital authorization"
                            }
                            val currentlyActive = isPassCurrentlyActive(pass)
                            val statusText = when {
                                !currentlyActive && !pass.entry_scanned_at.isNullOrBlank() -> "COMPLETED"
                                !currentlyActive -> "EXPIRED"
                                activePassStatusLabel(pass).equals("Ongoing", ignoreCase = true) -> "ONGOING"
                                else -> "VALID"
                            }
                            PermissionPassDetails(
                                requestId = pass.request_id,
                                passCode = pass.pass_code,
                                studentName = studentFullName,
                                studentId = loggedInStudentProfile?.roll_number ?: loggedInStudentRoll,
                                permissionType = pass.permission_type,
                                date = formatPassValidityDate(pass.valid_from, pass.valid_until),
                                validTime = PermissionDateTimeFormatter.formatIsoTimeRange12h(
                                    pass.valid_from,
                                    pass.valid_until
                                ),
                                destination = pass.destination?.takeIf { it.isNotBlank() }
                                    ?: pass.organization_name?.takeIf { it.isNotBlank() }
                                    ?: "Approved Destination",
                                verifierNotice = verifierNotice,
                                statusLabel = statusText,
                                isValid = currentlyActive
                            )
                        }

                        PermissionDetailsScreen(
                            passDetails = passDetails,
                            qrToken = qrToken,
                            isLoadingQr = isLoadingQr,
                            qrErrorMessage = qrError,
                            onRetryQrClick = {
                                activePass?.request_id?.let { loadQrToken(it) }
                            },
                            onBackClick = {
                                currentScreen = permissionDetailsReturnScreen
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
                        val facultyDisplayName = loggedInProfile?.full_name
                            ?.takeIf { it.isNotBlank() }
                            ?: "Faculty"
                        FacultyTypography {
                            FacultyDashboardScreen(
                                facultyName = facultyDisplayName,
                                dashboard = facultyDashboard,
                                isLoading = isLoadingFacultyDashboard,
                                errorMessage = facultyDashboardError,
                                onRetryClick = { loadFacultyDashboard() },
                                onNotificationClick = { openFacultyNotifications() },
                                onPendingRequestsClick = {
                                    selectedFacultySection = null
                                    facultyRequestFilter = FacultyRequestFilter.PENDING
                                    facultyRequestsSelectedTab = 0
                                    facultyRequests = emptyList()
                                    isLoadingFacultyRequests = true
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onApprovedRequestsClick = {
                                    selectedFacultySection = null
                                    facultyRequestFilter = FacultyRequestFilter.APPROVED
                                    facultyRequestsSelectedTab = 0
                                    facultyRequests = emptyList()
                                    isLoadingFacultyRequests = true
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onOutsideClick = {
                                    currentScreen = Screen.FacultyLive
                                },
                                onExpiredClick = {
                                    selectedFacultySection = null
                                    facultyRequestFilter = FacultyRequestFilter.EXPIRED
                                    facultyRequestsSelectedTab = 0
                                    facultyRequests = emptyList()
                                    isLoadingFacultyRequests = true
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onReportsClick = {
                                    selectedFacultySection = null
                                    facultyRequestFilter = null
                                    facultyRequestsSelectedTab = 0
                                    facultyRequests = emptyList()
                                    isLoadingFacultyRequests = true
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onAttentionClick = { requestId ->
                                    selectedFacultyRequestId = requestId
                                    facultyRequestDetail = null
                                    loadFacultyRequestDetail(requestId)
                                    currentScreen = Screen.FacultyReviewRequest
                                },
                                onQueueClick = {
                                    selectedFacultySection = null
                                    facultyRequestFilter = FacultyRequestFilter.PENDING
                                    facultyRequestsSelectedTab = 0
                                    facultyRequests = emptyList()
                                    isLoadingFacultyRequests = true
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
                    // HOD DASHBOARD
                    // -----------------------------------------
                    Screen.HodDashboard -> {
                        val hodDisplayName = loggedInProfile?.full_name
                            ?.takeIf { it.isNotBlank() }
                            ?: "HOD"
                        HodPortal(
                            accessToken = accessToken,
                            hodName = hodDisplayName,
                            employeeId = loggedInProfile?.id ?: "",
                            dashboard = hodDashboard,
                            isLoading = isLoadingHodDashboard,
                            errorMessage = hodError,
                            onRetryClick = { loadHodDashboard() },
                            onHomeTabClick = { currentScreen = Screen.HodDashboard },
                            onDeptReportsTabClick = { currentScreen = Screen.HodDashboard },
                            onLiveTabClick = { currentScreen = Screen.HodDashboard },
                            onProfileTabClick = { currentScreen = Screen.HodDashboard },
                            // HOD requests state (isolated from Faculty state)
                            hodRequests = hodRequests,
                            isLoadingHodRequests = isLoadingHodRequests,
                            hodRequestsError = hodRequestsError,
                            hodRequestDetail = hodRequestDetail,
                            isLoadingHodDetail = isLoadingHodDetail,
                            hodDetailError = hodDetailError,
                            isSubmittingHodDecision = isSubmittingHodDecision,
                            hodDecisionError = hodDecisionError,
                            // HOD department activity state
                            hodDeptActivity = hodDeptActivity,
                            isLoadingHodDeptActivity = isLoadingHodDeptActivity,
                            hodDeptActivityError = hodDeptActivityError,
                            // HOD deep-link / selected request state
                            selectedRequestId = selectedHodRequestId,
                            openRequestsQueue = pendingHodOpenRequests,
                            onDeepLinkConsumed = {
                                pendingHodOpenRequests = false
                            },
                            onClearSelectedRequest = {
                                selectedHodRequestId = null
                                hodRequestDetail = null
                                hodDetailError = null
                                hodDecisionError = null
                            },
                            // HOD requests callbacks
                            onLoadHodRequests = { loadHodRequests() },
                            onLoadHodRequestDetail = { reqId ->
                                selectedHodRequestId = reqId
                                hodRequestDetail = null
                                loadHodRequestDetail(reqId)
                            },
                            onNotificationItemClick = { item ->
                                navigateFromNotification(
                                    eventType = item.eventType,
                                    requestId = item.requestId
                                )
                            },
                            onUnreadCountChanged = { unreadNotificationCount = it },
                            onHodApproveClick = { reqId, remarks ->
                                val token = accessToken
                                if (token != null && !isSubmittingHodDecision) {
                                    isSubmittingHodDecision = true
                                    hodDecisionError = null
                                    coroutineScope.launch {
                                        hodRepository.submitDecision(
                                            accessToken = token,
                                            requestId = reqId,
                                            decision = "approved",
                                            remarks = remarks
                                        ).onSuccess {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Request approved and forwarded.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            selectedHodRequestId = null
                                            hodRequestDetail = null
                                            loadHodDashboard()
                                            loadHodRequests()
                                        }.onFailure { err ->
                                            if (!handleSessionExpiredIfNeeded(err)) {
                                                hodDecisionError = err.message ?: "Approval failed."
                                            }
                                        }
                                        isSubmittingHodDecision = false
                                    }
                                }
                            },
                            onHodRejectClick = { reqId, reason ->
                                val token = accessToken
                                if (token != null && !isSubmittingHodDecision) {
                                    isSubmittingHodDecision = true
                                    hodDecisionError = null
                                    coroutineScope.launch {
                                        hodRepository.submitDecision(
                                            accessToken = token,
                                            requestId = reqId,
                                            decision = "rejected",
                                            remarks = reason
                                        ).onSuccess {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Request rejected.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            selectedHodRequestId = null
                                            hodRequestDetail = null
                                            loadHodDashboard()
                                            loadHodRequests()
                                        }.onFailure { err ->
                                            if (!handleSessionExpiredIfNeeded(err)) {
                                                hodDecisionError = err.message ?: "Rejection failed."
                                            }
                                        }
                                        isSubmittingHodDecision = false
                                    }
                                }
                            },
                            onLoadHodDashboard = { loadHodDashboard() },
                            onLoadHodDepartmentActivity = { loadHodDepartmentActivity() },
                            onOpenDocumentClick = { url ->
                                runCatching {
                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }.onFailure {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "No application found to open document",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onSignOutClick = {
                                performLogout {
                                    resetHodWorkflowState()
                                }
                            },
                        )
                    }

                    // -----------------------------------------
                    // FACULTY SECTION OVERVIEW
                    // -----------------------------------------
                    Screen.FacultySectionOverview -> {
                        FacultyTypography {
                            SectionOverviewScreen(
                                sections = facultySections,
                                isLoading = isLoadingFacultySections,
                                errorMessage = facultySectionsError,
                                selectedCrSectionId = selectedCrSectionId,
                                sectionStudents = facultySectionStudents,
                                isLoadingStudents = isLoadingFacultySectionStudents,
                                studentsError = facultySectionStudentsError,
                                isMutatingCr = isMutatingCr,
                                mutatingCrStudentId = mutatingCrStudentId,
                                crFeedbackMessage = crFeedbackMessage,
                                crFeedbackIsWarning = crFeedbackIsWarning,
                                onRetryClick = { loadFacultySections() },
                                onNotificationClick = { openFacultyNotifications() },
                                onSectionClick = { section ->
                                    selectedFacultySection = section
                                    facultyRequestFilter = FacultyRequestFilter.PENDING
                                    facultyRequestsSelectedTab = 1
                                    facultyRequests = emptyList()
                                    isLoadingFacultyRequests = true
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onCrSectionSelected = { section ->
                                    selectedCrSectionId = section.id
                                    crFeedbackMessage = null
                                    crFeedbackIsWarning = false
                                    loadFacultySectionStudents(section.id)
                                },
                                onRetryStudentsClick = {
                                    val targetId = selectedCrSectionId ?: facultySections.firstOrNull()?.id
                                    if (targetId != null) loadFacultySectionStudents(targetId)
                                },
                                onAssignCrClick = { section, student ->
                                    assignFacultyCr(section, student)
                                },
                                onRemoveCrClick = { section, student ->
                                    removeFacultyCr(section, student)
                                },
                                onCrLimitHit = {
                                    crFeedbackMessage = "Maximum $MAX_CRS_PER_SECTION CRs allowed per section. Remove one first."
                                    crFeedbackIsWarning = true
                                },
                                onClearCrFeedback = {
                                    crFeedbackMessage = null
                                    crFeedbackIsWarning = false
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
                        val sectionLabel = selectedFacultySection?.let {
                            buildString {
                                if (it.academic_year.isNotBlank()) append("${it.academic_year} · ")
                                append("Section ${it.name}")
                            }
                        }
                        FacultyTypography {
                            PermissionRequestsScreen(
                                requests = facultyRequests,
                                isLoading = isLoadingFacultyRequests,
                                errorMessage = facultyRequestsError,
                                sectionLabel = sectionLabel,
                                sectionStudentCount = selectedFacultySection?.student_count,
                                searchQuery = facultyRequestSearch,
                                onSearchQueryChange = { facultyRequestSearch = it },
                                selectedFilter = facultyRequestFilter,
                                onFilterSelected = { newFilter ->
                                    if (newFilter != facultyRequestFilter) {
                                        facultyRequestFilter = newFilter
                                        facultyRequests = emptyList()
                                        facultyRequestsError = null
                                        isLoadingFacultyRequests = true
                                    }
                                },
                                selectedBottomTabIndex = facultyRequestsSelectedTab,
                                onClearSectionFilter = { selectedFacultySection = null },
                                onRetryClick = { loadFacultyRequests() },
                                onNotificationClick = { openFacultyNotifications() },
                                onRequestClick = { requestId ->
                                    selectedFacultyRequestId = requestId
                                    facultyRequestDetail = null
                                    loadFacultyRequestDetail(requestId)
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
                            ReviewRequestScreen(
                                detail = facultyRequestDetail,
                                isLoading = isLoadingFacultyDetail,
                                errorMessage = facultyDetailError,
                                isSubmitting = isSubmittingFacultyDecision,
                                decisionError = facultyDecisionError,
                                onRetryClick = {
                                    selectedFacultyRequestId?.let { loadFacultyRequestDetail(it) }
                                },
                                onBackClick = {
                                    currentScreen = Screen.FacultyPermissionRequests
                                },
                                onNotificationClick = { openFacultyNotifications() },
                                onOpenDocumentClick = { doc ->
                                    val url = doc.signed_url
                                    if (!url.isNullOrBlank()) {
                                        runCatching {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }.onFailure {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "No application found to open ${doc.file_name}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onApproveClick = { remarks ->
                                    val token = accessToken ?: return@ReviewRequestScreen
                                    val reqId = selectedFacultyRequestId ?: return@ReviewRequestScreen
                                    if (!isSubmittingFacultyDecision) {
                                        isSubmittingFacultyDecision = true
                                        facultyDecisionError = null
                                        coroutineScope.launch {
                                            facultyRepository.submitDecision(
                                                accessToken = token,
                                                requestId = reqId,
                                                decision = "approved",
                                                remarks = remarks
                                            ).onSuccess {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Request approved and forwarded.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                loadFacultyDashboard()
                                                loadFacultySections()
                                                loadFacultyRequests()
                                                currentScreen = Screen.FacultyPermissionRequests
                                            }.onFailure { err ->
                                                if (!handleSessionExpiredIfNeeded(err)) {
                                                    facultyDecisionError = err.message ?: "Approval failed."
                                                }
                                            }
                                            isSubmittingFacultyDecision = false
                                        }
                                    }
                                },
                                onRejectClick = { reason ->
                                    val token = accessToken ?: return@ReviewRequestScreen
                                    val reqId = selectedFacultyRequestId ?: return@ReviewRequestScreen
                                    if (!isSubmittingFacultyDecision) {
                                        isSubmittingFacultyDecision = true
                                        facultyDecisionError = null
                                        coroutineScope.launch {
                                            facultyRepository.submitDecision(
                                                accessToken = token,
                                                requestId = reqId,
                                                decision = "rejected",
                                                remarks = reason
                                            ).onSuccess {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Request rejected.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                loadFacultyDashboard()
                                                loadFacultySections()
                                                loadFacultyRequests()
                                                currentScreen = Screen.FacultyPermissionRequests
                                            }.onFailure { err ->
                                                if (!handleSessionExpiredIfNeeded(err)) {
                                                    facultyDecisionError = err.message ?: "Rejection failed."
                                                }
                                            }
                                            isSubmittingFacultyDecision = false
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY LIVE
                    // -----------------------------------------
                    Screen.FacultyLive -> {
                        FacultyTypography {
                            CurrentlyOutsideScreen(
                                students = facultyOutsideStudents,
                                isLoading = isLoadingFacultyOutside,
                                errorMessage = facultyOutsideError,
                                onRetryClick = { loadFacultyCurrentlyOutside() },
                                onNotificationClick = { openFacultyNotifications() },
                                onViewPassClick = { requestId ->
                                    selectedFacultyRequestId = requestId
                                    facultyRequestDetail = null
                                    loadFacultyRequestDetail(requestId)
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
                    // FACULTY OVERVIEW
                    // -----------------------------------------
                    Screen.FacultyOverview -> {
                        FacultyTypography {
                            FacultyOverviewScreen(
                                onNotificationClick = { openFacultyNotifications() },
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
                            FacultyReportsScreen(
                                onNotificationClick = { openFacultyNotifications() }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY NOTIFICATIONS
                    // -----------------------------------------
                    Screen.FacultyNotifications -> {
                        FacultyTypography {
                            FacultyNotificationsScreen(
                                notifications = facultyNotifications,
                                isLoading = isLoadingFacultyNotifications,
                                isClearingAll = isClearingFacultyNotifications,
                                errorMessage = facultyNotificationsError,
                                userRole = "faculty",
                                onBackClick = {
                                    currentScreen = facultyNotificationsReturnScreen
                                },
                                onRetryClick = {
                                    loadFacultyNotifications()
                                },
                                onClearAllClick = {
                                    clearAllFacultyNotifications()
                                },
                                onNotificationClick = { dto ->
                                    if (!dto.is_read) {
                                        markFacultyNotificationAsRead(dto.id)
                                    }
                                    val dest = NotificationNavigator.destinationKey(
                                        eventType = dto.event_type,
                                        requestId = dto.request_id,
                                        userRole = loggedInProfile?.role
                                    )
                                    if (dest != null && dest != NotificationNavigator.DEST_NOTIFICATIONS) {
                                        navigateFromNotification(
                                            eventType = dto.event_type,
                                            requestId = dto.request_id,
                                            returnToForStudent = Screen.Notifications
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // -----------------------------------------
                    // FACULTY PROFILE
                    // -----------------------------------------
                    Screen.FacultyProfile -> {
                        val facultyFullName = loggedInProfile?.full_name
                            ?.takeIf { it.isNotBlank() }
                            ?: "Faculty"
                        val deptName = facultyProfile?.department_name?.takeIf { it.isNotBlank() }
                            ?: facultyDashboard?.department_name?.takeIf { it.isNotBlank() }
                            ?: "Unavailable"
                        val empId = facultyProfile?.employee_id?.takeIf { it.isNotBlank() }
                            ?: loggedInProfile?.college_id
                            ?: "Unavailable"
                        val sectionsSummary = facultyProfile?.assigned_sections
                            ?.takeIf { it.isNotEmpty() }
                            ?.joinToString(", ")
                            ?: "None assigned"

                        FacultyTypography {
                            FacultyProfileScreen(
                                facultyName = facultyFullName,
                                employeeId = empId,
                                department = deptName,
                                sectionsSummary = sectionsSummary,
                                onSignOutClick = {
                                    performLogout {
                                        resetFacultyWorkflowState()
                                        resetHodWorkflowState()
                                    }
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
                    // PRINCIPAL DASHBOARD
                    // -----------------------------------------
                    Screen.PrincipalDashboard -> {
                        val principalDisplayName = loggedInProfile?.full_name
                            ?.takeIf { it.isNotBlank() }
                            ?: "Principal"
                        PrincipalDashboardScreen(
                            principalName = principalDisplayName,
                            dashboard = principalDashboard,
                            isLoading = isLoadingPrincipalDashboard,
                            errorMessage = principalDashboardError,
                            onRetryClick = { loadPrincipalDashboard() },
                            onNotificationClick = { openPrincipalNotifications() },
                            onAttentionRequestClick = { requestId ->
                                selectedPrincipalRequestId = requestId
                                principalRequestDetail = null
                                loadPrincipalRequestDetail(requestId)
                                currentScreen = Screen.PrincipalReviewRequest
                            },
                            onReviewApprovalsClick = {
                                principalQueueFilter = PrincipalQueueFilter.AWAITING_PRINCIPAL
                                currentScreen = Screen.PrincipalPendingApprovals
                            },
                            onViewLiveClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onDepartmentReportsClick = {
                                currentScreen = Screen.PrincipalDepartmentActivity
                            },
                            onApprovalRulesClick = {
                                principalQueueFilter = PrincipalQueueFilter.ALL
                                currentScreen = Screen.PrincipalPendingApprovals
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
                    // PRINCIPAL PENDING APPROVALS & HISTORY
                    // -----------------------------------------
                    Screen.PrincipalPendingApprovals -> {
                        PrincipalPendingApprovalsScreen(
                            requests = principalRequests,
                            isLoading = isLoadingPrincipalRequests,
                            errorMessage = principalRequestsError,
                            selectedFilter = principalQueueFilter,
                            onFilterSelected = { principalQueueFilter = it },
                            searchQuery = principalSearchQuery,
                            onSearchQueryChange = { principalSearchQuery = it },
                            onRetryClick = { loadPrincipalRequests() },
                            onBackClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onNotificationClick = { openPrincipalNotifications() },
                            onRequestClick = { requestId ->
                                selectedPrincipalRequestId = requestId
                                principalRequestDetail = null
                                loadPrincipalRequestDetail(requestId)
                                currentScreen = Screen.PrincipalReviewRequest
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL REVIEW REQUEST
                    // -----------------------------------------
                    Screen.PrincipalReviewRequest -> {
                        PrincipalReviewRequestScreen(
                            detail = principalRequestDetail,
                            isLoading = isLoadingPrincipalDetail,
                            errorMessage = principalDetailError,
                            isSubmitting = isSubmittingPrincipalDecision,
                            decisionError = principalDecisionError,
                            onRetryClick = {
                                loadPrincipalRequestDetail(selectedPrincipalRequestId)
                            },
                            onBackClick = {
                                currentScreen = Screen.PrincipalPendingApprovals
                            },
                            onNotificationClick = { openPrincipalNotifications() },
                            onDocumentClick = { doc ->
                                val url = doc.signed_url
                                if (!url.isNullOrBlank()) {
                                    runCatching {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }.onFailure {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "No application found to open ${doc.file_name}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            onApproveClick = { remarks ->
                                val token = accessToken ?: return@PrincipalReviewRequestScreen
                                val reqId = selectedPrincipalRequestId
                                if (!isSubmittingPrincipalDecision) {
                                    isSubmittingPrincipalDecision = true
                                    principalDecisionError = null
                                    coroutineScope.launch {
                                        principalRepository.submitDecision(
                                            accessToken = token,
                                            requestId = reqId,
                                            decision = "approved",
                                            remarks = remarks
                                        ).onSuccess {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Permission approved and digital pass issued.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            loadPrincipalDashboard()
                                            loadPrincipalRequests()
                                            currentScreen = Screen.PrincipalPendingApprovals
                                        }.onFailure { err ->
                                            if (!handleSessionExpiredIfNeeded(err)) {
                                                principalDecisionError = err.message ?: "Approval failed."
                                            }
                                        }
                                        isSubmittingPrincipalDecision = false
                                    }
                                }
                            },
                            onRejectClick = { reason ->
                                val token = accessToken ?: return@PrincipalReviewRequestScreen
                                val reqId = selectedPrincipalRequestId
                                if (!isSubmittingPrincipalDecision) {
                                    isSubmittingPrincipalDecision = true
                                    principalDecisionError = null
                                    coroutineScope.launch {
                                        principalRepository.submitDecision(
                                            accessToken = token,
                                            requestId = reqId,
                                            decision = "rejected",
                                            remarks = reason
                                        ).onSuccess {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Request rejected.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            loadPrincipalDashboard()
                                            loadPrincipalRequests()
                                            currentScreen = Screen.PrincipalPendingApprovals
                                        }.onFailure { err ->
                                            if (!handleSessionExpiredIfNeeded(err)) {
                                                principalDecisionError = err.message ?: "Rejection failed."
                                            }
                                        }
                                        isSubmittingPrincipalDecision = false
                                    }
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL CURRENTLY OUTSIDE
                    // -----------------------------------------
                    Screen.PrincipalCurrentlyOutside -> {
                        PrincipalCurrentlyOutsideScreen(
                            students = principalOutsideStudents,
                            departments = principalDeptActivity?.departments.orEmpty(),
                            isLoading = isLoadingPrincipalOutside,
                            errorMessage = principalOutsideError,
                            onRetryClick = { loadPrincipalOutside() },
                            onNotificationClick = { openPrincipalNotifications() },
                            onViewPassClick = { reqId ->
                                selectedPrincipalRequestId = reqId
                                principalRequestDetail = null
                                loadPrincipalRequestDetail(reqId)
                                currentScreen = Screen.PrincipalReviewRequest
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
                            activity = principalDeptActivity,
                            selectedDepartmentId = principalActivityDeptId,
                            selectedMonth = principalActivityMonth,
                            isLoading = isLoadingPrincipalActivity,
                            errorMessage = principalActivityError,
                            onRetryClick = { loadPrincipalDepartmentActivity() },
                            onBackClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onNotificationClick = { openPrincipalNotifications() },
                            onMonthSelected = { month ->
                                principalActivityMonth = month
                                loadPrincipalDepartmentActivity(principalActivityDeptId, month)
                            },
                            onDepartmentSelected = { deptId ->
                                principalActivityDeptId = deptId
                                loadPrincipalDepartmentActivity(deptId, principalActivityMonth)
                            },
                            onLiveSnapshotClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onPermissionHistoryClick = {
                                principalQueueFilter = PrincipalQueueFilter.ALL
                                currentScreen = Screen.PrincipalPendingApprovals
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL NOTIFICATIONS
                    // -----------------------------------------
                    Screen.PrincipalNotifications -> {
                        PrincipalNotificationsScreen(
                            accessToken = accessToken,
                            onBackClick = {
                                currentScreen = principalNotificationsReturnScreen
                            },
                            onUnreadCountChanged = { unreadNotificationCount = it },
                            onHomeNavClick = {
                                currentScreen = Screen.PrincipalDashboard
                            },
                            onMySectionsNavClick = onPrincipalSectionsUnavailable,
                            onLiveNavClick = {
                                currentScreen = Screen.PrincipalCurrentlyOutside
                            },
                            onProfileNavClick = {
                                currentScreen = Screen.PrincipalProfile
                            },
                            onNotificationDtoClick = { dto ->
                                val dest = NotificationNavigator.destinationKey(
                                    eventType = dto.event_type,
                                    requestId = dto.request_id,
                                    userRole = loggedInProfile?.role
                                )
                                if (dest != null && dest != NotificationNavigator.DEST_NOTIFICATIONS) {
                                    navigateFromNotification(
                                        eventType = dto.event_type,
                                        requestId = dto.request_id,
                                        roleOverride = "principal"
                                    )
                                }
                            }
                        )
                    }

                    // -----------------------------------------
                    // PRINCIPAL PROFILE
                    // -----------------------------------------
                    Screen.PrincipalProfile -> {
                        val principalFullName = loggedInProfile?.full_name
                            ?.takeIf { it.isNotBlank() }
                            ?: "Principal"
                        val principalEmpId = principalProfile?.employee_id?.takeIf { it.isNotBlank() }
                            ?: loggedInProfile?.college_id
                            ?: "Unavailable"
                        val principalDept = principalProfile?.department_name ?: "All Departments"
                        val principalDesignation = principalProfile?.designation ?: "Principal"
                        val principalScope = principalProfile?.approval_scope ?: "Institution-wide"

                        PrincipalProfileScreen(
                            profileData = PrincipalProfileData(
                                name = principalFullName,
                                initials = FacultyFormatters.initials(principalFullName),
                                designation = "$principalDesignation · $principalDept",
                                employeeId = principalEmpId,
                                department = principalDept,
                                approvalScope = principalScope
                            ),
                            onNotificationPreferencesClick = {
                                currentScreen = Screen.PrincipalNotifications
                            },
                            onApprovalRulesClick = {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Approval rules: $principalScope active",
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
                            onHelpSupportClick = openSupportEmail,
                            onSignOutClick = {
                                performLogout {
                                    resetPrincipalWorkflowState()
                                    resetHodWorkflowState()
                                }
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

        override fun onNewIntent(intent: Intent) {
            super.onNewIntent(intent)
            setIntent(intent)
            if (hasNotificationTapExtra(intent)) {
                onNotificationTapReceived?.invoke(intent)
            }
        }
    }
