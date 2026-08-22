package com.bunkernode.endlessgrid.presentation

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bunkernode.endlessgrid.BuildConfig
import com.bunkernode.endlessgrid.R
import com.bunkernode.endlessgrid.core.billing.BillingManager
import com.bunkernode.endlessgrid.data.repository.GameRepositoryImpl
import com.bunkernode.endlessgrid.presentation.theme.EndlessGridTheme
import kotlinx.coroutines.launch

class AboutActivity : ComponentActivity() {

    private lateinit var billingManager: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        billingManager = BillingManager(this)
        val repository = GameRepositoryImpl(applicationContext)
        
        setContent {
            var isAdFree by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                isAdFree = repository.isAdFreeUnlocked()
            }

            billingManager.listener = object : BillingManager.BillingListener {
                override fun onRemoveAdsPurchased() {
                    coroutineScope.launch {
                        repository.setAdFreeUnlocked(true)
                        isAdFree = true
                        Toast.makeText(this@AboutActivity, "Anúncios removidos!", Toast.LENGTH_LONG).show()
                    }
                }
            }

            EndlessGridTheme {
                AboutScreenContent(
                    billingManager = billingManager,
                    isAdFree = isAdFree,
                    onBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreenContent(
    billingManager: BillingManager,
    isAdFree: Boolean,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "BunkerNode Labs",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Autor: William S Silva",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            id = R.string.version_format,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.BUILD_DATE
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { billingManager.launchBillingFlow() },
                        enabled = !isAdFree,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isAdFree) "Versão Premium Ativada" else "Remover Anúncios (Permanente)"
                            )
                        }
                    }
                }
            }
        }
    }
}
