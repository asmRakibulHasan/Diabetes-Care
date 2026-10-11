package com.example.diabetescare.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.diabetescare.DiaCareApp
import com.example.diabetescare.data.model.UserRole
import com.example.diabetescare.ui.auth.DoctorRegisterScreen
import com.example.diabetescare.ui.auth.PatientRegisterScreen
import com.example.diabetescare.ui.auth.SignInScreen
import com.example.diabetescare.ui.auth.WelcomeScreen
import com.example.diabetescare.ui.home.ComingSoonScreen
import com.example.diabetescare.ui.home.PlaceholderHomeScreen
import com.example.diabetescare.ui.patient.PatientNavigator
import com.example.diabetescare.ui.patient.PatientShell
import com.example.diabetescare.ui.theme.Background

@Composable
fun AppNavHost() {
    val auth = (LocalContext.current.applicationContext as DiaCareApp).container.authRepository
    val navController = rememberNavController()

    // Signed-in users skip Welcome. Work out where to start before showing the graph.
    var start by remember { mutableStateOf<Any?>(null) }
    LaunchedEffect(Unit) {
        val uid = auth.currentUserId
        start = if (uid == null) {
            Welcome
        } else {
            when (runCatching { auth.fetchRole(uid) }.getOrNull()) {
                UserRole.PATIENT -> PatientMain
                UserRole.DOCTOR -> DoctorHome
                null -> { auth.signOut(); Welcome }
            }
        }
    }

    val startDestination = start
    if (startDestination == null) {
        Box(Modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val goHome: (UserRole) -> Unit = { role ->
        navController.navigateClearingStack(if (role == UserRole.PATIENT) PatientMain else DoctorHome)
    }
    val signOut: () -> Unit = {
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
        composable<PatientMain> {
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
                        signOut = signOut,
                    ),
                )
            }
        }
        composable<History> { ComingSoonScreen("Glucose history", onBack = { navController.popBackStack() }) }
        composable<Reminders> { ComingSoonScreen("Reminders & goals", onBack = { navController.popBackStack() }) }
        composable<ReadingResult> { ComingSoonScreen("Reading saved", onBack = { navController.popBackStack() }) }
        composable<Assistant> { ComingSoonScreen("Diabetes Assistant", onBack = { navController.popBackStack() }) }
        composable<DoctorHome> {
            PlaceholderHomeScreen("Doctor dashboard", auth.currentEmail, onSignOut = signOut)
        }
    }
}

/** Navigate and drop everything behind, so Back can't return to auth screens (or vice versa). */
private fun NavHostController.navigateClearingStack(route: Any) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
