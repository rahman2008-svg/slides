package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppDatabase
import com.example.data.PresentationRepository
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize local offline database and repository
        val database = AppDatabase.getDatabase(this)
        val repository = PresentationRepository(database.presentationDao())
        val viewModelFactory = PresentationViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[PresentationViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        // 1. Home Dashboard Route
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onNavigateToEditor = { presentationId ->
                                    viewModel.loadPresentation(presentationId)
                                    navController.navigate("editor/$presentationId")
                                }
                            )
                        }

                        // 2. Responsive Slide Editor Workspace Route
                        composable(
                            route = "editor/{presentationId}",
                            arguments = listOf(navArgument("presentationId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val presentationId = backStackEntry.arguments?.getLong("presentationId") ?: 0L
                            
                            // Load presentation states upon active entry
                            LaunchedEffect(presentationId) {
                                viewModel.loadPresentation(presentationId)
                            }

                            EditorScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                },
                                onNavigateToPresent = {
                                    navController.navigate("present")
                                }
                            )
                        }

                        // 3. Full-Screen Presenter Slideshow Route
                        composable("present") {
                            PresenterScreen(
                                viewModel = viewModel,
                                onClosePresentation = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
