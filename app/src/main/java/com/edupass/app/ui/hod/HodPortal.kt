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
    // HOD deep-link / selected request state
    selectedRequestId: String? = null,
    openRequestsQueue: Boolean = false,
    onDeepLinkConsumed: () -> Unit = {},
    onClearSelectedRequest: () -> Unit = {},
    // HOD requests callbacks
    onLoadHodRequests: () -> Unit = {},
    onLoadHodRequestDetail: (String) -> Unit = {},
    onHodApproveClick: (String, String?) -> Unit = { _, _ -> },
    onHodRejectClick: (String, String?) -> Unit = { _, _ -> },
    onLoadHodDashboard: () -> Unit = {},
    onLoadHodDepartmentActivity: () -> Unit = {},
    onOpenDocumentClick: (String) -> Unit = {},
    onNotificationItemClick: (com.edupass.app.ui.student.notifications.NotificationItem) -> Unit = {},
    onUnreadCountChanged: (Int) -> Unit = {},
    onSignOutClick: () -> Unit = {},
) {
    var activeTab by remember { mutableStateOf(HodTab.HOME) }
    var showNotifications by remember { mutableStateOf(false) }
    var showRequests by remember { mutableStateOf(false) }
    var selectedQueueFilter by remember { mutableStateOf(HodRequestFilter.PENDING) }
    var selectedRequest by remember { mutableStateOf<FacultyRequestDetailDto?>(null) }

    // Sync deep-link requests queue trigger
    LaunchedEffect(openRequestsQueue) {
        if (openRequestsQueue) {
            showNotifications = false
            activeTab = HodTab.HOME
            showRequests = true
            onDeepLinkConsumed()
        }
    }

    // Sync deep-link or list-tapped request id
    LaunchedEffect(selectedRequestId) {
        if (selectedRequestId != null) {
            showNotifications = false
            activeTab = HodTab.HOME
        }
    }

    // Sync hodRequestDetail prop into local state so ReviewRequestScreen can show
    LaunchedEffect(hodRequestDetail) {
        selectedRequest = hodRequestDetail
    }

    val isShowingReviewDetail = selectedRequestId != null || selectedRequest != null

    // BackHandler priority: notifications overlay > review detail > requests list > tab navigation
    BackHandler(enabled = showNotifications) {
        showNotifications = false
    }
    BackHandler(enabled = isShowingReviewDetail && !showNotifications) {
        selectedRequest = null
        onClearSelectedRequest()
    }
    BackHandler(enabled = showRequests && !isShowingReviewDetail && !showNotifications) {
        showRequests = false
    }
    BackHandler(enabled = activeTab != HodTab.HOME && !showRequests && !isShowingReviewDetail && !showNotifications) {
        activeTab = HodTab.HOME
    }

    if (showNotifications) {
            NotificationsScreen(
                accessToken = accessToken,
                userRole = "hod",
                onBackClick = { showNotifications = false },
                onNotificationHeaderClick = { showNotifications = false },
                onUnreadCountChanged = onUnreadCountChanged,
                onNotificationItemClick = { item ->
                    showNotifications = false
                    onNotificationItemClick(item)
                }
            )
        } else if (isShowingReviewDetail) {
            val detail = selectedRequest?.takeIf { selectedRequestId == null || it.id == selectedRequestId }
            val retryRequestId = selectedRequestId ?: detail?.id
            ReviewRequestScreen(
                detail = detail,
                isLoading = isLoadingHodDetail,
                errorMessage = hodDetailError,
                isSubmitting = isSubmittingHodDecision,
                decisionError = hodDecisionError,
                canAct = detail?.can_hod_act == true,
                decisionTitle = "HOD decision",
                onRetryClick = {
                    retryRequestId?.let { onLoadHodRequestDetail(it) }
                },
                onBackClick = {
                    selectedRequest = null
                    onClearSelectedRequest()
                },
                onOpenDocumentClick = { doc ->
                    val url = doc.signed_url
                    if (!url.isNullOrBlank()) {
                        onOpenDocumentClick(url)
                    }
                },
                onApproveClick = { remarks ->
                    val token = accessToken
                    val targetId = selectedRequest?.id ?: selectedRequestId
                    if (token != null && !isSubmittingHodDecision && targetId != null) {
                        onHodApproveClick(targetId, remarks)
                    }
                },
                onRejectClick = { reason ->
                    val token = accessToken
                    val targetId = selectedRequest?.id ?: selectedRequestId
                    if (token != null && !isSubmittingHodDecision && targetId != null) {
                        onHodRejectClick(targetId, reason)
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
                    it.hod_decision_status?.equals("pending", ignoreCase = true)
                        ?: (it.can_hod_act ||
                            (it.status.equals("pending", ignoreCase = true) &&
                                it.current_approver_role.equals("hod", ignoreCase = true)))
                },
                studentCount = null,
                initialFilter = selectedQueueFilter,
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
                                onPendingRequestsClick = {
                                    selectedQueueFilter = HodRequestFilter.PENDING
                                    showRequests = true
                                    onLoadHodRequests()
                                },
                                onApprovedRequestsClick = {
                                    selectedQueueFilter = HodRequestFilter.APPROVED
                                    showRequests = true
                                    onLoadHodRequests()
                                },
                                onOutsideClick = { activeTab = HodTab.LIVE },
                                onRejectedClick = {
                                    selectedQueueFilter = HodRequestFilter.REJECTED
                                    showRequests = true
                                    onLoadHodRequests()
                                },
                                onReportsClick = {
                                    selectedQueueFilter = HodRequestFilter.ALL
                                    showRequests = true
                                    onLoadHodRequests()
                                },
                                onQueueClick = {
                                    selectedQueueFilter = HodRequestFilter.PENDING
                                    showRequests = true
                                    onLoadHodRequests()
                                }
                            )
                        }
                        HodTab.DEPT_REPORTS -> {
                            HodDepartmentReportsScreen(
                                modifier = Modifier.fillMaxSize().padding(innerPadding),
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
                                modifier = Modifier.fillMaxSize().padding(innerPadding),
                                students = emptyList(),
                                isLoading = false,
                                errorMessage = null,
                                showTopBar = false,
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

private enum class HodTab {
    HOME, DEPT_REPORTS, LIVE, PROFILE
}
