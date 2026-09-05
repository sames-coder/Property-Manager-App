package dev.samandar.propertymanager.ui.core

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.services.drive.DriveScopes
import dagger.hilt.android.AndroidEntryPoint
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.feature.backup.data.worker.BackupScheduler
import dev.samandar.propertymanager.ui.navigation.AppNavigation
import dev.samandar.propertymanager.ui.navigation.Screen
import dev.samandar.propertymanager.ui.screens.navBar.PropertyBottomBar
import dev.samandar.propertymanager.ui.settings.components.LanguagePickerDialog
import dev.samandar.propertymanager.ui.settings.screen.SettingsViewModel
import dev.samandar.propertymanager.ui.theme.PropertyManagerTheme
import dev.samandar.propertymanager.util.LanguageManager
import dev.samandar.propertymanager.viewmodel.dashboard.DashboardViewModel
import dev.samandar.propertymanager.viewmodel.room.RoomListViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject


@AndroidEntryPoint
class MainActivity : ComponentActivity() {


    @Inject
    lateinit var credential: GoogleAccountCredential

    @Inject
    lateinit var backupScheduler: BackupScheduler

    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val langCode = runBlocking {
            LanguageManager.getLanguageFlow(newBase).first()
        }
        super.attachBaseContext(LanguageManager.applyLanguage(newBase, langCode))
    }

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            settingsViewModel.setAccount(account.email ?: "")
        } catch (e: ApiException) {
            Toast.makeText(this, "Kirish amalga oshmadi", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchGoogleLogin() {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_FILE))
            .build()
        val client = GoogleSignIn.getClient(this, options)
        client.signOut().addOnCompleteListener {
            signInLauncher.launch(client.signInIntent)
        }
    }

    fun logoutGoogle() {
        val client = GoogleSignIn.getClient(
            this,
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail().build()
        )
        client.signOut().addOnCompleteListener(this) { task ->
            if (task.isSuccessful) {
                settingsViewModel.clearAccount()
            } else {
                Toast.makeText(this, "Chiqishda xatolik yuz berdi", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private val dashboardViewModel: DashboardViewModel by viewModels()
    private val roomListViewModel: RoomListViewModel by viewModels()

    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkAndScheduleBackup()

        enableEdgeToEdge()
        checkExistingSignIn()

        setContent {
            // MainActivity.kt


            val isDark by settingsViewModel.isDarkMode.collectAsState()
            val isFirstDone by settingsViewModel.isFirstLaunchDone.collectAsState()
            val currentLang by settingsViewModel.language.collectAsState()


            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(1000) // isFirstDone ga bog'liq emas — har doim ishlaydi
                showSplash = false
            }


            // ✅ Window referensi
            val window = (LocalView.current.context as Activity).window
            val view = LocalView.current

            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                PropertyManagerTheme(darkTheme = isDark) {
                    val surfaceColor = MaterialTheme.colorScheme.surface.toArgb()

                    SideEffect {
                        val controller = WindowCompat.getInsetsController(window, view)

                        // Status bar icons rangi
                        controller?.isAppearanceLightStatusBars = !isDark
                        // Navigation bar icons rangi
                        controller?.isAppearanceLightNavigationBars = !isDark

                        // Status bar - TRANSPARENT
                        window.statusBarColor = Color.TRANSPARENT

                        // Navigation bar - SURFACE RANG
                        window.navigationBarColor = surfaceColor
                    }

                    // ─────────────────────────────────────────────────────
                    //  NAVIGATION LOGIC
                    // ─────────────────────────────────────────────────────
                    when {
                        showSplash -> SplashScreen()

                        // 2. Birinchi kirish — til tanlash
                        isFirstDone == false -> LanguagePickerDialog(
                            currentLang = currentLang,
                            onLanguageSelected = { code ->
                                settingsViewModel.setLanguage(code) { recreate() }
                            },
                            onDismiss = null
                        )

                        // 3. Asosiy app
                        else -> MainContent(
                            settingsViewModel = settingsViewModel,
                        )
                    }
                }
            }
        }
    }

    private fun checkAndScheduleBackup() {
        val email = credential.selectedAccountName // yoki SharedPreferences'dan o'qish
        if (!email.isNullOrBlank()) {
            backupScheduler.scheduleAutoBackup()
        }
    }

    private fun checkExistingSignIn() {
        val account = GoogleSignIn.getLastSignedInAccount(this)
        if (account != null) settingsViewModel.setAccount(account.email ?: "")
    }
}


// ════════════════════════════════════════════════════════════════
// SPLASH
// ════════════════════════════════════════════════════════════════


@Composable
private fun SplashScreen() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // Icon animatsiyasi — scale + fade
    val iconScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "iconScale"
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "iconAlpha"
    )

    // Text animatsiyasi — biroz kechroq chiqadi
    val textAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(400, delayMillis = 200, easing = FastOutSlowInEasing),
        label = "textAlpha"
    )
    val textOffset by animateFloatAsState(
        targetValue = if (visible) 0f else 12f,
        animationSpec = tween(400, delayMillis = 200, easing = FastOutSlowInEasing),
        label = "textOffset"
    )

    // Pastki nuqtalar animatsiyasi
    val dotsAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(300, delayMillis = 400, easing = FastOutSlowInEasing),
        label = "dotsAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // ── Icon ────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                        alpha = iconAlpha
                    }
                    .size(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(androidx.compose.ui.graphics.Color.Unspecified),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.firdavs_hotel_ic),
                    contentDescription = null,
                    modifier = Modifier.size(94.dp),
                    tint = androidx.compose.ui.graphics.Color.Unspecified
                )
            }

            // ── App nomi ─────────────────────────────────────────────────
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha
                    translationY = textOffset
                }
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Normal
                )
            }
        }

        // ── Loading nuqtalar — pastda ────────────────────────────────────
        LoadingDots(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp)
                .graphicsLayer { alpha = dotsAlpha }
        )
    }
}

// ── Uchta yugurib turuvchi nuqta ──────────────────────────────────────────────
@Composable
private fun LoadingDots(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")

    val delays = listOf(0, 150, 300)
    val scales = delays.map { delay ->
        infiniteTransition.animateFloat(
            initialValue = 0.6f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, delayMillis = delay, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot$delay"
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        scales.forEach { scale ->
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            )
        }
    }
}


// ════════════════════════════════════════════════════════════════
// MAIN CONTENT
// ════════════════════════════════════════════════════════════════

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainContent(
    settingsViewModel: SettingsViewModel,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // ✅ Yagona haqiqat manbasi — joriy ekranning o'z argumentidan o'qiymiz
    val currentHouseId = navBackStackEntry?.arguments?.getInt("houseId") ?: -1

    LaunchedEffect(currentHouseId) {
        Log.d("HouseDebug", "currentHouseId = $currentHouseId, route = $currentRoute")
    }

    val bottomBarRoutes = setOf(
        Screen.Dashboard.route,
        Screen.Tenants.route,
        "${Screen.Add.route}?houseId={houseId}",
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (currentRoute in bottomBarRoutes) {
                PropertyBottomBar(
                    currentRoute = currentRoute ?: Screen.Dashboard.route,
                    onHomeClick = {
                        if (currentHouseId != -1) {
                            navController.navigate(Screen.Dashboard.createRoute(currentHouseId)) {  // ✅ haqiqiy ID bilan
                                popUpTo(Screen.House.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onTenantClick = {
                        if (currentHouseId != -1) {
                            navController.navigate(Screen.Tenants.createRoute(currentHouseId)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onAddClick = {
                        val idToPass = currentHouseId.takeIf { it != -1 }
                        navController.navigate(Screen.Add.createRoute(idToPass)) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        AppNavigation(
            navController = navController,
            modifier = Modifier.fillMaxSize(),
            paddingValues = innerPadding,
            settingsViewModel = settingsViewModel,
        )
    }
}