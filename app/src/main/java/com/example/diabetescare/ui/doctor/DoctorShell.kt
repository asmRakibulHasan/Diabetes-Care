package com.example.diabetescare.ui.doctor

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.diabetescare.data.model.Appointment
import com.example.diabetescare.di.appViewModel
import com.example.diabetescare.ui.components.BottomNavItem
import com.example.diabetescare.ui.components.DcBottomBar
import com.example.diabetescare.ui.doctor.account.DoctorAccountScreen
import com.example.diabetescare.ui.doctor.account.DoctorAccountViewModel
import com.example.diabetescare.ui.doctor.appointments.AppointmentsScreen
import com.example.diabetescare.ui.doctor.appointments.AppointmentsViewModel
import com.example.diabetescare.ui.doctor.dashboard.DashboardScreen
import com.example.diabetescare.ui.doctor.dashboard.DashboardViewModel
import com.example.diabetescare.ui.navigation.AppointmentsTab
import com.example.diabetescare.ui.navigation.DashboardTab
import com.example.diabetescare.ui.navigation.DoctorAccountTab

private val tabs = listOf(DashboardTab, AppointmentsTab, DoctorAccountTab)
private val tabItems = listOf(
    BottomNavItem("Dashboard", Icons.Outlined.Dashboard),
    BottomNavItem("Appointments", Icons.Outlined.CalendarMonth),
    BottomNavItem("Profile", Icons.Outlined.Person),
)

/** Opens pages that sit outside the doctor's tabs. */
data class DoctorNavigator(
    val patient: (Appointment) -> Unit,
    val signOut: () -> Unit,
)

@Composable
fun DoctorShell(uid: String, navigator: DoctorNavigator) {
    val tabNav = rememberNavController()
    val entry by tabNav.currentBackStackEntryAsState()
    val selected = tabs.indexOfFirst { tab -> entry?.destination?.hasRoute(tab::class) == true }.coerceAtLeast(0)

    Scaffold(
        bottomBar = { DcBottomBar(tabItems, selected) { tabNav.switchTab(tabs[it]) } },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        NavHost(tabNav, startDestination = DashboardTab, modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            composable<DashboardTab> {
                DashboardScreen(appViewModel { DashboardViewModel(it.doctorRepository, it.appointmentRepository, uid) }, onOpenPatient = navigator.patient)
            }
            composable<AppointmentsTab> {
                AppointmentsScreen(appViewModel { AppointmentsViewModel(it.appointmentRepository, uid) }, onOpenPatient = navigator.patient)
            }
            composable<DoctorAccountTab> {
                DoctorAccountScreen(appViewModel { DoctorAccountViewModel(it.doctorRepository, uid) }, onSignOut = navigator.signOut)
            }
        }
    }
}

private fun NavHostController.switchTab(tab: Any) {
    navigate(tab) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
