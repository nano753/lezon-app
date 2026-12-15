package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ui.components.LezonDimens
import com.example.ui.components.LezonLogoMark
import com.example.ui.components.LezonNoticeBanner
import com.example.ui.components.LezonPrimaryButton
import com.example.ui.components.LezonSecondaryButton
import com.example.ui.theme.LezonBg
import com.example.ui.theme.LezonDanger
import com.example.ui.theme.LezonGreenMint
import com.example.ui.theme.LezonLime
import com.example.ui.theme.LezonLine
import com.example.ui.theme.LezonMuted
import com.example.ui.theme.LezonPanel
import com.example.ui.theme.LezonPanel2
import com.example.ui.theme.LezonPurple
import java.time.LocalDate

private val AuthEmailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
private val AuthUsernameRegex = Regex("^[a-z0-9._]{3,24}$")

/**
 * Entrada da LEZON.
 *
 * Deslogado cai direto em ENTRAR, com "Ainda não tem conta? Cadastrar" embaixo.
 * O cadastro é em 5 etapas (nome, nascimento, @usuário, e-mail/senha e foto
 * opcional), sem pedir cidade: Portel/PA é o padrão interno do coordenador.
 */
@Composable
fun AuthModalScreen(
    isSupabaseConfigured: Boolean,
    isAuthLoading: Boolean,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (
        name: String,
        username: String,
        birthDateIso: String,
        photoUri: String,
        email: String,
        password: String
    ) -> Unit,
    onCheckUsername: (username: String, callback: (Boolean?) -> Unit) -> Unit,
    onRecoverPassword: (email: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var isRegisterMode by rememberSaveable { mutableStateOf(false) }
    var regStep by rememberSaveable { mutableStateOf(1) }
    var showRecoverDialog by rememberSaveable { mutableStateOf(false) }

    var loginEmail by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }
    var loginEmailError by rememberSaveable { mutableStateOf<String?>(null) }
    var loginPasswordError by rememberSaveable { mutableStateOf<String?>(null) }

    var regFirstName by rememberSaveable { mutableStateOf("") }
    var regLastName by rememberSaveable { mutableStateOf("") }
    var regFirstNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var regLastNameError by rememberSaveable { mutableStateOf<String?>(null) }

    // Só os 8 dígitos (ddmmaaaa); a máscara dd/mm/aaaa é montada na exibição.
    var regBirthDigits by rememberSaveable { mutableStateOf("") }
    var regBirthError by rememberSaveable { mutableStateOf<String?>(null) }

    var regUsername by rememberSaveable { mutableStateOf("") }
    var regUsernameError by rememberSaveable { mutableStateOf<String?>(null) }
    // "", "available", "taken" ou "unknown" — sempre referente a checkedUsername.
    var usernameStatus by rememberSaveable { mutableStateOf("") }
    var checkedUsername by rememberSaveable { mutableStateOf("") }
    var isCheckingUsername by remember { mutableStateOf(false) }

    var regEmail by rememberSaveable { mutableStateOf("") }
    var regPassword by rememberSaveable { mutableStateOf("") }
    var regEmailError by rememberSaveable { mutableStateOf<String?>(null) }
    var regPasswordError by rememberSaveable { mutableStateOf<String?>(null) }

    var regPhotoUri by rememberSaveable { mutableStateOf("") }

    var recoverEmail by rememberSaveable { mutableStateOf("") }
    var recoverError by rememberSaveable { mutableStateOf<String?>(null) }
    var recoverSubmitted by rememberSaveable { mutableStateOf(false) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            regPhotoUri = uri.toString()
        }
    }

    fun openPhotoPicker() {
        photoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun submitLogin() {
        val email = loginEmail.trim()
        loginEmailError = when {
            email.isEmpty() -> "Digite seu e-mail."
            !AuthEmailRegex.matches(email) -> "Esse e-mail parece incompleto. Confira e tente de novo."
            else -> null
        }
        loginPasswordError = if (loginPassword.isEmpty()) "Digite sua senha." else null
        if (loginEmailError == null && loginPasswordError == null) {
            onLogin(email, loginPassword)
        }
    }

    fun goBackRegisterStep() {
        if (regStep > 1) {
            regStep -= 1
        } else {
            isRegisterMode = false
        }
    }

    fun checkUsernameAndAdvance() {
        val username = regUsername.trim().removePrefix("@").lowercase()
        regUsername = username
        regUsernameError = when {
            username.isEmpty() -> "Escolha um @usuário para continuar."
            username.length < 3 -> "Use pelo menos 3 caracteres."
            username.length > 24 -> "Use no máximo 24 caracteres."
            !AuthUsernameRegex.matches(username) ->
                "Use só letras minúsculas, números, ponto e underline, sem espaços."
            else -> null
        }
        if (regUsernameError != null) return
        if (usernameStatus == "available" && checkedUsername == username) {
            regStep = 4
            return
        }
        if (isCheckingUsername) return
        isCheckingUsername = true
        onCheckUsername(username) { result ->
            isCheckingUsername = false
            checkedUsername = username
            when (result) {
                true -> {
                    usernameStatus = "available"
                    // Só avança se a pessoa ainda estiver nesta etapa.
                    if (isRegisterMode && regStep == 3) regStep = 4
                }
                false -> usernameStatus = "taken"
                null -> usernameStatus = "unknown"
            }
        }
    }

    fun advanceRegisterStep() {
        when (regStep) {
            1 -> {
                regFirstNameError =
                    if (regFirstName.isBlank()) "Digite seu nome." else null
                regLastNameError =
                    if (regLastName.isBlank()) "Digite seu sobrenome." else null
                if (regFirstNameError == null && regLastNameError == null) regStep = 2
            }
            2 -> {
                regBirthError = birthDateError(regBirthDigits)
                if (regBirthError == null) regStep = 3
            }
            3 -> checkUsernameAndAdvance()
            4 -> {
                val email = regEmail.trim()
                regEmailError = when {
                    email.isEmpty() -> "Digite seu e-mail."
                    !AuthEmailRegex.matches(email) ->
                        "Esse e-mail parece incompleto. Confira e tente de novo."
                    else -> null
                }
                regPasswordError = when {
                    regPassword.isEmpty() -> "Crie uma senha."
                    regPassword.length < 6 -> "A senha precisa ter pelo menos 6 caracteres."
                    else -> null
                }
                if (regEmailError == null && regPasswordError == null) regStep = 5
            }
        }
    }

    fun submitRegister(photoUri: String) {
        val birthDateIso = parseBirthDate(regBirthDigits)?.toString() ?: return
        val fullName = "${regFirstName.trim()} ${regLastName.trim()}".trim()
        onRegister(
            fullName,
            regUsername.trim().removePrefix("@").lowercase(),
            birthDateIso,
            photoUri,
            regEmail.trim(),
            regPassword
        )
    }

    BackHandler(enabled = isRegisterMode && !isAuthLoading && !isCheckingUsername) {
        goBackRegisterStep()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(LezonPurple.copy(alpha = 0.25f), LezonBg)
                )
            )
            .safeDrawingPadding()
            .imePadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(26.dp),
            color = LezonPanel,
            border = BorderStroke(1.dp, LezonLine),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!isRegisterMode) {
                    LezonLogoMark(modifier = Modifier.size(78.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Entrar na LEZON",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sua conta é sua: trocou de número, seu @ continua com você.",
                        color = LezonMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )

                    if (!isSupabaseConfigured) {
                        Spacer(modifier = Modifier.height(14.dp))
                        LezonNoticeBanner(
                            text = "A LEZON está sem conexão com o servidor agora. Tente de novo em instantes."
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AuthTextField(
                            value = loginEmail,
                            onValueChange = {
                                loginEmail = it
                                loginEmailError = null
                            },
                            label = "E-mail",
                            placeholder = "voce@email.com",
                            error = loginEmailError,
                            enabled = !isAuthLoading,
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                            testTag = "login_email_input"
                        )
                        AuthTextField(
                            value = loginPassword,
                            onValueChange = {
                                loginPassword = it
                                loginPasswordError = null
                            },
                            label = "Senha",
                            placeholder = "Sua senha",
                            error = loginPasswordError,
                            enabled = !isAuthLoading,
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                            visualTransformation = PasswordVisualTransformation(),
                            onImeAction = { if (!isAuthLoading) submitLogin() },
                            testTag = "login_password_input"
                        )

                        LezonPrimaryButton(
                            text = if (isAuthLoading) "Entrando..." else "Entrar",
                            isLoading = isAuthLoading,
                            enabled = !isAuthLoading,
                            onClick = { submitLogin() },
                            height = 54.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_submit_button")
                        )

                        TextButton(
                            onClick = {
                                recoverEmail = loginEmail
                                recoverError = null
                                recoverSubmitted = false
                                showRecoverDialog = true
                            },
                            enabled = !isAuthLoading,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .heightIn(min = 48.dp)
                                .testTag("forgot_password_button")
                        ) {
                            Text(
                                text = "Esqueci minha senha",
                                color = LezonLime,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Cadastrar fica embaixo, bem visível, sem aba escondida.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LezonPanel2)
                                .clickable(enabled = !isAuthLoading) {
                                    isRegisterMode = true
                                    regStep = 1
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("auth_go_register_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Ainda não tem conta? ",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Cadastrar",
                                    color = LezonLime,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                } else {
                    // ---------- Cadastro em 5 etapas ----------
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LezonLogoMark(modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Criar conta",
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Passo $regStep de 5",
                                color = LezonLime,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("register_step_label")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (step in 1..5) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (step <= regStep) LezonLime else LezonPanel2
                                    )
                            )
                        }
                    }

                    if (!isSupabaseConfigured) {
                        Spacer(modifier = Modifier.height(14.dp))
                        LezonNoticeBanner(
                            text = "A LEZON está sem conexão com o servidor agora. Tente de novo em instantes."
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    when (regStep) {
                        1 -> {
                            RegisterStepHeader(
                                title = "Qual é o seu nome?",
                                subtitle = "É assim que as pessoas vão te conhecer na LEZON."
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AuthTextField(
                                    value = regFirstName,
                                    onValueChange = {
                                        regFirstName = it.take(40)
                                        regFirstNameError = null
                                    },
                                    label = "Nome",
                                    placeholder = "Seu nome",
                                    error = regFirstNameError,
                                    enabled = !isAuthLoading,
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                    testTag = "register_first_name_input"
                                )
                                AuthTextField(
                                    value = regLastName,
                                    onValueChange = {
                                        regLastName = it.take(40)
                                        regLastNameError = null
                                    },
                                    label = "Sobrenome",
                                    placeholder = "Seu sobrenome",
                                    error = regLastNameError,
                                    enabled = !isAuthLoading,
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done,
                                    onImeAction = { advanceRegisterStep() },
                                    testTag = "register_last_name_input"
                                )
                            }
                        }

                        2 -> {
                            RegisterStepHeader(
                                title = "Quando você nasceu?",
                                subtitle = "Digite dia, mês e ano. Você precisa ter 13 anos ou mais."
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            AuthTextField(
                                value = formatBirthDigits(regBirthDigits),
                                onValueChange = { typed ->
                                    regBirthDigits = typed.filter { it.isDigit() }.take(8)
                                    regBirthError = null
                                },
                                label = "Data de nascimento",
                                placeholder = "dd/mm/aaaa",
                                error = regBirthError,
                                helper = "Exemplo: 25/12/2000",
                                enabled = !isAuthLoading,
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                                onImeAction = { advanceRegisterStep() },
                                testTag = "register_birth_date_input"
                            )
                        }

                        3 -> {
                            RegisterStepHeader(
                                title = "Escolha seu @usuário",
                                subtitle = "É o seu nome na LEZON, tipo @nano. Ele é só seu e não depende do seu número."
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            val usernameStatusError = when {
                                regUsernameError != null -> regUsernameError
                                checkedUsername == regUsername && usernameStatus == "taken" ->
                                    "Esse @ já está sendo usado. Tente outro."
                                checkedUsername == regUsername && usernameStatus == "unknown" ->
                                    "Não deu para conferir agora. Confira sua internet e toque em Conferir novamente."
                                else -> null
                            }
                            AuthTextField(
                                value = regUsername,
                                onValueChange = { typed ->
                                    regUsername = typed
                                        .trimStart()
                                        .removePrefix("@")
                                        .replace(" ", "")
                                        .lowercase()
                                        .take(32)
                                    regUsernameError = null
                                    if (regUsername != checkedUsername) usernameStatus = ""
                                },
                                label = "@usuário",
                                placeholder = "seu.nome",
                                error = usernameStatusError,
                                helper = "De 3 a 24 caracteres: letras minúsculas, números, ponto e underline.",
                                enabled = !isAuthLoading && !isCheckingUsername,
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Done,
                                prefix = {
                                    Text(
                                        text = "@",
                                        color = LezonLime,
                                        fontWeight = FontWeight.Black
                                    )
                                },
                                onImeAction = { advanceRegisterStep() },
                                testTag = "register_username_input"
                            )

                            if (isCheckingUsername) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.testTag("register_username_checking")
                                ) {
                                    CircularProgressIndicator(
                                        color = LezonLime,
                                        strokeWidth = 2.4.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Conferindo se esse @ está livre...",
                                        color = LezonMuted,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            } else if (
                                usernameStatus == "available" &&
                                checkedUsername == regUsername &&
                                regUsername.isNotEmpty()
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("register_username_available")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LezonGreenMint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Esse @ está livre.",
                                        color = LezonGreenMint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (
                                usernameStatus == "unknown" &&
                                checkedUsername == regUsername
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                LezonSecondaryButton(
                                    text = "Conferir novamente",
                                    onClick = { checkUsernameAndAdvance() },
                                    enabled = !isAuthLoading && !isCheckingUsername,
                                    height = 52.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_username_recheck_button")
                                )
                            }
                        }

                        4 -> {
                            RegisterStepHeader(
                                title = "E-mail e senha",
                                subtitle = "Com eles você entra na sua conta em qualquer celular."
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AuthTextField(
                                    value = regEmail,
                                    onValueChange = {
                                        regEmail = it
                                        regEmailError = null
                                    },
                                    label = "E-mail",
                                    placeholder = "voce@email.com",
                                    error = regEmailError,
                                    enabled = !isAuthLoading,
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next,
                                    testTag = "register_email_input"
                                )
                                AuthTextField(
                                    value = regPassword,
                                    onValueChange = {
                                        regPassword = it
                                        regPasswordError = null
                                    },
                                    label = "Senha",
                                    placeholder = "Mínimo de 6 caracteres",
                                    error = regPasswordError,
                                    helper = "Use pelo menos 6 caracteres.",
                                    enabled = !isAuthLoading,
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    visualTransformation = PasswordVisualTransformation(),
                                    onImeAction = { advanceRegisterStep() },
                                    testTag = "register_password_input"
                                )
                            }
                        }

                        else -> {
                            RegisterStepHeader(
                                title = "Foto de perfil",
                                subtitle = "Coloque uma foto para as pessoas te reconhecerem. Se não quiser agora, é só pular."
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Box(
                                modifier = Modifier
                                    .size(132.dp)
                                    .clip(CircleShape)
                                    .background(LezonPanel2)
                                    .clickable(enabled = !isAuthLoading) { openPhotoPicker() }
                                    .testTag("register_photo_preview"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (regPhotoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = regPhotoUri,
                                        contentDescription = "Sua foto de perfil",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = LezonMuted,
                                        modifier = Modifier.size(58.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            LezonSecondaryButton(
                                text = if (regPhotoUri.isBlank()) "Escolher foto" else "Trocar foto",
                                leadingIcon = Icons.Rounded.PhotoCamera,
                                onClick = { openPhotoPicker() },
                                enabled = !isAuthLoading,
                                height = 52.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_photo_pick_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    if (regStep < 5) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LezonSecondaryButton(
                                text = "Voltar",
                                onClick = { goBackRegisterStep() },
                                enabled = !isAuthLoading && !isCheckingUsername,
                                height = 54.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("register_back_button")
                            )
                            LezonPrimaryButton(
                                text = if (isCheckingUsername) "Conferindo..." else "Próximo",
                                isLoading = isCheckingUsername,
                                enabled = !isAuthLoading && !isCheckingUsername,
                                onClick = { advanceRegisterStep() },
                                height = 54.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("register_next_button")
                            )
                        }
                    } else {
                        LezonPrimaryButton(
                            text = if (isAuthLoading) "Criando conta..." else "Concluir",
                            isLoading = isAuthLoading,
                            enabled = !isAuthLoading,
                            onClick = { submitRegister(regPhotoUri) },
                            height = 54.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_submit_button")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LezonSecondaryButton(
                                text = "Voltar",
                                onClick = { goBackRegisterStep() },
                                enabled = !isAuthLoading,
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("register_back_button")
                            )
                            LezonSecondaryButton(
                                text = "Pular foto",
                                onClick = { submitRegister("") },
                                enabled = !isAuthLoading,
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("register_skip_photo_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { isRegisterMode = false },
                        enabled = !isAuthLoading && !isCheckingUsername,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_go_login_button")
                    ) {
                        Text(
                            text = "Já tem conta? ",
                            color = Color.White
                        )
                        Text(
                            text = "Entrar",
                            color = LezonLime,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }

    if (showRecoverDialog) {
        Dialog(onDismissRequest = { if (!isAuthLoading) showRecoverDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = LezonPanel,
                border = BorderStroke(1.dp, LezonLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Recuperar senha",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    if (recoverSubmitted) {
                        LezonNoticeBanner(
                            text = "Se esse e-mail estiver cadastrado, você vai receber um e-mail para criar uma nova senha. Verifique também o spam.",
                            modifier = Modifier.testTag("recover_confirmation_banner")
                        )
                        LezonPrimaryButton(
                            text = "Entendi",
                            onClick = { showRecoverDialog = false },
                            height = LezonDimens.CompactButtonHeight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recover_done_button")
                        )
                    } else {
                        Text(
                            text = "Digite o e-mail cadastrado para receber o código ou link de recuperação.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LezonMuted
                        )
                        AuthTextField(
                            value = recoverEmail,
                            onValueChange = {
                                recoverEmail = it
                                recoverError = null
                            },
                            label = "E-mail",
                            placeholder = "voce@email.com",
                            error = recoverError,
                            enabled = !isAuthLoading,
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                            onImeAction = {
                                val email = recoverEmail.trim()
                                recoverError = when {
                                    email.isEmpty() -> "Digite seu e-mail."
                                    !AuthEmailRegex.matches(email) ->
                                        "Esse e-mail parece incompleto. Confira e tente de novo."
                                    else -> null
                                }
                                if (recoverError == null) {
                                    onRecoverPassword(email) { recoverSubmitted = true }
                                }
                            },
                            testTag = "recover_email_input"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LezonSecondaryButton(
                                text = "Cancelar",
                                onClick = { showRecoverDialog = false },
                                enabled = !isAuthLoading,
                                height = LezonDimens.CompactButtonHeight,
                                modifier = Modifier.weight(1f)
                            )
                            LezonPrimaryButton(
                                text = if (isAuthLoading) "Enviando..." else "Enviar código",
                                isLoading = isAuthLoading,
                                enabled = !isAuthLoading,
                                onClick = {
                                    val email = recoverEmail.trim()
                                    recoverError = when {
                                        email.isEmpty() -> "Digite seu e-mail."
                                        !AuthEmailRegex.matches(email) ->
                                            "Esse e-mail parece incompleto. Confira e tente de novo."
                                        else -> null
                                    }
                                    if (recoverError == null) {
                                        onRecoverPassword(email) { recoverSubmitted = true }
                                    }
                                },
                                height = LezonDimens.CompactButtonHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("recover_submit_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterStepHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = LezonMuted,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    error: String?,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    prefix: (@Composable () -> Unit)? = null,
    onImeAction: (() -> Unit)? = null
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LezonLime,
        unfocusedBorderColor = LezonLine,
        errorBorderColor = LezonDanger,
        focusedContainerColor = LezonBg,
        unfocusedContainerColor = LezonBg,
        errorContainerColor = LezonBg,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        errorTextColor = Color.White,
        focusedLabelColor = LezonLime,
        unfocusedLabelColor = LezonMuted,
        errorLabelColor = LezonDanger,
        cursorColor = LezonLime,
        errorCursorColor = LezonDanger
    )
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = LezonMuted) },
        prefix = prefix,
        singleLine = true,
        isError = error != null,
        supportingText = when {
            error != null -> {
                { Text(text = error, color = LezonDanger) }
            }
            helper != null -> {
                { Text(text = helper, color = LezonMuted) }
            }
            else -> null
        },
        enabled = enabled,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction?.invoke() },
            onDone = { onImeAction?.invoke() }
        ),
        colors = fieldColors,
        shape = RoundedCornerShape(13.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    )
}

/** dd/mm/aaaa a partir dos dígitos digitados, conforme a pessoa digita. */
private fun formatBirthDigits(digits: String): String {
    val clean = digits.filter { it.isDigit() }.take(8)
    return when {
        clean.length <= 2 -> clean
        clean.length <= 4 -> "${clean.substring(0, 2)}/${clean.substring(2)}"
        else -> "${clean.substring(0, 2)}/${clean.substring(2, 4)}/${clean.substring(4)}"
    }
}

private fun parseBirthDate(digits: String): LocalDate? {
    val clean = digits.filter { it.isDigit() }
    if (clean.length != 8) return null
    return try {
        LocalDate.of(
            clean.substring(4, 8).toInt(),
            clean.substring(2, 4).toInt(),
            clean.substring(0, 2).toInt()
        )
    } catch (_: Exception) {
        null
    }
}

private fun birthDateError(digits: String): String? {
    val clean = digits.filter { it.isDigit() }
    if (clean.length < 8) return "Digite sua data completa: dia, mês e ano."
    val birthDate = parseBirthDate(clean)
        ?: return "Essa data não existe. Confira o dia, o mês e o ano."
    val today = LocalDate.now()
    return when {
        birthDate.year < 1900 -> "Confira o ano de nascimento."
        birthDate.isAfter(today) -> "Essa data ainda não chegou. Confira o ano."
        birthDate.plusYears(13).isAfter(today) ->
            "Você precisa ter 13 anos ou mais para criar conta."
        else -> null
    }
}
