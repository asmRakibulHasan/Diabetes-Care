package com.example.diabetescare.ui.patient

import android.widget.Toast
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.diabetescare.BuildConfig
import com.example.diabetescare.DiaCareApp
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.di.appViewModel
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.BottomNavItem
import com.example.diabetescare.ui.components.DcBottomBar
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.navigation.DoctorsTab
import com.example.diabetescare.ui.navigation.HomeTab
import com.example.diabetescare.ui.navigation.LogTab
import com.example.diabetescare.ui.navigation.ProfileTab
import com.example.diabetescare.ui.patient.doctors.FindDoctorScreen
import com.example.diabetescare.ui.patient.doctors.FindDoctorViewModel
import com.example.diabetescare.ui.patient.home.HomeActions
import com.example.diabetescare.ui.patient.home.HomeScreen
import com.example.diabetescare.ui.patient.home.HomeViewModel
import com.example.diabetescare.ui.patient.log.LogActions
import com.example.diabetescare.ui.patient.log.LogGlucoseViewModel
import com.example.diabetescare.ui.patient.log.LogScreen
import com.example.diabetescare.ui.patient.log.LogSegment
import com.example.diabetescare.ui.patient.log.MealActivityViewModel
import com.example.diabetescare.ui.patient.profile.ProfileActions
import com.example.diabetescare.ui.patient.profile.ProfileScreen
import com.example.diabetescare.ui.patient.profile.ProfileViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** The shell's tabs, in bottom-bar order. Pages outside the shell use this to ask for one. */
enum class PatientTab { HOME, LOG, DOCTORS, PROFILE }

private val tabs = listOf(HomeTab, LogTab, DoctorsTab, ProfileTab)
private val tabItems = listOf(
    BottomNavItem("Home", Icons.Outlined.Home),
    BottomNavItem("Log", Icons.Outlined.WaterDrop),
    BottomNavItem("Doctors", Icons.Outlined.MedicalServices),
    BottomNavItem("Profile", Icons.Outlined.Person),
)

/** Opens pages that sit outside the tabs (they cover the bottom bar). */
data class PatientNavigator(
    val history: () -> Unit,
    val reminders: () -> Unit,
    val assistant: () -> Unit,
    val readingResult: (readingId: String) -> Unit,
    val doctorProfile: (doctorId: String) -> Unit,
    val appointment: (appointmentId: String) -> Unit,
    val signOut: () -> Unit,
)

/**
 * [tabRequest] switches to that tab (e.g. Home after closing a result); the shell then calls
 * [onTabRequestHandled] so the same request isn't applied twice.
 */
@Composable
fun PatientShell(
    uid: String,
    email: String?,
    navigator: PatientNavigator,
    tabRequest: PatientTab? = null,
    onTabRequestHandled: () -> Unit = {},
) {
    val tabNav = rememberNavController()
    var logSegment by rememberSaveable { mutableStateOf(LogSegment.GLUCOSE) }
    // Keep the phone's daily alarms in step with the reminders saved in Firestore.
    val container = (LocalContext.current.applicationContext as DiaCareApp).container
    // Doctors whose bookings were all cancelled or declined lose access to shared data (best effort, needs the server).
    LaunchedEffect(uid) { runCatching { container.appointmentRepository.removeStaleDoctors(uid) } }
    LaunchedEffect(uid) {
        container.patientRepository.observeReminders(uid)
            .catch { /* keep the alarms already scheduled */ }
            .collect { container.reminderScheduler.syncDaily(it) }
    }
    LaunchedEffect(tabRequest) {
        if (tabRequest != null) {
            if (tabRequest == PatientTab.LOG) logSegment = LogSegment.GLUCOSE
            tabNav.switchTab(tabs[tabRequest.ordinal])
            onTabRequestHandled()
        }
    }
    val entry by tabNav.currentBackStackEntryAsState()
    val selected = tabs.indexOfFirst { tab -> entry?.destination?.hasRoute(tab::class) == true }.coerceAtLeast(0)

    Scaffold(
        bottomBar = { DcBottomBar(tabItems, selected) { tabNav.switchTab(tabs[it]) } },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        NavHost(tabNav, startDestination = HomeTab, modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            composable<HomeTab> {
                val vm = appViewModel { HomeViewModel(it.patientRepository, uid) }
                HomeScreen(
                    vm,
                    HomeActions(
                        logGlucose = { logSegment = LogSegment.GLUCOSE; tabNav.switchTab(LogTab) },
                        logMeal = { logSegment = LogSegment.MEAL; tabNav.switchTab(LogTab) },
                        askAi = navigator.assistant,
                        bookDoctor = { tabNav.switchTab(DoctorsTab) },
                        viewHistory = navigator.history,
                        editGoals = navigator.reminders,
                        openAppointment = { navigator.appointment(it.id) },
                    ),
                )
            }
            composable<LogTab> {
                val context = LocalContext.current
                LogScreen(
                    glucose = appViewModel { LogGlucoseViewModel(it.patientRepository, uid) },
                    meal = appViewModel { MealActivityViewModel(it.patientRepository, uid) },
                    segment = logSegment,
                    onSegmentChange = { logSegment = it },
                    actions = LogActions(
                        history = navigator.history,
                        readingSaved = navigator.readingResult,
                        mealSaved = {
                            Toast.makeText(context, "Saved.", Toast.LENGTH_SHORT).show()
                            tabNav.switchTab(HomeTab)
                        },
                    ),
                )
            }
            composable<DoctorsTab> {
                FindDoctorScreen(appViewModel { FindDoctorViewModel(it.doctorRepository) }, onOpenDoctor = navigator.doctorProfile)
            }
            composable<ProfileTab> {
                ProfileScreen(
                    appViewModel { ProfileViewModel(it.patientRepository, it.doctorRepository, uid) },
                    email = email,
                    actions = ProfileActions(editTargets = navigator.reminders, signOut = navigator.signOut),
                ) {
                    if (BuildConfig.DEBUG) DemoDataButton(uid)
                }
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

/** Debug builds only: fills the account with the design's sample readings and activity. */
@Composable
private fun DemoDataButton(uid: String) {
    val seeder = (LocalContext.current.applicationContext as DiaCareApp).container.demoDataSeeder
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    message?.let { (text, isError) -> FormMessage(text, isError) }
    SecondaryButton("Add demo data (debug)", onClick = {
        scope.launch {
            message = try {
                seeder.seed(uid)
                "Demo readings and activity added." to false
            } catch (e: Exception) {
                e.toUserMessage() to true
            }
        }
    })
}
