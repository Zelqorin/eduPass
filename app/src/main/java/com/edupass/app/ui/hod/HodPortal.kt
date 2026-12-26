package com.edupass.app.ui.hod

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.edupass.app.data.remote.dto.FacultyRequestDetailDto
import com.edupass.app.data.remote.dto.FacultyRequestSummaryDto
import com.edupass.app.data.remote.dto.HodDashboardDto
import com.edupass.app.ui.components.EduPassTopHeader
import com.edupass.app.ui.faculty.FacultyBottomNavBar
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyTypography
import com.edupass.app.ui.faculty.live.CurrentlyOutsideScreen
import com.edupass.app.ui.faculty.profile.FacultyProfileScreen
import com.edupass.app.ui.faculty.requests.FacultyRequestFilter
import com.edupass.app.ui.faculty.requests.PermissionRequestsScreen
import com.edupass.app.ui.faculty.requests.ReviewRequestScreen
import com.edupass.app.ui.faculty.sections.SectionOverviewScreen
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
    onSectionsTabClick: () -> Unit = {},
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
    // HOD requests callbacks
    onLoadHodRequests: () -> Unit = {},
    onLoadHodRequestDetail: (String) -> Unit = {},
    onHodApproveClick: (String, String?) -> Unit = { _, _ -> },
    onHodRejectClick: (String, String?) -> Unit = { _, _ -> },
    onLoadHodDashboard: () -> Unit = {},
    onOpenDocumentClick: (String) -> Unit = {},
) {
    var activeTab by remember { mutableStateOf(HodTab.HOME) }
    var showNotifications by remember { mutableStateOf(false) }
    var showRequests by remember { mutableStateOf(false) }
    var selectedRequest by remember { mutableStateOf<FacultyRequestDetailDto?>(null) }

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
            PermissionRequestsScreen(
                requests = hodRequests,
                isLoading = isLoadingHodRequests,
                errorMessage = hodRequestsError,
                showBottomBar = false,
                onRetryClick = onLoadHodRequests,
                onNotificationClick = { showNotifications = true },
                onRequestClick = { requestId ->
                    selectedRequest = null
                    onLoadHodRequestDetail(requestId)
                },
                onHomeTabClick = {
                    showRequests = false
                    activeTab = HodTab.HOME
                },
                onSectionsTabClick = {
                    showRequests = false
                    activeTab = HodTab.SECTIONS
                },
                onLiveTabClick = {
                    showRequests = false
                    activeTab = HodTab.LIVE
                },
                onProfileTabClick = {
                    showRequests = false
                    activeTab = HodTab.PROFILE
                }
            )
        } else {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = FacultyColors.Background,
                topBar = {
                    EduPassTopHeader(onNotificationClick = { showNotifications = true })
                },
                bottomBar = {
                    FacultyBottomNavBar(
                        selectedTabIndex = when (activeTab) {
                            HodTab.HOME -> 0
                            HodTab.SECTIONS -> 1
                            HodTab.LIVE -> 2
                            HodTab.PROFILE -> 3
                        },
                        onTabSelected = { index ->
                            when (index) {
                                0 -> { activeTab = HodTab.HOME; onHomeTabClick() }
                                1 -> { activeTab = HodTab.SECTIONS; onSectionsTabClick() }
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
                        HodTab.SECTIONS -> {
                            SectionOverviewScreen(
                                sections = emptyList(),
                                isLoading = false,
                                errorMessage = null,
                                showBottomBar = false,
                                onHomeTabClick = { activeTab = HodTab.HOME },
                                onSectionsTabClick = { activeTab = HodTab.SECTIONS },
                                onLiveTabClick = { activeTab = HodTab.LIVE },
                                onProfileTabClick = { activeTab = HodTab.PROFILE }
                            )
                        }
                        HodTab.LIVE -> {
                            CurrentlyOutsideScreen(
                                students = emptyList(),
                                isLoading = false,
                                errorMessage = null,
                                showBottomBar = false,
                                onHomeTabClick = { activeTab = HodTab.HOME },
                                onSectionsTabClick = { activeTab = HodTab.SECTIONS },
                                onLiveTabClick = { activeTab = HodTab.LIVE },
                                onProfileTabClick = { activeTab = HodTab.PROFILE }
                            )
                        }
                        HodTab.PROFILE -> {
                            FacultyProfileScreen(
                                facultyName = hodName,
                                employeeId = employeeId,
                                department = resolveHodDepartmentName(hodName, dashboard?.department_name),
                                sectionsSummary = "${dashboard?.department_sections ?: 0} sections",
                                showBottomBar = false,
                                onHomeTabClick = { activeTab = HodTab.HOME },
                                onSectionsTabClick = { activeTab = HodTab.SECTIONS },
                                onLiveTabClick = { activeTab = HodTab.LIVE },
                                onProfileTabClick = { activeTab = HodTab.PROFILE }
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class HodTab {
    HOME, SECTIONS, LIVE, PROFILE
}
