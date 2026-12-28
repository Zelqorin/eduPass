package com.edupass.app.ui.hod

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.data.remote.dto.HodDashboardDto
import com.edupass.app.data.remote.dto.PrincipalDepartmentActivityDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.live.CurrentlyOutsideScreen
import com.edupass.app.ui.faculty.profile.FacultyProfileScreen
import com.edupass.app.ui.faculty.requests.FacultyRequestFilter
import com.edupass.app.ui.faculty.requests.PermissionRequestsScreen
import com.edupass.app.ui.faculty.requests.ReviewRequestScreen
import com.edupass.app.ui.hod.HodBottomNavBar
import com.edupass.app.ui.hod.HodDepartmentReportsScreen
import com.edupass.app.ui.hod.resolveHodDepartmentName
import com.edupass.app.ui.student.notifications.NotificationsScreen
import com.edupass.app.ui.theme.EduPassTheme

@Composable
fun HodPortal(
    modifier: Modifier = Modifier,
    accessToken: String? = null,
    hodName: String,
    employeeId: String,
    dashboard: HodDashboardDto? = null,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetryClick: () -> Unit = {},
    onHomeTabClick: () -> Unit = {},
    onDeptReportsTabClick: () -> Unit = {},
    onLiveTabClick: () -> Unit = {},
    onProfileTabClick: () -> Unit = {},
    // HOD requests state
    hodRequests: List<FacultyRequestSummaryDto> = emptyList(),
    isLoadingHodRequests: Boolean = false,
    hodRequestsError: String? = null,
    hodRequestDetail: FacultyRequestDetailDto? = null,
    isLoadingHodDetail: Boolean = false,
    hodDetailError: String? = null,
    isSubmittingHodDecision: Boolean = false,
    hodDecisionError: String? = null,
    // HOD department activity state
    hodDeptActivity: PrincipalDepartmentActivityDto? = null,
    isLoadingHodDeptActivity: Boolean = false,
    hodDeptActivityError: String? = null,
    // HOD requests callbacks
    onLoadHodRequests: () -> Unit = {},
    onLoadHodRequestDetail: (String) -> Unit = {},
    onHodApproveClick: (String, String?) -> Unit = { _, _ -> },
    onHodRejectClick: (String, String?) -> Unit = { _, _ -> },
    onLoadHodDashboard: () -> Unit = {},
    onLoadHodDepartmentActivity: () -> Unit = {},
    onOpenDocumentClick: (String) -> Unit = {},
    onSignOutClick: () -> Unit = {},
) {
    var activeTab by remember { mutableStateOf(HodTab.HOME) }
    var showNotifications by remember { mutableStateOf(false) }
    var showRequests by remember { mutableStateOf(false) }
    var selectedRequest by remember { mutableStateOf<FacultyRequestDetailDto?>(null) }

    // Sync hodRequestDetail prop into local state so ReviewRequestScreen can show
    LaunchedEffect(hodRequestDetail) {
        selectedRequest = hodRequestDetail
    }

    // BackHandler priority: notifications overlay > review detail > requests list > tab navigation
    BackHandler(enabled = showNotifications) {
        showNotifications = false
    }
    BackHandler(enabled = selectedRequest != null && !showNotifications) {
        selectedRequest = null
    }
    BackHandler(enabled = showRequests && selectedRequest == null && !showNotifications) {
        showRequests = false
    }
    BackHandler(enabled = activeTab != HodTab.HOME && showRequests == false && selectedRequest == null && !showNotifications) {
        activeTab = HodTab.HOME
    }

    EduPassTheme {
        if (showNotifications) {
            NotificationsScreen(
                accessToken = accessToken,
                onBackClick = { showNotifications = false },
                onNotificationHeaderClick = { showNotifications = false },
                onNotificationItemClick = { _ ->
                    // Keep interaction inside HOD — never navigate to Student screens
                }
            )
        } else if (selectedRequest != null) {
            val detail = selectedRequest
            ReviewRequestScreen(
                detail = detail,
                isLoading = isLoadingHodDetail,
                errorMessage = hodDetailError,
                isSubmitting = isSubmittingHodDecision,
                decisionError = hodDecisionError,
                onRetryClick = {
                    detail?.id?.let { onLoadHodRequestDetail(it) }
                },
                onBackClick = {
                    selectedRequest = null
                },
                onOpenDocumentClick = { doc ->
                    val url = doc.signed_url
                    if (!url.isNullOrBlank()) {
                        onOpenDocumentClick(url)
                    }
                },
                onApproveClick = { remarks ->
                    val token = accessToken
                    if (token != null && !isSubmittingHodDecision) {
                        selectedRequest?.id?.let { reqId: String ->
                            onHodApproveClick(reqId, remarks)
                        }
                    }
                },
                onRejectClick = { reason ->
                    val token = accessToken
                    if (token != null && !isSubmittingHodDecision) {
                        selectedRequest?.id?.let { reqId: String ->
                            onHodRejectClick(reqId, reason)
                        }
                    }
                },
            )
        } else if (showRequests) {
            HodPermissionRequestsScreen(
                requests = hodRequests,
                isLoading = isLoadingHodRequests,
                errorMessage = hodRequestsError,
                departmentName = resolveHodDepartmentName(hodName, dashboard?.department_name),
                pendingCount = hodRequests.count {
                    it.status.contains("pending", ignoreCase = true) ||
                        it.status.contains("awaiting", ignoreCase = true)
                },
                studentCount = null,
                onRetryClick = onLoadHodRequests,
                onNotificationClick = { showNotifications = true },
                onRequestClick = { requestId ->
                    onLoadHodRequestDetail(requestId)
                },
                bottomBar = {
                    HodBottomNavBar(
                        selectedTabIndex = 0,
                        onTabSelected = { index ->
                            showRequests = false
                            when (index) {
                                0 -> { activeTab = HodTab.HOME; onHomeTabClick() }
                                1 -> { activeTab = HodTab.DEPT_REPORTS; onDeptReportsTabClick(); onLoadHodDepartmentActivity() }
                                2 -> { activeTab = HodTab.LIVE; onLiveTabClick() }
                                3 -> { activeTab = HodTab.PROFILE; onProfileTabClick() }
                            }
                        }
                    )
                }
            )
        } else if (activeTab == HodTab.PROFILE) {
            // Profile at top level — outside HodPortal's nested Scaffold.
            // Prevents double topBar (FacultyProfileScreen has its own Scaffold)
            // and ensures scrollable content clears HodBottomNavBar via weight(1f).
            Column(modifier = Modifier.fillMaxSize()) {
                FacultyProfileScreen(
                    modifier = Modifier.weight(1f),
                    facultyName = hodName,
                    employeeId = employeeId,
                    department = resolveHodDepartmentName(hodName, dashboard?.department_name),
                    sectionsSummary = "${dashboard?.department_sections ?: 0} sections",
                    showBottomBar = false,
                    onSignOutClick = onSignOutClick,
                    onHomeTabClick = { activeTab = HodTab.HOME },
                    onLiveTabClick = { activeTab = HodTab.LIVE },
                    onProfileTabClick = { activeTab = HodTab.PROFILE }
                )
                HodBottomNavBar(
                    selectedTabIndex = 3,
                    onTabSelected = { index ->
                        showRequests = false
                        when (index) {
                            0 -> { activeTab = HodTab.HOME; onHomeTabClick() }
                            1 -> { activeTab = HodTab.DEPT_REPORTS; onDeptReportsTabClick(); onLoadHodDepartmentActivity() }
                            2 -> { activeTab = HodTab.LIVE; onLiveTabClick() }
                            3 -> { activeTab = HodTab.PROFILE; onProfileTabClick() }
                        }
                    }
                )
            }
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = FacultyColors.Background,
                topBar = {
                    Surface(
                        color = FacultyColors.Background,
                        shadowElevation = 0.dp
                    ) {
                        EduPassTopHeader(onNotificationClick = { showNotifications = true })
                    }
                },
                bottomBar = {
                    HodBottomNavBar(
                        selectedTabIndex = when (activeTab) {
                            HodTab.HOME -> 0
                            HodTab.DEPT_REPORTS -> 1
                            HodTab.LIVE -> 2
                            HodTab.PROFILE -> 3
                        },
                        onTabSelected = { index ->
                            when (index) {
                                0 -> { activeTab = HodTab.HOME; onHomeTabClick() }
                                1 -> { activeTab = HodTab.DEPT_REPORTS; onDeptReportsTabClick(); onLoadHodDepartmentActivity() }
                                2 -> { activeTab = HodTab.LIVE; onLiveTabClick() }
                                3 -> { activeTab = HodTab.PROFILE; onProfileTabClick() }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                FacultyTypography {
                    when (activeTab) {
                        HodTab.HOME -> {
                            HodDashboardScreen(
                                modifier = Modifier.fillMaxSize().padding(innerPadding),
                                hodName = hodName,
                                dashboard = dashboard,
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                onRetryClick = onRetryClick,
                                onNotificationClick = { showNotifications = true },
                                onPendingRequestsClick = { showRequests = true },
                                onApprovedRequestsClick = { showRequests = true },
                                onOutsideClick = { activeTab = HodTab.LIVE },
                                onRejectedClick = { showRequests = true },
                                onReportsClick = { showRequests = true },
                                onQueueClick = { showRequests = true }
                            )
                        }
                        HodTab.DEPT_REPORTS -> {
                            HodDepartmentReportsScreen(
                                activity = hodDeptActivity,
                                departmentName = resolveHodDepartmentName(hodName, dashboard?.department_name),
                                selectedMonth = null,
                                isLoading = isLoadingHodDeptActivity,
                                errorMessage = hodDeptActivityError,
                                onRetryClick = onLoadHodDepartmentActivity,
                                onBackClick = {
                                    activeTab = HodTab.HOME
                                },
                                onMonthSelected = { month ->
                                    onLoadHodDepartmentActivity()
                                },
                                onLiveSnapshotClick = {},
                                onPermissionHistoryClick = {}
                            )
                        }
                        HodTab.LIVE -> {
                            CurrentlyOutsideScreen(
                                students = emptyList(),
                                isLoading = false,
                                errorMessage = null,
                                showBottomBar = false,
                                onHomeTabClick = { activeTab = HodTab.HOME },
                                onSectionsTabClick = { activeTab = HodTab.HOME },
                                onLiveTabClick = { activeTab = HodTab.LIVE },
                            )
                        }
                        else -> { /* PROFILE handled above the Scaffold */ }
                    }
                }
            }
        }
    }
}

private enum class HodTab {
    HOME, DEPT_REPORTS, LIVE, PROFILE
}
