package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.signInWithTeacherId
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var teacherId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contentVisible = true
    }

    val submitLogin: () -> Unit = {
        if (!isLoading) {
            focusManager.clearFocus()
            isLoading = true
            errorMessage = null
            scope.launch {
                val result = signInWithTeacherId(teacherId, password)
                isLoading = false
                result.onFailure { error ->
                    errorMessage = error.message ?: "Unable to sign in. Please check your credentials."
                }
            }
        }
    }

    // Harmonious Light Mode Palette: Light Blue, Soft Mint-Green, Light Silver & Champagne Gold
    val canvasBackground = Color(0xFFF6F9FC)
    val heroLightBlue = Color(0xFFCAE6F8)
    val heroSoftMint = Color(0xFFCBEEDF)
    val heroLightSilver = Color(0xFFE7EDF3)
    val champagneGold = Color(0xFFD9A641)
    val softChampagneGlow = Color(0xFFF8E7BF)

    val headingInk = Color(0xFF0F2B46)
    val subtleInk = Color(0xFF4B6176)
    val silverBorder = Color(0xFFD3DEE9)

    val focusEmerald = Color(0xFF1F9D7A)
    val focusGoldAccent = Color(0xFFCFA043)

    val idInteractionSource = remember { MutableInteractionSource() }
    val idFocused by idInteractionSource.collectIsFocusedAsState()
    val idIconTint by animateColorAsState(
        targetValue = if (idFocused) focusEmerald else subtleInk,
        animationSpec = tween(durationMillis = 220),
        label = "idIconTint",
    )
    val idFocusRingAlpha by animateFloatAsState(
        targetValue = if (idFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "idFocusRingAlpha",
    )

    val passwordInteractionSource = remember { MutableInteractionSource() }
    val passwordFocused by passwordInteractionSource.collectIsFocusedAsState()
    val passwordIconTint by animateColorAsState(
        targetValue = if (passwordFocused) focusEmerald else subtleInk,
        animationSpec = tween(durationMillis = 220),
        label = "passwordIconTint",
    )
    val passwordFocusRingAlpha by animateFloatAsState(
        targetValue = if (passwordFocused) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "passwordFocusRingAlpha",
    )

    val buttonInteractionSource = remember { MutableInteractionSource() }
    val buttonPressed by buttonInteractionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (buttonPressed && !isLoading) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "signInButtonScale",
    )
    val goldenSheenAlpha by animateFloatAsState(
        targetValue = if (buttonPressed && !isLoading) 0.24f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "goldenSheenAlpha",
    )

    val inputShape = RoundedCornerShape(16.dp)
    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color(0xFFF3FAF7),
        unfocusedContainerColor = Color(0xFFF2F6FA),
        disabledContainerColor = Color(0xFFEDF2F7),
        focusedBorderColor = focusEmerald,
        unfocusedBorderColor = silverBorder,
        disabledBorderColor = Color(0xFFE0E8F0),
        focusedLabelColor = Color(0xFF157A5E),
        unfocusedLabelColor = subtleInk,
        focusedTextColor = headingInk,
        unfocusedTextColor = headingInk,
        focusedPlaceholderColor = Color(0xFF7B8FA3),
        unfocusedPlaceholderColor = Color(0xFF7B8FA3),
        cursorColor = focusEmerald,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBackground)
            .imePadding(),
    ) {
        // Soothing Light Mode Hero Backdrop (Light Blue -> Soft Mint Green -> Light Silver + Champagne highlights)
        AuthHeroBackdrop(
            lightBlue = heroLightBlue,
            softMint = heroSoftMint,
            lightSilver = heroLightSilver,
            champagneGlow = softChampagneGlow,
            champagneGold = champagneGold,
            backgroundColor = canvasBackground,
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .align(Alignment.TopCenter),
        )

        // Subtle ambient light-green / light-blue / champagne orbs behind the lower canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7DD3FC).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.88f),
                    radius = size.width * 0.56f,
                ),
                radius = size.width * 0.56f,
                center = Offset(size.width * 0.08f, size.height * 0.88f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6EE7B7).copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.80f),
                    radius = size.width * 0.52f,
                ),
                radius = size.width * 0.52f,
                center = Offset(size.width * 0.92f, size.height * 0.80f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(softChampagneGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.52f, size.height * 0.96f),
                    radius = size.width * 0.45f,
                ),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.52f, size.height * 0.96f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Hero Branding Column (Full-scale Logo without white circle + Title + Academic Portal pill)
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(380)) + slideInVertically(tween(380)) { -it / 6 },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Enlarged circular-cropped school logo directly on the hero (NO white circle/border/padding)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(138.dp),
                    ) {
                        // Subtle soft outer glow so the seal edges lift cleanly off the hero
                        Box(
                            modifier = Modifier
                                .size(138.dp)
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            softChampagneGlow.copy(alpha = 0.48f),
                                            Color.White.copy(alpha = 0.30f),
                                            Color.Transparent,
                                        )
                                    ),
                                    shape = CircleShape,
                                )
                        )
                        Image(
                            painter = painterResource(R.drawable.ic_school_crest),
                            contentDescription = stringResource(R.string.desc_school_crest),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(124.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0xFF1E3A5F).copy(alpha = 0.24f),
                                    spotColor = Color(0xFF1E3A5F).copy(alpha = 0.28f),
                                )
                                .clip(CircleShape)
                                .graphicsLayer {
                                    // Crops out the tiny built-in white margin inside ic_school_crest.jpg so the seal fills edge-to-edge
                                    scaleX = 1.09f
                                    scaleY = 1.09f
                                }
                                .testTag("login_school_logo"),
                        )
                    }

                    // Crisp high-contrast school title & refined silver/gold ACADEMIC PORTAL pill
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.widthIn(max = 360.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.school_full_name),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                lineHeight = 29.sp,
                                letterSpacing = (-0.3).sp,
                            ),
                            color = headingInk,
                            textAlign = TextAlign.Center,
                        )

                        // Soft translucent light-silver/white pill with delicate golden border & dot
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, champagneGold.copy(alpha = 0.58f)),
                            shadowElevation = 2.dp,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(champagneGold, CircleShape)
                                )
                                Text(
                                    text = stringResource(R.string.school_tagline).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        letterSpacing = 1.7.sp,
                                    ),
                                    color = Color(0xFF1A4358),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Crisp White Elevated Login Card with subtle light-silver tint border & soft layered shadow
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(tween(420, delayMillis = 80)) + slideInVertically(tween(420, delayMillis = 80)) { it / 8 },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 430.dp),
                ) {
                    // Soft silver-mint layered shadow deck beneath the card
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = 10.dp)
                            .graphicsLayer { translationY = 8.dp.toPx() }
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF7DD3FC).copy(alpha = 0.14f),
                                        Color(0xFF6EE7B7).copy(alpha = 0.12f),
                                    )
                                ),
                                shape = RoundedCornerShape(28.dp),
                            )
                    )

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, silverBorder.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(28.dp),
                                ambientColor = Color(0xFF64748B).copy(alpha = 0.16f),
                                spotColor = Color(0xFF0F766E).copy(alpha = 0.14f),
                            ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Sign in",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                    color = headingInk,
                                )
                                Text(
                                    text = "Enter your school credentials to continue",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = subtleInk,
                                )
                            }

                            // User ID field with smooth emerald-gold focus accent
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (idFocusRingAlpha > 0.01f) {
                                            Modifier.border(
                                                width = 1.dp,
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        focusEmerald.copy(alpha = 0.35f * idFocusRingAlpha),
                                                        focusGoldAccent.copy(alpha = 0.45f * idFocusRingAlpha),
                                                    )
                                                ),
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(if (idFocusRingAlpha > 0.01f) 2.dp else 0.dp),
                            ) {
                                OutlinedTextField(
                                    value = teacherId,
                                    onValueChange = { input ->
                                        teacherId = input.replace(" ", "")
                                        errorMessage = null
                                    },
                                    label = { Text("User ID") },
                                    placeholder = { Text("Enter your User ID") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Badge,
                                            contentDescription = null,
                                            tint = idIconTint,
                                        )
                                    },
                                    shape = inputShape,
                                    colors = inputColors,
                                    interactionSource = idInteractionSource,
                                    singleLine = true,
                                    enabled = !isLoading,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.None,
                                        keyboardType = KeyboardType.Email,
                                        autoCorrectEnabled = false,
                                        imeAction = ImeAction.Next,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("teacher_id_input"),
                                )
                            }

                            // Password field with smooth emerald-gold focus accent
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (passwordFocusRingAlpha > 0.01f) {
                                            Modifier.border(
                                                width = 1.dp,
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        focusEmerald.copy(alpha = 0.35f * passwordFocusRingAlpha),
                                                        focusGoldAccent.copy(alpha = 0.45f * passwordFocusRingAlpha),
                                                    )
                                                ),
                                                shape = RoundedCornerShape(18.dp),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(if (passwordFocusRingAlpha > 0.01f) 2.dp else 0.dp),
                            ) {
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        errorMessage = null
                                    },
                                    label = { Text("Password") },
                                    placeholder = { Text("Enter your password") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = passwordIconTint,
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible },
                                            modifier = Modifier.testTag("toggle_password_visibility"),
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                                tint = subtleInk,
                                            )
                                        }
                                    },
                                    shape = inputShape,
                                    colors = inputColors,
                                    interactionSource = passwordInteractionSource,
                                    singleLine = true,
                                    enabled = !isLoading,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitLogin() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("password_input"),
                                )
                            }

                            AnimatedVisibility(
                                visible = errorMessage != null,
                                enter = fadeIn(tween(200)),
                                exit = fadeOut(tween(150)),
                            ) {
                                errorMessage?.let { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.22f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(12.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier
                                                    .padding(top = 1.dp)
                                                    .size(18.dp),
                                            )
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Refined Light-Blue to Soft Emerald/Teal-Green gradient button with golden press sheen
                            val buttonShape = RoundedCornerShape(16.dp)
                            val buttonLightBlue = Color(0xFF2B82C9)
                            val buttonTeal = Color(0xFF1E9B7D)
                            val buttonEmerald = Color(0xFF2AB390)
                            val buttonBrush = if (!isLoading) {
                                Brush.horizontalGradient(
                                    colors = listOf(buttonLightBlue, buttonTeal, buttonEmerald),
                                )
                            } else {
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        buttonLightBlue.copy(alpha = 0.72f),
                                        buttonTeal.copy(alpha = 0.72f),
                                        buttonEmerald.copy(alpha = 0.72f),
                                    ),
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .graphicsLayer {
                                        scaleX = buttonScale
                                        scaleY = buttonScale
                                    }
                                    .shadow(
                                        elevation = if (isLoading) 4.dp else 10.dp,
                                        shape = buttonShape,
                                        ambientColor = buttonLightBlue.copy(alpha = 0.38f),
                                        spotColor = buttonEmerald.copy(alpha = 0.38f),
                                    )
                                    .clip(buttonShape)
                                    .background(buttonBrush)
                                    .clickable(
                                        interactionSource = buttonInteractionSource,
                                        indication = ripple(color = softChampagneGlow),
                                        enabled = !isLoading,
                                        role = Role.Button,
                                        onClick = submitLogin,
                                    )
                                    .testTag("sign_in_button"),
                            ) {
                                // Subtle golden press sheen overlay
                                if (goldenSheenAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        softChampagneGlow.copy(alpha = goldenSheenAlpha),
                                                        Color.Transparent,
                                                    )
                                                )
                                            )
                                    )
                                }

                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "Sign in",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.25.sp,
                                            ),
                                            color = Color.White,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = softChampagneGlow,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))
            Spacer(modifier = Modifier.height(24.dp))

            // Clean subtle footer note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = champagneGold.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Accounts are issued by the school administration.\nPublic sign-up is disabled.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    ),
                    color = subtleInk.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AuthHeroBackdrop(
    lightBlue: Color,
    softMint: Color,
    lightSilver: Color,
    champagneGlow: Color,
    champagneGold: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Ultra-soothing Light Mode gradient: Light Blue -> Soft Mint Green -> Light Silver
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(lightBlue, softMint, lightSilver),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.92f),
            )
        )

        // Subtle champagne/golden sunlit radial highlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(champagneGlow.copy(alpha = 0.62f), Color.Transparent),
                center = Offset(w * 0.85f, h * 0.14f),
                radius = w * 0.52f,
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.85f, h * 0.14f),
        )

        // Soft pearl-silver highlight behind the school emblem area
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.30f),
                radius = w * 0.42f,
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.5f, h * 0.30f),
        )

        // Delicate decorative glassmorphic circles & thin gold/white ring accents
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = w * 0.32f,
            center = Offset(w * 0.04f, h * 0.20f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = w * 0.32f,
            center = Offset(w * 0.04f, h * 0.20f),
            style = Stroke(width = 1.2.dp.toPx()),
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = w * 0.23f,
            center = Offset(w * 0.92f, h * 0.42f),
        )
        drawCircle(
            color = champagneGold.copy(alpha = 0.26f),
            radius = w * 0.16f,
            center = Offset(w * 0.82f, h * 0.18f),
            style = Stroke(width = 1.2.dp.toPx()),
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.30f),
            radius = w * 0.09f,
            center = Offset(w * 0.16f, h * 0.56f),
        )

        // Rear translucent soft champagne-white wave crest
        val rearWave = Path().apply {
            moveTo(0f, h * 0.77f)
            cubicTo(
                w * 0.28f, h * 0.66f,
                w * 0.68f, h * 0.92f,
                w, h * 0.75f,
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = rearWave,
            color = Color.White.copy(alpha = 0.52f),
        )

        // Subtle golden hairline along the wave peak
        val goldCrest = Path().apply {
            moveTo(0f, h * 0.77f)
            cubicTo(
                w * 0.28f, h * 0.66f,
                w * 0.68f, h * 0.92f,
                w, h * 0.75f,
            )
        }
        drawPath(
            path = goldCrest,
            color = champagneGold.copy(alpha = 0.28f),
            style = Stroke(width = 1.2.dp.toPx()),
        )

        // Foreground smooth curved wave blending seamlessly into the Light Mode canvas
        val frontWave = Path().apply {
            moveTo(0f, h * 0.83f)
            cubicTo(
                w * 0.32f, h * 0.96f,
                w * 0.68f, h * 0.73f,
                w, h * 0.84f,
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontWave,
            color = backgroundColor,
        )
    }
}
