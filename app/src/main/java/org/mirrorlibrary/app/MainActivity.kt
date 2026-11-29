package org.mirrorlibrary.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
import org.mirrorlibrary.app.ui.screens.BookDetailsScreen
import org.mirrorlibrary.app.ui.screens.BookOpening
import org.mirrorlibrary.app.ui.screens.PermissionsScreen
import org.mirrorlibrary.app.ui.screens.ProfileScreen
import org.mirrorlibrary.app.ui.screens.ReaderScreen
import org.mirrorlibrary.app.ui.screens.SettingsScreen
import org.mirrorlibrary.app.ui.screens.DictionariesScreen
import org.mirrorlibrary.app.ui.screens.AddBooksScreen
import org.mirrorlibrary.app.ui.screens.FontsScreen
import org.mirrorlibrary.app.ui.screens.StatsScreen
import org.mirrorlibrary.app.ui.screens.OpdsScreen
import org.mirrorlibrary.app.ui.theme.PaperSun
import org.mirrorlibrary.app.ui.theme.themeById
import org.mirrorlibrary.app.ui.screens.HomeScreen
import org.mirrorlibrary.app.ui.theme.LocalMirrorTheme
import org.mirrorlibrary.app.ui.theme.MirrorLibraryTheme

class MainActivity : ComponentActivity() {
    private val vm: LibraryViewModel by viewModels()

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP || keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) {
            val h = org.mirrorlibrary.app.ui.screens.ReaderKeys.onVolume
            if (h != null && h(keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP)) return true
        }
        return super.onKeyDown(keyCode, event)
    }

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

@Composable
private fun App(vm: LibraryViewModel) {
    val nav = rememberNavController()
    val t = LocalMirrorTheme.current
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
                onOpenBook = { nav.navigate("book/$it") },
                onRead = { nav.navigate("reader/$it") },
                onProfile = { nav.navigate("profile") },
                onSettings = { nav.navigate("settings") },
            )
        }
        composable(
            "book/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
            enterTransition = { slideInHorizontally(tween(420)) { it / 5 } + fadeIn(tween(420)) },
            popExitTransition = { slideOutHorizontally(tween(320)) { it / 5 } + fadeOut(tween(320)) },
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            BookDetailsScreen(vm = vm, bookId = id, onBack = { nav.popBackStack() }, onRead = { nav.navigate("reader/$id") })
        }
        composable(
            "reader/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            ReaderScreen(vm = vm, bookId = entry.arguments?.getLong("id") ?: 0L, onBack = { nav.popBackStack() })
        }
        composable("profile") { ProfileScreen(vm = vm, onBack = { nav.popBackStack() }) }
        composable("settings") {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onAppearance = { nav.navigate("appearance") },
                onPermissions = { nav.navigate("permissions") },
                onAddBooks = { nav.navigate("addbooks") },
                onDictionaries = { nav.navigate("dicts") },
                onFonts = { nav.navigate("fonts") },
                onStats = { nav.navigate("stats") },
                onCatalogs = { nav.navigate("catalogs") },
            )
        }
        composable("addbooks") { AddBooksScreen(vm = vm, onBack = { nav.popBackStack() }, onCatalogs = { nav.navigate("catalogs") }) }
        composable("dicts") { DictionariesScreen(onBack = { nav.popBackStack() }) }
        composable("fonts") { FontsScreen(onBack = { nav.popBackStack() }) }
        composable("stats") { StatsScreen(vm = vm, onBack = { nav.popBackStack() }) }
        composable("catalogs") { OpdsScreen(vm = vm, onBack = { nav.popBackStack() }) }
        composable("appearance") { AppearanceScreen(vm = vm, onBack = { nav.popBackStack() }) }
        composable("permissions") { PermissionsScreen(onBack = { nav.popBackStack() }) }
    }
}
