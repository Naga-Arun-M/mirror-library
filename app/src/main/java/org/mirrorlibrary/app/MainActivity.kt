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
import org.mirrorlibrary.app.ui.screens.BooksScreen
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
        setContent { MirrorLibraryTheme { App(vm) } }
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
        }
    }
}
