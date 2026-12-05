package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.preferences.ThemeMode
import com.example.ui.screens.MainScreen
import com.example.ui.screens.PortadaScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.theme.HimnarioTheme
import com.example.ui.viewmodel.HimnarioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: HimnarioViewModel = viewModel()
            val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
            val readingPrefs by viewModel.readingPreferences.collectAsStateWithLifecycle()
            val highlightTerms by viewModel.lastHighlightTerms.collectAsStateWithLifecycle()
            val importMessage by viewModel.importMessage.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (readingPrefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            HimnarioTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        MainScreen(
                            uiState = homeState,
                            themeMode = readingPrefs.themeMode,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onSelectTab = viewModel::selectTab,
                            onSelectTag = viewModel::selectTag,
                            onOpenCanto = { cantoId, terms ->
                                viewModel.onCantoOpened(cantoId, terms)
                                navController.navigate("reading/$cantoId")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onClearHistory = viewModel::clearHistory,
                            onApplySuggestion = viewModel::applySuggestion,
                            onToggleTheme = viewModel::toggleDarkLightMode,
                            onOpenPortada = {
                                navController.navigate(ROUTE_PORTADA)
                            }
                        )
                    }

                    composable(
                        route = "reading/{cantoId}",
                        arguments = listOf(
                            navArgument("cantoId") { type = NavType.IntType }
                        )
                    ) { backStackEntry ->
                        val cantoId = backStackEntry.arguments?.getInt("cantoId") ?: 1
                        val cantoFlow = androidx.compose.runtime.remember(cantoId) {
                            viewModel.getCantoByIdFlow(cantoId)
                        }
                        val canto by cantoFlow.collectAsStateWithLifecycle()

                        ReadingScreen(
                            canto = canto,
                            preferences = readingPrefs,
                            highlightQuery = homeState.searchQuery,
                            highlightTerms = highlightTerms,
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onToggleTheme = viewModel::toggleDarkLightMode
                        )
                    }

                    composable(ROUTE_PORTADA) {
                        PortadaScreen(
                            portada = homeState.portada,
                            totalCantos = homeState.totalCantos,
                            importMessage = importMessage,
                            onBack = { navController.popBackStack() },
                            onImportJsonUri = { uri ->
                                viewModel.importCantosFromUri(contentResolver, uri)
                            },
                            onClearImportMessage = viewModel::clearImportMessage
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val ROUTE_HOME = "home"
        const val ROUTE_PORTADA = "portada"
    }
}
