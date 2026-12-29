package com.edupass.app.ui.hod

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.edupass.app.ui.components.EduPassBottomNavBar
import com.edupass.app.ui.components.EduPassNavItem
import com.edupass.app.ui.faculty.FacultyColors
import com.edupass.app.ui.faculty.FacultyIcons

/**
 * HOD bottom navigation tabs delegating to the shared [EduPassBottomNavBar].
 */
@Composable
fun HodBottomNavBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    EduPassBottomNavBar(
        items = listOf(
            EduPassNavItem(
                label = "Home",
                icon = FacultyIcons.Home(if (selectedTabIndex == 0) FacultyColors.Blue else FacultyColors.Slate),
                isSelected = selectedTabIndex == 0,
                onClick = { onTabSelected(0) }
            ),
            EduPassNavItem(
                label = "Dept Reports",
                icon = FacultyIcons.Report(if (selectedTabIndex == 1) FacultyColors.Blue else FacultyColors.Slate),
                isSelected = selectedTabIndex == 1,
                onClick = { onTabSelected(1) }
            ),
            EduPassNavItem(
                label = "Live",
                icon = FacultyIcons.LiveGrid(if (selectedTabIndex == 2) FacultyColors.Blue else FacultyColors.Slate),
                isSelected = selectedTabIndex == 2,
                onClick = { onTabSelected(2) }
            ),
            EduPassNavItem(
                label = "Profile",
                icon = FacultyIcons.User(if (selectedTabIndex == 3) FacultyColors.Blue else FacultyColors.Slate),
                isSelected = selectedTabIndex == 3,
                onClick = { onTabSelected(3) }
            )
        ),
        modifier = modifier
    )
}
