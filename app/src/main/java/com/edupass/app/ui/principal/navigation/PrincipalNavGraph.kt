package com.edupass.app.ui.principal.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.edupass.app.ui.principal.approvals.PrincipalPendingApprovalsScreen
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestData
import com.edupass.app.ui.principal.approvals.PrincipalReviewRequestScreen
import com.edupass.app.ui.principal.dashboard.PrincipalDashboardScreen
import com.edupass.app.ui.principal.live.PrincipalCurrentlyOutsideScreen
import com.edupass.app.ui.principal.notifications.PrincipalNotificationsScreen
import com.edupass.app.ui.principal.profile.PrincipalProfileScreen
import com.edupass.app.ui.principal.reports.PrincipalDepartmentActivityScreen

/**
 * Navigation destinations within the Principal workspace.
 */
sealed class PrincipalDestination {
    data object Dashboard : PrincipalDestination()
    data object PendingApprovals : PrincipalDestination()
    data class ReviewRequest(val requestId: String) : PrincipalDestination()
    data object CurrentlyOutside : PrincipalDestination()
    data object DepartmentActivity : PrincipalDestination()
    data object Notifications : PrincipalDestination()
    data object Profile : PrincipalDestination()
}

@Composable
fun PrincipalNavGraph(
    modifier: Modifier = Modifier,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current

    // Back-stack holding destination history
    val backStack = remember {
        mutableStateListOf<PrincipalDestination>(PrincipalDestination.Dashboard)
    }

    val currentDestination = backStack.lastOrNull() ?: PrincipalDestination.Dashboard

    // Navigation helpers
    fun navigateTo(destination: PrincipalDestination) {
        if (destination == PrincipalDestination.Dashboard) {
            backStack.clear()
            backStack.add(PrincipalDestination.Dashboard)
        } else {
            // When switching primary tabs, reset back to root Dashboard before pushing
            if (destination is PrincipalDestination.CurrentlyOutside || destination is PrincipalDestination.Profile) {
                backStack.clear()
                backStack.add(PrincipalDestination.Dashboard)
            }
            backStack.add(destination)
        }
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    // Intercept hardware/system back button
    BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    // Graceful handler for the missing "My sections" screen without inventing fake files
    val onSectionsTabUnavailable: () -> Unit = {
        Toast.makeText(
            context,
            "Principal sections view will be available in an upcoming update.",
            Toast.LENGTH_SHORT
        ).show()
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val dest = currentDestination) {
            is PrincipalDestination.Dashboard -> {
                PrincipalDashboardScreen(
                    onReviewApprovalsClick = {
                        navigateTo(PrincipalDestination.PendingApprovals)
                    },
                    onViewLiveClick = {
                        navigateTo(PrincipalDestination.CurrentlyOutside)
                    },
                    onDepartmentReportsClick = {
                        navigateTo(PrincipalDestination.DepartmentActivity)
                    },
                    onApprovalRulesClick = {
                        navigateTo(PrincipalDestination.Profile)
                    },
                    onHomeTabClick = {
                        navigateTo(PrincipalDestination.Dashboard)
                    },
                    onSectionsTabClick = onSectionsTabUnavailable,
                    onLiveTabClick = {
                        navigateTo(PrincipalDestination.CurrentlyOutside)
                    },
                    onProfileTabClick = {
                        navigateTo(PrincipalDestination.Profile)
                    }
                )
            }

            is PrincipalDestination.PendingApprovals -> {
                PrincipalPendingApprovalsScreen(
                    onRequestClick = { requestId ->
                        navigateTo(PrincipalDestination.ReviewRequest(requestId))
                    }
                )
            }

            is PrincipalDestination.ReviewRequest -> {
                // Preserves selected request identity while matching reference data
                val reviewData = remember(dest.requestId) {
                    when (dest.requestId) {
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
                        else -> PrincipalReviewRequestData() // Default Arjun Kumar (REQ-002)
                    }
                }

                PrincipalReviewRequestScreen(
                    data = reviewData,
                    onDocumentClick = { fileName ->
                        Toast.makeText(context, "Opening $fileName", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            is PrincipalDestination.CurrentlyOutside -> {
                PrincipalCurrentlyOutsideScreen(
                    onViewPassClick = { passId ->
                        Toast.makeText(context, "Pass details for $passId", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            is PrincipalDestination.DepartmentActivity -> {
                PrincipalDepartmentActivityScreen(
                    onLiveSnapshotClick = {
                        navigateTo(PrincipalDestination.CurrentlyOutside)
                    }
                )
            }

            is PrincipalDestination.Notifications -> {
                PrincipalNotificationsScreen(
                    onHomeNavClick = {
                        navigateTo(PrincipalDestination.Dashboard)
                    },
                    onMySectionsNavClick = onSectionsTabUnavailable,
                    onLiveNavClick = {
                        navigateTo(PrincipalDestination.CurrentlyOutside)
                    },
                    onProfileNavClick = {
                        navigateTo(PrincipalDestination.Profile)
                    }
                )
            }

            is PrincipalDestination.Profile -> {
                PrincipalProfileScreen(
                    onNotificationPreferencesClick = {
                        navigateTo(PrincipalDestination.Notifications)
                    },
                    onApprovalRulesClick = {
                        Toast.makeText(context, "Approval rules: Department-wide active", Toast.LENGTH_SHORT).show()
                    },
                    onDelegationClick = {
                        Toast.makeText(context, "Delegation settings configured", Toast.LENGTH_SHORT).show()
                    },
                    onHelpSupportClick = {
                        Toast.makeText(context, "Support contact: support@viit.ac.in", Toast.LENGTH_SHORT).show()
                    },
                    onSignOutClick = onSignOut,
                    onHomeTabClick = {
                        navigateTo(PrincipalDestination.Dashboard)
                    },
                    onSectionsTabClick = onSectionsTabUnavailable,
                    onLiveTabClick = {
                        navigateTo(PrincipalDestination.CurrentlyOutside)
                    },
                    onProfileTabClick = {
                        // Already on profile
                    }
                )
            }
        }
    }
}