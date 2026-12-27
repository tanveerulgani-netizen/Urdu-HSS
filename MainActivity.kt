package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.ScholarlyRepository
import com.example.ui.ScholarlyApp
import com.example.ui.ScholarlyViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.ScholarlyTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            ScholarlyTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentUser by Firebase.auth
        .authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen()
    } else {
        key(user.uid, user.email.orEmpty()) {
            val databaseId = context.getString(R.string.firestore_database_id)
            val prefs = remember(context) {
                context.applicationContext.getSharedPreferences("scholarly_prefs", android.content.Context.MODE_PRIVATE)
            }
            val repository = remember(databaseId, prefs) {
                ScholarlyRepository(
                    db = FirebaseFirestore.getInstance(databaseId),
                    prefs = prefs,
                )
            }
            val viewModel: ScholarlyViewModel = viewModel(
                key = "${user.uid}_${user.email.orEmpty()}",
                factory = ScholarlyViewModel.Factory(
                    repository = repository,
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                ),
            )
            ScholarlyApp(
                viewModel = viewModel,
                onSignOut = { signOutUser(scope) },
            )
        }
    }
}
