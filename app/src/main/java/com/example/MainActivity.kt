package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.preferences.ThemeMode
import com.example.ui.components.PersonalizacionSheet
import com.example.ui.screens.EstribilloReadingScreen
import com.example.ui.screens.InformacionInicialScreen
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

            var showPersonalizacion by remember { mutableStateOf(false) }

            HimnarioTheme(
                darkTheme = darkTheme,
                palette = readingPrefs.themePalette
            ) {
                val navController = rememberNavController()

                if (showPersonalizacion) {
                    PersonalizacionSheet(
                        preferences = readingPrefs,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onSelectPalette = viewModel::setThemePalette,
                        onAdjustFontSize = viewModel::adjustFontSize,
                        onDismiss = { showPersonalizacion = false }
                    )
                }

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
                            onOpenEstribillo = { numero ->
                                navController.navigate("estribillo/$numero")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onClearHistory = viewModel::clearHistory,
                            onApplySuggestion = viewModel::applySuggestion,
                            onOpenPersonalizacion = { showPersonalizacion = true },
                            onOpenInfoInicial = {
                                navController.navigate(ROUTE_INFO_INICIAL)
                            },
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
                        val cantoFlow = remember(cantoId) {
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
                            onOpenPersonalizacion = { showPersonalizacion = true }
                        )
                    }

                    composable(
                        route = "estribillo/{numero}",
                        arguments = listOf(
                            navArgument("numero") { type = NavType.IntType }
                        )
                    ) { backStackEntry ->
                        val numero = backStackEntry.arguments?.getInt("numero") ?: 1
                        val estribilloFlow = remember(numero) {
                            viewModel.getEstribilloByNumberFlow(numero)
                        }
                        val estribillo by estribilloFlow.collectAsStateWithLifecycle()

                        EstribilloReadingScreen(
                            estribillo = estribillo,
                            preferences = readingPrefs,
                            onBack = { navController.popBackStack() },
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onOpenPersonalizacion = { showPersonalizacion = true }
                        )
                    }

                    composable(ROUTE_INFO_INICIAL) {
                        InformacionInicialScreen(
                            info = homeState.informacionInicial,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_PORTADA) {
                        PortadaScreen(
                            portada = homeState.portada,
                            totalCantos = homeState.totalCantos,
                            importMessage = importMessage,
                            onBack = { navController.popBackStack() },
                            onOpenInfoInicial = {
                                navController.navigate(ROUTE_INFO_INICIAL)
                            },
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
        const val ROUTE_INFO_INICIAL = "info_inicial"
    }
}
