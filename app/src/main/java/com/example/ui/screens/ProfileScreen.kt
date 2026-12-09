package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.FronteiraCloudRepository
import com.example.model.FronteiraCatalog
import com.example.ui.FronteiraViewModel
import com.example.ui.auth.EmailAuthFormErrors
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.submitEmailPasswordAuth
import com.example.ui.auth.validateEmailAuthForm
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldBright
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.CombatRed
import com.example.ui.theme.GridHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.OliveSurfaceHigh
import com.example.ui.theme.RadarGreen
import com.example.ui.theme.SageMuted
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

private enum class ProfileSubTab(val label: String) {
    OVERVIEW("RESUMO"),
    GUILDS("GUILDAS"),
    HISTORY("HISTÓRICO")
}

@Composable
fun ProfileScreen(
    currentUser: FirebaseUser?,
    onBackToGame: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToGame)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        if (currentUser == null) {
            UnauthenticatedProfileView(onBackToGame = onBackToGame)
        } else {
            key(currentUser.uid) {
                AuthenticatedProfileView(
                    user = currentUser,
                    onBackToGame = onBackToGame,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@Composable
private fun ProfileHeaderBar(
    title: String,
    subtitle: String,
    onBackToGame: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Surface(
        color = OliveSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, GridHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBackToGame,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("back_to_game_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar ao jogo",
                        tint = AmberGoldBright
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = BoneWhite)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                }
            }
            trailingAction?.invoke()
        }
    }
}

@Composable
private fun UnauthenticatedProfileView(
    onBackToGame: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordConfirmation by remember { mutableStateOf("") }
    var creatingAccount by rememberSaveable { mutableStateOf(true) }
    var didSubmitForm by remember { mutableStateOf(false) }
    var validationErrors by remember { mutableStateOf(EmailAuthFormErrors()) }

    Column(modifier = Modifier.fillMaxSize()) {
        ProfileHeaderBar(
            title = "PERFIL DO OPERADOR",
            subtitle = "FRONTEIRA ZERO · V. 2.8.0",
            onBackToGame = onBackToGame
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .widthIn(max = 560.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = AmberGoldBright
                                )
                                Text(
                                    text = "LOGIN OPCIONAL · MODO LIVRE ATIVO",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGoldBright
                                )
                            }

                            Text(
                                text = "CRIE SUA CONTA OU ENTRE",
                                style = MaterialTheme.typography.headlineMedium,
                                color = BoneWhite
                            )
                            Text(
                                text = "O login é opcional: jogue sem conta ou crie uma conta por e-mail/Google para sincronizar perfil, selos e guilda na nuvem.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SageMuted
                            )

                            if (creatingAccount) {
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { value ->
                                        displayName = value.take(20)
                                        if (didSubmitForm) {
                                            validationErrors = validateEmailAuthForm(
                                                displayName, email, password, passwordConfirmation, creatingAccount
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("email_auth_name_field"),
                                    enabled = !isLoading,
                                    singleLine = true,
                                    label = { Text("Nome do operador") },
                                    isError = validationErrors.displayName != null,
                                    supportingText = { validationErrors.displayName?.let { Text(it) } },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next
                                    )
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { value ->
                                    email = value.take(254)
                                    if (didSubmitForm) {
                                        validationErrors = validateEmailAuthForm(
                                            displayName, email, password, passwordConfirmation, creatingAccount
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("email_auth_email_field"),
                                enabled = !isLoading,
                                singleLine = true,
                                label = { Text("E-mail") },
                                isError = validationErrors.email != null,
                                supportingText = { validationErrors.email?.let { Text(it) } },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                )
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { value ->
                                    password = value.take(128)
                                    if (didSubmitForm) {
                                        validationErrors = validateEmailAuthForm(
                                            displayName, email, password, passwordConfirmation, creatingAccount
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("email_auth_password_field"),
                                enabled = !isLoading,
                                singleLine = true,
                                label = { Text("Senha") },
                                visualTransformation = PasswordVisualTransformation(),
                                isError = validationErrors.password != null,
                                supportingText = { validationErrors.password?.let { Text(it) } },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = if (creatingAccount) ImeAction.Next else ImeAction.Done
                                )
                            )

                            if (creatingAccount) {
                                OutlinedTextField(
                                    value = passwordConfirmation,
                                    onValueChange = { value ->
                                        passwordConfirmation = value.take(128)
                                        if (didSubmitForm) {
                                            validationErrors = validateEmailAuthForm(
                                                displayName, email, password, passwordConfirmation, creatingAccount
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("email_auth_password_confirmation_field"),
                                    enabled = !isLoading,
                                    singleLine = true,
                                    label = { Text("Confirmar senha") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    isError = validationErrors.passwordConfirmation != null,
                                    supportingText = { validationErrors.passwordConfirmation?.let { Text(it) } },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    )
                                )
                            }

                            Button(
                                onClick = {
                                    didSubmitForm = true
                                    val errors = validateEmailAuthForm(
                                        displayName = displayName,
                                        email = email,
                                        password = password,
                                        passwordConfirmation = passwordConfirmation,
                                        creatingAccount = creatingAccount
                                    )
                                    validationErrors = errors
                                    if (errors.isValid) {
                                        errorMessage = null
                                        isLoading = true
                                        submitEmailPasswordAuth(
                                            displayName = displayName,
                                            email = email,
                                            password = password,
                                            creatingAccount = creatingAccount,
                                            onAuthSuccess = {
                                                isLoading = false
                                                password = ""
                                                passwordConfirmation = ""
                                            },
                                            onAuthError = { message ->
                                                isLoading = false
                                                errorMessage = message
                                            },
                                            scope = scope
                                        )
                                    }
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberGold,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("email_auth_submit_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = ObsidianBg,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Text(
                                        if (creatingAccount) "CRIAR CONTA" else "ENTRAR COM E-MAIL",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    if (creatingAccount) "Já tem uma conta?" else "Novo por aqui?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SageMuted
                                )
                                TextButton(
                                    onClick = {
                                        creatingAccount = !creatingAccount
                                        didSubmitForm = false
                                        validationErrors = EmailAuthFormErrors()
                                        errorMessage = null
                                    },
                                    enabled = !isLoading,
                                    modifier = Modifier.testTag("email_auth_mode_toggle")
                                ) {
                                    Text(
                                        if (creatingAccount) "Entrar" else "Criar conta",
                                        color = AmberGoldBright
                                    )
                                }
                            }

                            if (errorMessage != null) {
                                Surface(
                                    color = CombatRed.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, CombatRed, RoundedCornerShape(8.dp))
                                ) {
                                    Text(
                                        text = errorMessage ?: "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BoneWhite,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { isLoading = false },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isLoading = false }
                                    )
                                },
                                enabled = !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberGold,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("profile_google_sign_in_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = ObsidianBg,
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(Icons.Default.Login, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("CONTINUAR COM GOOGLE", style = MaterialTheme.typography.titleMedium)
                                }
                            }

                            OutlinedButton(
                                onClick = onBackToGame,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("return_to_webview_button")
                            ) {
                                Icon(Icons.Default.SportsEsports, contentDescription = null, tint = RadarGreen)
                                Spacer(Modifier.width(8.dp))
                                Text("CONTINUAR NO JOGO (V. 2.8.0)", color = RadarGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedProfileView(
    user: FirebaseUser,
    onBackToGame: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val db = remember(context) {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }
    val viewModel: FronteiraViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                FronteiraViewModel(
                    repository = FronteiraCloudRepository(db),
                    currentUserId = user.uid,
                    displayName = user.displayName
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var subTab by rememberSaveable { mutableStateOf(ProfileSubTab.OVERVIEW) }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissToast()
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            ProfileHeaderBar(
                title = uiState.profile.callsign.ifBlank { user.displayName ?: "OPERADOR FZ" },
                subtitle = "NUVEM CONECTADA · V. 2.8.0",
                onBackToGame = onBackToGame,
                trailingAction = {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sair da conta Google",
                            tint = CombatRed
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val errMsg = uiState.errorMessage
            if (errMsg != null) {
                Surface(
                    color = CombatRed.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .border(1.dp, CombatRed, RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = BoneWhite,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::dismissError) {
                            Text("FECHAR", color = AmberGoldBright)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSubTab.entries.forEach { tab ->
                    val active = tab == subTab
                    FilterChip(
                        selected = active,
                        onClick = { subTab = tab },
                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberGold,
                            selectedLabelColor = ObsidianBg,
                            containerColor = OliveSurfaceHigh,
                            labelColor = BoneWhite
                        )
                    )
                }
            }

            when (subTab) {
                ProfileSubTab.OVERVIEW -> {
                    val levelInt = uiState.profile.level.toInt()
                    val rank = FronteiraCatalog.rankForLevel(levelInt)
                    val nextLevelXp = levelInt * 1000
                    val xpProgress = (uiState.profile.xp.toFloat() / nextLevelXp.toFloat()).coerceIn(0f, 1f)

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Surface(
                                    color = OliveSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_operator_vulture),
                                            contentDescription = "Operador",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(76.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.dp, AmberGold, RoundedCornerShape(8.dp))
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.CloudDone,
                                                    contentDescription = null,
                                                    tint = RadarGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = user.email ?: "Conta Google Conectada",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RadarGreen
                                                )
                                            }
                                            Text(
                                                text = "${rank.label.uppercase()} · NÍVEL $levelInt",
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = BoneWhite
                                            )
                                            LinearProgressIndicator(
                                                progress = { xpProgress },
                                                color = AmberGold,
                                                trackColor = GridHairline,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                            Text(
                                                text = "${uiState.profile.xp} / $nextLevelXp XP · ${uiState.profile.points} CRÉDITOS FZ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SageMuted
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    color = OliveSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, GridHairline, RoundedCornerShape(10.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(
                                                Icons.Default.WorkspacePremium,
                                                contentDescription = null,
                                                tint = if (uiState.profile.founderSealUnlocked) AmberGoldBright else SageMuted
                                            )
                                            Column {
                                                Text("SELO DE FUNDADOR", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                                Text(
                                                    text = if (uiState.profile.founderSealUnlocked) "Desbloqueado na conta" else "Funde uma guilda na aba Guildas",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SageMuted
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (uiState.profile.founderSealUnlocked) "ATIVO" else "INATIVO",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (uiState.profile.founderSealUnlocked) RadarGreen else SageMuted
                                        )
                                    }
                                }
                            }

                            item {
                                Button(
                                    onClick = onBackToGame,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberGold,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                ) {
                                    Icon(Icons.Default.SportsEsports, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("VOLTAR AO JOGO · V. 2.8.0", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }

                ProfileSubTab.GUILDS -> {
                    GuildsScreen(
                        uiState = uiState,
                        onCreateGuild = viewModel::createGuild,
                        onJoinGuild = viewModel::joinGuildByCode,
                        onUpgradeEmblem = viewModel::upgradeGuildEmblem,
                        onLeaveGuild = viewModel::leaveGuild
                    )
                }

                ProfileSubTab.HISTORY -> {
                    HistoryScreen(
                        uiState = uiState,
                        onClearHistory = viewModel::clearHistory
                    )
                }
            }
        }
    }
}
