package org.mirrorlibrary.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.mirrorlibrary.app.ui.screens.AppearanceScreen
import org.mirrorlibrary.app.ui.screens.BookOpening
import org.mirrorlibrary.app.ui.screens.BooksScreen
import org.mirrorlibrary.app.ui.screens.PermissionsScreen
import org.mirrorlibrary.app.ui.screens.ProfileScreen
import org.mirrorlibrary.app.ui.screens.SettingsScreen
import org.mirrorlibrary.app.ui.theme.PaperSun
import org.mirrorlibrary.app.ui.theme.themeById
import org.mirrorlibrary.app.ui.screens.HomeScreen
import org.mirrorlibrary.app.ui.screens.SectionScreen
import org.mirrorlibrary.app.ui.screens.ThroughLineScreen
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.MirrorLibraryTheme

class MainActivity : ComponentActivity() {
    private val vm: LibraryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val s = vm.settings
            val theme = if (s.bright) PaperSun else themeById(s.themeId)
            MirrorLibraryTheme(theme) {
                var introDone by rememberSaveable { mutableStateOf(false) }
                Box(Modifier.fillMaxSize()) {
                    App(vm)
                    if (!introDone) BookOpening(onFinished = { introDone = true })
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun App(vm: LibraryViewModel) {
    val nav = rememberNavController()
    val t = LocalMirrorTheme.current
    SharedTransitionLayout {
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.fillMaxSize().background(t.skyTop),
            enterTransition = { fadeIn(tween(420)) },
            exitTransition = { fadeOut(tween(280)) },
            popEnterTransition = { fadeIn(tween(420)) },
            popExitTransition = { fadeOut(tween(280)) },
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    sharedScope = this@SharedTransitionLayout,
                    animScope = this,
                    onOpenSection = { nav.navigate("section/$it") },
                    onOpenSub = { nav.navigate("books/$it") },
                    onProfile = { nav.navigate("profile") },
                    onSettings = { nav.navigate("settings") },
                    onThroughLine = { nav.navigate("throughline") },
                )
            }
            composable(
                "section/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                SectionScreen(
                    vm = vm,
                    sectionId = entry.arguments?.getString("id").orEmpty(),
                    sharedScope = this@SharedTransitionLayout,
                    animScope = this,
                    onBack = { nav.popBackStack() },
                    onOpenSub = { nav.navigate("books/$it") },
                )
            }
            composable(
                "books/{subId}",
                arguments = listOf(navArgument("subId") { type = NavType.LongType }),
                enterTransition = { slideInHorizontally(tween(420)) { it / 5 } + fadeIn(tween(420)) },
                popExitTransition = { slideOutHorizontally(tween(320)) { it / 5 } + fadeOut(tween(320)) },
            ) { entry ->
                BooksScreen(vm = vm, subId = entry.arguments?.getLong("subId") ?: 0L, onBack = { nav.popBackStack() })
            }
            composable("throughline") { ThroughLineScreen(onBack = { nav.popBackStack() }) }
            composable("profile") { ProfileScreen(vm = vm, onBack = { nav.popBackStack() }) }
            composable("settings") {
                SettingsScreen(
                    onBack = { nav.popBackStack() },
                    onAppearance = { nav.navigate("appearance") },
                    onPermissions = { nav.navigate("permissions") },
                )
            }
            composable("appearance") { AppearanceScreen(vm = vm, onBack = { nav.popBackStack() }) }
            composable("permissions") { PermissionsScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
