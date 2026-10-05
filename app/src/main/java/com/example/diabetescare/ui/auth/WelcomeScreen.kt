package com.example.diabetescare.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diabetescare.data.model.UserRole
import com.example.diabetescare.ui.components.DiaCareLogo
import com.example.diabetescare.ui.components.PrimaryButton
import com.example.diabetescare.ui.components.RoleCard
import com.example.diabetescare.ui.components.SecondaryButton
import com.example.diabetescare.ui.theme.Background
import com.example.diabetescare.ui.theme.DiabetesCareTheme
import com.example.diabetescare.ui.theme.HeroTint
import com.example.diabetescare.ui.theme.OkDot
import com.example.diabetescare.ui.theme.OkFg
import com.example.diabetescare.ui.theme.OkTint
import com.example.diabetescare.ui.theme.Primary
import com.example.diabetescare.ui.theme.PrimaryTint
import com.example.diabetescare.ui.theme.Surface
import com.example.diabetescare.ui.theme.TextSecondary

@Composable
fun WelcomeScreen(
    onCreateAccount: (UserRole) -> Unit,
    onSignIn: (UserRole) -> Unit,
) {
    var role by rememberSaveable { mutableStateOf(UserRole.PATIENT) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            DiaCareLogo(Modifier.padding(top = 8.dp))
            HeroCard(Modifier.padding(top = 24.dp))
            Text(
                "Manage diabetes with confidence.",
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(top = 32.dp),
            )
            Text(
                "Continue as",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 28.dp, bottom = 12.dp),
            )
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                RoleCard(
                    title = "I’m a Patient",
                    subtitle = "Track and manage my diabetes",
                    icon = Icons.Outlined.Person,
                    selected = role == UserRole.PATIENT,
                    onClick = { role = UserRole.PATIENT },
                )
                RoleCard(
                    title = "I’m a Doctor",
                    subtitle = "Care for my patients",
                    icon = Icons.Outlined.MedicalServices,
                    selected = role == UserRole.DOCTOR,
                    onClick = { role = UserRole.DOCTOR },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton("Create account", onClick = { onCreateAccount(role) })
            SecondaryButton("Sign in", onClick = { onSignIn(role) })
        }
    }
}

/** The illustration at the top of Welcome: a reading card with a trend line inside the target band. */
@Composable
private fun HeroCard(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(PrimaryTint)
            .semantics { contentDescription = "A glucose reading of 126 mg/dL inside the target range" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(HeroTint, radius = 96.dp.toPx(), center = Offset(size.width - 42.dp.toPx(), 18.dp.toPx()))
        }
        Column(
            Modifier
                .padding(start = 28.dp, end = 28.dp, top = 44.dp, bottom = 20.dp)
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Surface)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("126", style = MaterialTheme.typography.titleLarge)
                Text("mg/dL", fontSize = 11.sp, color = TextSecondary, modifier = Modifier.padding(bottom = 3.dp))
            }
            TrendBand(Modifier.fillMaxWidth().height(36.dp))
            Row(
                Modifier.clip(CircleShape).background(OkTint).padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(7.dp).background(OkDot, CircleShape))
                Text("In range", fontSize = 11.sp, color = OkFg, style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 22.dp, end = 24.dp)
                .clip(CircleShape)
                .background(Surface)
                .border(1.dp, Color(0xFFDCE4F5), CircleShape)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = Primary, modifier = Modifier.size(14.dp))
            Text("Next check 7:30 PM", fontSize = 11.sp, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Green target band with a smooth blue trend line, scaled from the design's 234×40 drawing. */
@Composable
private fun TrendBand(modifier: Modifier) {
    Canvas(modifier.clip(RoundedCornerShape(6.dp)).background(OkTint)) {
        val sx = size.width / 234f
        val sy = size.height / 40f
        val path = Path().apply {
            moveTo(4 * sx, 32 * sy)
            cubicTo(30 * sx, 8 * sy, 50 * sx, 8 * sy, 74 * sx, 20 * sy)
            cubicTo(98 * sx, 32 * sy, 122 * sx, 42 * sy, 150 * sx, 16 * sy)
            cubicTo(167 * sx, 0f, 198 * sx, 2 * sy, 226 * sx, 10 * sy)
        }
        drawPath(path, Primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        val end = Offset(226 * sx, 10 * sy)
        drawCircle(Color.White, radius = 7.5.dp.toPx(), center = end)
        drawCircle(Primary, radius = 4.5.dp.toPx(), center = end)
    }
}

@Preview(showBackground = true, heightDp = 844, widthDp = 390)
@Composable
private fun WelcomePreview() {
    DiabetesCareTheme { WelcomeScreen(onCreateAccount = {}, onSignIn = {}) }
}
