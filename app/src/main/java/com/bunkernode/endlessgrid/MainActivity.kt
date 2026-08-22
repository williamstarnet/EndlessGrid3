package com.bunkernode.endlessgrid

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint as NativePaint
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.bunkernode.endlessgrid.core.ads.AdManager
import com.bunkernode.endlessgrid.core.audio.AudioManager
import com.bunkernode.endlessgrid.core.billing.BillingManager
import com.bunkernode.endlessgrid.data.repository.GameRepositoryImpl
import com.bunkernode.endlessgrid.domain.model.BlockShape
import com.bunkernode.endlessgrid.domain.usecase.GameLogicUseCase
import com.bunkernode.endlessgrid.presentation.AboutActivity
import com.bunkernode.endlessgrid.presentation.customview.GameGrid
import com.bunkernode.endlessgrid.presentation.leaderboard.LeaderboardScreen
import com.bunkernode.endlessgrid.presentation.theme.EndlessGridTheme
import com.bunkernode.endlessgrid.presentation.viewmodel.GameViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var adManager: AdManager
    private lateinit var billingManager: BillingManager
    private lateinit var audioManager: AudioManager
    
    private val viewModel: GameViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = GameRepositoryImpl(applicationContext)
                return GameViewModel(GameLogicUseCase(), repository) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        adManager = AdManager(this)
        billingManager = BillingManager(this)
        audioManager = AudioManager(this)

        billingManager.listener = object : BillingManager.BillingListener {
            override fun onRemoveAdsPurchased() {
                viewModel.setAdFreeUnlocked(true)
                Toast.makeText(this@MainActivity, "Anúncios removidos com sucesso!", Toast.LENGTH_SHORT).show()
            }
        }
        
        setContent {
            EndlessGridTheme {
                MainScreen(
                    viewModel = viewModel,
                    adManager = adManager,
                    audioManager = audioManager,
                    billingManager = billingManager
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        audioManager.release()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: GameViewModel,
    adManager: AdManager,
    audioManager: AudioManager,
    billingManager: BillingManager
) {
    val gameState by viewModel.gameState.collectAsState()
    val selectedBlock by viewModel.selectedBlock.collectAsState()
    val context = LocalContext.current
    
    var showGameOverDialog by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf("game") }

    if (currentScreen == "leaderboard") {
        LeaderboardScreen(onBack = { currentScreen = "game" })
        return
    }

    LaunchedEffect(gameState.isGameOver) {
        if (gameState.isGameOver) {
            showGameOverDialog = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.app_name)) },
                actions = {
                    IconButton(onClick = {
                        context.startActivity(Intent(context, AboutActivity::class.java))
                    }) {
                        Icon(Icons.Default.Info, contentDescription = null)
                    }
                    TextButton(onClick = { 
                        (context as? android.app.Activity)?.finishAffinity() 
                    }) {
                        Text(stringResource(id = R.string.action_exit), fontWeight = FontWeight.Bold)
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
            // Stats Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.score_label, gameState.score),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(id = R.string.high_score_label, gameState.highScore),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (gameState.isFeverMode) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hold and Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Card(
                    modifier = Modifier.size(80.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "HOLD",
                            modifier = Modifier.align(Alignment.TopCenter).alpha(0.6f),
                            fontSize = 10.sp
                        )
                        gameState.heldBlock?.let { block ->
                            Image(
                                bitmap = createBlockBitmap(block).asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = {
                        viewModel.rotateSelectedBlock()
                        audioManager.vibrate(30)
                    }) {
                        Icon(painterResource(id = android.R.drawable.ic_menu_rotate), contentDescription = "Girar")
                    }
                    IconButton(onClick = {
                        viewModel.holdSelectedBlock()
                        audioManager.vibrate(30)
                    }) {
                        Icon(painterResource(id = android.R.drawable.ic_menu_save), contentDescription = "Reservar")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Game Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
            ) {
                GameGrid(
                    gameState = gameState,
                    draggingBlock = selectedBlock,
                    onDrop = { r, c ->
                        val placed = viewModel.tryPlaceBlock(r, c)
                        if (placed) {
                            audioManager.vibrateSuccess()
                        } else {
                            viewModel.selectBlock(null)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button
            Button(
                onClick = {
                    if (gameState.isGameOver) {
                        viewModel.startNewGame()
                    } else if (gameState.availableBlocks.isNotEmpty()) {
                        val next = gameState.availableBlocks.first()
                        viewModel.selectBlock(next)
                        Toast.makeText(context, "Arraste no tabuleiro para posicionar!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = if (gameState.isGameOver) {
                        "${stringResource(id = R.string.game_over_title)} - Jogar Novamente"
                    } else {
                        stringResource(id = R.string.btn_execute_status, gameState.availableBlocks.size)
                    }
                )
            }
        }
    }

    if (showGameOverDialog) {
        AlertDialog(
            onDismissRequest = { showGameOverDialog = false },
            title = { Text(stringResource(id = R.string.game_over_title)) },
            text = { Text("Sua pontuação final foi: ${gameState.score}") },
            confirmButton = {
                TextButton(onClick = {
                    showGameOverDialog = false
                    viewModel.startNewGame()
                }) {
                    Text("Novo Jogo")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showGameOverDialog = false
                        if (gameState.isAdFree) {
                            viewModel.reviveFromAd()
                        } else if (adManager.isAdAvailable()) {
                            adManager.showRewardedAd { viewModel.reviveFromAd() }
                        } else {
                            Toast.makeText(context, "Anúncio não disponível", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text(stringResource(id = R.string.btn_revive_ad))
                    }
                    TextButton(onClick = { (context as MainActivity).finishAffinity() }) {
                        Text(stringResource(id = R.string.action_exit))
                    }
                }
            }
        )
    }
}

fun createBlockBitmap(block: BlockShape): Bitmap {
    val size = 200
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = NativeCanvas(bitmap)
    val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply { color = block.color }
    
    val maxDim = maxOf(block.width, block.height)
    val cellSize = (size / maxDim).toFloat()
    
    for (r in 0 until block.height) {
        for (c in 0 until block.width) {
            if (block.shape[r][c]) {
                canvas.drawRoundRect(
                    c * cellSize + 4, r * cellSize + 4,
                    (c + 1) * cellSize - 4, (r + 1) * cellSize - 4,
                    8f, 8f, paint
                )
            }
        }
    }
    return bitmap
}
