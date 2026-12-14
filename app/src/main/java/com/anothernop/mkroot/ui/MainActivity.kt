package com.anothernop.mkroot.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anothernop.mkroot.R
import com.anothernop.mkroot.data.Prefs
import com.anothernop.mkroot.ui.navigation.BottomBarDestination
import com.anothernop.mkroot.ui.navigation.FolkBottomBar
import com.anothernop.mkroot.ui.screen.DistroScreen
import com.anothernop.mkroot.ui.screen.HomeScreen
import com.anothernop.mkroot.ui.screen.RootScreen
import com.anothernop.mkroot.ui.screen.SettingsScreen
import com.anothernop.mkroot.ui.screen.TerminalScreen
import com.anothernop.mkroot.ui.theme.MikarootTheme
import com.anothernop.mkroot.ui.theme.tokens.FolkDimens
import com.anothernop.mkroot.ui.theme.tokens.FolkTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Prefs.wrap(newBase, Prefs(newBase).language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MikarootApp() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MikarootApp(vm: MikarootViewModel = viewModel()) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(BottomBarDestination.Home) }
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsState()
    val sessions by vm.terminalSessions.sessions.collectAsState()
    val installed by vm.installed.collectAsState()
    val wallpaperBitmap by vm.wallpaperBitmap.collectAsState()
    val wallpaperEnabled by vm.wallpaperEnabled.collectAsState()
    val wallpaperSeedEnabled by vm.wallpaperSeedEnabled.collectAsState()
    val wallpaperSeed by vm.wallpaperSeed.collectAsState()
    val wallpaperDim by vm.wallpaperDim.collectAsState()
    val wallpaperOpacity by vm.wallpaperOpacity.collectAsState()
    val wallpaperActive = wallpaperEnabled && wallpaperBitmap != null

    val keyboardController = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible
    var lastBackAt by remember { mutableStateOf(0L) }
    BackHandler {
        when {
            imeVisible -> keyboardController?.hide()
            tab != BottomBarDestination.Home -> {
                tab = BottomBarDestination.Home
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackAt <= 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackAt = now
                    vm.showMessage(context.getString(R.string.back_again_exit))
                }
            }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.showMessage(null)
        }
    }

    val prefs = remember { context.getSharedPreferences("mikaroot", android.content.Context.MODE_PRIVATE) }
    var autoHide by remember { mutableStateOf(prefs.getBoolean("floating_auto_hide", true)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "floating_auto_hide") autoHide = prefs.getBoolean(key, true)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var barVisible by rememberSaveable { mutableStateOf(true) }
    var interactionKey by remember { mutableIntStateOf(0) }
    fun pokeBar() {
        barVisible = true
        interactionKey++
    }

    LaunchedEffect(tab, interactionKey, autoHide) {
        if (autoHide && tab != BottomBarDestination.Terminal && barVisible) {
            delay(3000L)
            barVisible = false
        }
    }

    val scrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    barVisible = false
                } else if (available.y > 0f) {
                    barVisible = true
                    interactionKey++
                }
                return Offset.Zero
            }
        }
    }

    fun openTerminal(distroId: String) {
        val existing = vm.terminalSessions.sessions.value.lastOrNull { it.distroId == distroId }
        if (existing != null) {
            vm.selectSession(existing.id)
        } else {
            vm.createSession(distroId)
        }
        tab = BottomBarDestination.Terminal
    }

    val destinations = BottomBarDestination.entries
    val selectedIndex = destinations.indexOf(tab)
    val lastValidSelection = remember { mutableStateOf(0) }
    val runningSessions = sessions.count { it.running.value }
    val installedCount = installed.values.count { it.installed }
    val badges = mapOf(
        BottomBarDestination.Distro to installedCount,
        BottomBarDestination.Terminal to runningSessions,
    )
    val showBar = tab != BottomBarDestination.Terminal && barVisible

    MikarootTheme(
        wallpaperSeed = if (wallpaperSeedEnabled) wallpaperSeed else null,
        wallpaperActive = wallpaperActive,
    ) {
    Box(
        Modifier
            .fillMaxSize()
            .background(FolkTheme.palette.groupedBackground)
            .nestedScroll(scrollConnection),
    ) {
        if (wallpaperActive) {
            val bmp = wallpaperBitmap!!
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha((wallpaperOpacity / 100f).coerceIn(0.1f, 1f)),
            )
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = (wallpaperDim / 100f).coerceIn(0f, 0.8f))),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(if (tab == BottomBarDestination.Terminal) Modifier.navigationBarsPadding() else Modifier),
        ) {
            when (tab) {
                BottomBarDestination.Home -> HomeScreen(
                    vm = vm,
                    onNavigate = { dest ->
                        tab = dest
                        pokeBar()
                    },
                    openTerminal = { distroId -> openTerminal(distroId) },
                )
                BottomBarDestination.Distro -> DistroScreen(
                    vm = vm,
                    openTerminal = { distroId -> openTerminal(distroId) },
                )
                BottomBarDestination.Terminal -> TerminalScreen(
                    vm = vm,
                    onBackHome = { tab = BottomBarDestination.Home },
                    onOpenDistros = { tab = BottomBarDestination.Distro },
                )
                BottomBarDestination.Root -> RootScreen(vm = vm)
                BottomBarDestination.Settings -> SettingsScreen(vm = vm)
            }
        }

        AnimatedVisibility(
            visible = showBar,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            FolkBottomBar(
                destinations = destinations,
                selectedIndex = selectedIndex,
                badges = badges,
                lastValidSelection = lastValidSelection,
                onSelect = { destination, _ ->
                    if (destination != tab) {
                        tab = destination
                    }
                    pokeBar()
                },
            )
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = FolkDimens.Size96)
                .navigationBarsPadding(),
        )
    }
    }
}
