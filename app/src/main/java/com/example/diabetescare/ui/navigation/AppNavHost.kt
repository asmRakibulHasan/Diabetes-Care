package com.example.diabetescare.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.diabetescare.DiaCareApp
import com.example.diabetescare.data.model.UserRole
import com.example.diabetescare.data.repo.toUserMessage
import com.example.diabetescare.di.appViewModel
import com.example.diabetescare.ui.auth.FormMessage
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.auth.DoctorRegisterScreen
import com.example.diabetescare.ui.auth.PatientRegisterScreen
import com.example.diabetescare.ui.auth.SignInScreen
import com.example.diabetescare.ui.auth.WelcomeScreen
import com.example.diabetescare.ui.doctor.DoctorNavigator
import com.example.diabetescare.ui.doctor.DoctorShell
import com.example.diabetescare.ui.doctor.patient.PatientDetailsScreen
import com.example.diabetescare.ui.doctor.patient.PatientDetailsViewModel
import com.example.diabetescare.ui.patient.PatientNavigator
import com.example.diabetescare.ui.patient.assistant.AssistantScreen
import com.example.diabetescare.ui.patient.assistant.AssistantViewModel
import com.example.diabetescare.ui.patient.doctors.DoctorProfileScreen
import com.example.diabetescare.ui.patient.doctors.DoctorProfileViewModel
import com.example.diabetescare.ui.patient.doctors.RequestSentScreen
import com.example.diabetescare.ui.patient.doctors.RequestSentViewModel
import com.example.diabetescare.ui.patient.history.HistoryScreen
import com.example.diabetescare.ui.patient.history.HistoryViewModel
import com.example.diabetescare.ui.patient.reminders.RemindersScreen
import com.example.diabetescare.ui.patient.reminders.RemindersViewModel
import com.example.diabetescare.ui.patient.PatientShell
import com.example.diabetescare.ui.patient.PatientTab
import com.example.diabetescare.ui.patient.result.ResultNav
import com.example.diabetescare.ui.patient.result.ResultScreen
import com.example.diabetescare.ui.patient.result.ResultViewModel
import com.example.diabetescare.ui.theme.Background
import java.util.Date

@Composable
fun AppNavHost(openLog: Boolean = false) {
    val container = (LocalContext.current.applicationContext as DiaCareApp).container
    val auth = container.authRepository
    val navController = rememberNavController()

    // Signed-in users skip Welcome. Work out where to start before showing the graph.
    var start by remember { mutableStateOf<Any?>(null) }
    var startError by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        val uid = auth.currentUserId
        start = if (uid == null) {
            Welcome
        } else {
            try {
                when (auth.fetchRole(uid)) {
                    UserRole.PATIENT -> PatientMain
                    UserRole.DOCTOR -> DoctorMain
                    // The account record is missing: only then is signing out the right answer.
                    null -> { auth.signOut(); Welcome }
                }
            } catch (e: Exception) {
                // Offline on a fresh install, for example: keep the user signed in and let them retry.
                startError = e.toUserMessage()
                null
            }
        }
    }

    val startDestination = start
    if (startDestination == null) {
        StartScreen(
            error = startError,
            onRetry = { startError = null; attempt++ },
            onSignOut = { container.reminderScheduler.cancelAll(); auth.signOut(); startError = null; start = Welcome },
        )
        return
    }

    val goHome: (UserRole) -> Unit = { role ->
        navController.navigateClearingStack(if (role == UserRole.PATIENT) PatientMain else DoctorMain)
    }
    val signOut: () -> Unit = {
        container.reminderScheduler.cancelAll()
        auth.signOut()
        navController.navigateClearingStack(Welcome)
    }
    val createAccount: (UserRole) -> Unit = { role ->
        navController.navigate(if (role == UserRole.PATIENT) PatientRegister else DoctorRegister)
    }

    NavHost(navController, startDestination = startDestination) {
        composable<Welcome> {
            WelcomeScreen(
                onCreateAccount = createAccount,
                onSignIn = { navController.navigate(SignIn(it.name)) },
            )
        }
        composable<SignIn> { entry ->
            SignInScreen(
                initialRole = UserRole.valueOf(entry.toRoute<SignIn>().role),
                onBack = { navController.popBackStack() },
                onSignedIn = goHome,
                onCreateAccount = createAccount,
            )
        }
        composable<PatientRegister> {
            PatientRegisterScreen(onBack = { navController.popBackStack() }, onRegistered = { goHome(UserRole.PATIENT) })
        }
        composable<DoctorRegister> {
            DoctorRegisterScreen(onBack = { navController.popBackStack() }, onRegistered = { goHome(UserRole.DOCTOR) })
        }
        composable<PatientMain> { entry ->
            val tabRequest by entry.savedStateHandle.getStateFlow<String?>(TAB_REQUEST, null).collectAsStateWithLifecycle()
            var openLogPending by rememberSaveable { mutableStateOf(openLog) }
            LaunchedEffect(openLogPending) {
                if (openLogPending) {
                    entry.savedStateHandle[TAB_REQUEST] = PatientTab.LOG.name
                    openLogPending = false
                }
            }
            val uid = auth.currentUserId
            if (uid == null) {
                LaunchedEffect(Unit) { signOut() }
            } else {
                PatientShell(
                    uid = uid,
                    email = auth.currentEmail,
                    navigator = PatientNavigator(
                        history = { navController.navigate(History) },
                        reminders = { navController.navigate(Reminders) },
                        assistant = { navController.navigate(Assistant) },
                        readingResult = { navController.navigate(ReadingResult(it)) },
                        doctorProfile = { navController.navigate(DoctorDetail(it)) },
                        appointment = { navController.navigate(RequestSent(it)) },
                        signOut = signOut,
                    ),
                    tabRequest = tabRequest?.let(PatientTab::valueOf),
                    onTabRequestHandled = { entry.savedStateHandle[TAB_REQUEST] = null },
                )
            }
        }
        composable<History> {
            val uid = auth.currentUserId ?: return@composable
            HistoryScreen(appViewModel { HistoryViewModel(it.patientRepository, uid) }, onBack = { navController.popBackStack() })
        }
        composable<Reminders> {
            val uid = auth.currentUserId ?: return@composable
            RemindersScreen(appViewModel { RemindersViewModel(it.patientRepository, uid) }, onBack = { navController.popBackStack() })
        }
        composable<ReadingResult> { entry ->
            val uid = auth.currentUserId ?: return@composable
            val readingId = entry.toRoute<ReadingResult>().readingId
            val vm = appViewModel { ResultViewModel(it.patientRepository, it.reminderScheduler, uid, readingId) }
            ResultScreen(
                vm,
                ResultNav(
                    home = { navController.openPatientTab(PatientTab.HOME) },
                    findDoctor = { navController.openPatientTab(PatientTab.DOCTORS) },
                    assistant = { navController.navigate(Assistant) },
                ),
            )
        }
        composable<DoctorDetail> { entry ->
            val uid = auth.currentUserId ?: return@composable
            val doctorId = entry.toRoute<DoctorDetail>().doctorId
            DoctorProfileScreen(
                appViewModel { DoctorProfileViewModel(it.doctorRepository, it.patientRepository, it.appointmentRepository, uid, doctorId) },
                onBack = { navController.popBackStack() },
                // Replace the profile, so Back from the confirmation doesn't offer to book again.
                onRequested = { id -> navController.navigate(RequestSent(id)) { popUpTo<DoctorDetail> { inclusive = true } } },
            )
        }
        composable<RequestSent> { entry ->
            val appointmentId = entry.toRoute<RequestSent>().appointmentId
            RequestSentScreen(
                appViewModel { RequestSentViewModel(it.appointmentRepository, appointmentId) },
                onHome = { navController.openPatientTab(PatientTab.HOME) },
                onChooseAnotherTime = { doctorId ->
                    navController.navigate(DoctorDetail(doctorId)) { popUpTo<RequestSent> { inclusive = true } }
                },
            )
        }
        composable<Assistant> {
            val uid = auth.currentUserId ?: return@composable
            AssistantScreen(appViewModel { AssistantViewModel(it.patientRepository, it.assistantRepository, uid) }, onBack = { navController.popBackStack() })
        }
        composable<DoctorMain> {
            val uid = auth.currentUserId
            if (uid == null) {
                LaunchedEffect(Unit) { signOut() }
            } else {
                DoctorShell(
                    uid = uid,
                    navigator = DoctorNavigator(
                        patient = { navController.navigate(PatientDetails(it.patientId, it.patientName, it.startAt.time)) },
                        signOut = signOut,
                    ),
                )
            }
        }
        composable<PatientDetails> { entry ->
            val uid = auth.currentUserId ?: return@composable
            val route = entry.toRoute<PatientDetails>()
            PatientDetailsScreen(
                appViewModel { PatientDetailsViewModel(it.patientRepository, it.appointmentRepository, uid, route.patientId, route.startAt) },
                name = route.patientName,
                startAt = Date(route.startAt),
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private const val TAB_REQUEST = "tabRequest"

/** Close the pages above the patient shell and show [tab]. */
private fun NavHostController.openPatientTab(tab: PatientTab) {
    getBackStackEntry<PatientMain>().savedStateHandle[TAB_REQUEST] = tab.name
    popBackStack<PatientMain>(inclusive = false)
}

/** Navigate and drop everything behind, so Back can't return to auth screens (or vice versa). */
private fun NavHostController.navigateClearingStack(route: Any) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Shown while the start screen is worked out; on an error, the reason with Try again and Log out. */
@Composable
private fun StartScreen(error: String?, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Background).systemBarsPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        if (error == null) {
            CircularProgressIndicator()
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FormMessage(error)
                PrimaryButton("Try again", onClick = onRetry)
                SecondaryButton("Log out", onClick = onSignOut)
            }
        }
    }
}
