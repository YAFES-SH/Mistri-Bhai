package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.ui.components.GoogleSignInActionButton
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MistriBhaiWordmark
import com.example.ui.components.OnboardingProgressDots
import kotlinx.coroutines.launch

enum class OnboardingStep {
    WELCOME,
    LANGUAGE,
    AUTH_OR_DEMO
}

/**
 * Light-only 3-step onboarding flow for new users:
 * 1. Welcome hero screen
 * 2. Choose language (Bangla / English) with live switching
 * 3. Sign in with Google OR Explore Demo
 */
@Composable
fun AuthWelcomeScreen(
    language: AppLanguage,
    startAtAuthStep: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleLanguage: () -> Unit,
    onOnboardingCompleted: () -> Unit,
    onExploreDemo: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    var step by remember(startAtAuthStep) {
        mutableStateOf(if (startAtAuthStep) OnboardingStep.AUTH_OR_DEMO else OnboardingStep.WELCOME)
    }

    val s = stringsFor(language)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    BackHandler(enabled = step != OnboardingStep.WELCOME) {
        step = when (step) {
            OnboardingStep.AUTH_OR_DEMO -> OnboardingStep.LANGUAGE
            OnboardingStep.LANGUAGE -> OnboardingStep.WELCOME
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar: Back arrow (steps 2-3) + compact Language pill on step 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step != OnboardingStep.WELCOME) {
                        IconButton(
                            onClick = {
                                step = if (step == OnboardingStep.AUTH_OR_DEMO) {
                                    OnboardingStep.LANGUAGE
                                } else {
                                    OnboardingStep.WELCOME
                                }
                            },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = s.backBtn
                            )
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }

                    OnboardingProgressDots(
                        totalSteps = 3,
                        currentStep = step.ordinal
                    )

                    if (step == OnboardingStep.AUTH_OR_DEMO) {
                        LanguageTogglePill(language = language, onToggle = onToggleLanguage)
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }

                // Animated Step Content
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            if (targetState.ordinal >= initialState.ordinal) {
                                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { -it / 3 } + fadeOut())
                            } else {
                                (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { it / 3 } + fadeOut())
                            }
                        },
                        label = "onboarding_step_content"
                    ) { activeStep ->
                        when (activeStep) {
                            OnboardingStep.WELCOME -> WelcomeStepBody(
                                language = language,
                                onNext = { step = OnboardingStep.LANGUAGE }
                            )

                            OnboardingStep.LANGUAGE -> LanguageStepBody(
                                selectedLanguage = language,
                                onSelectLanguage = onSelectLanguage,
                                onContinue = { step = OnboardingStep.AUTH_OR_DEMO }
                            )

                            OnboardingStep.AUTH_OR_DEMO -> AuthOrDemoStepBody(
                                language = language,
                                onAuthSuccess = {
                                    onOnboardingCompleted()
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onExploreDemo = {
                                    onOnboardingCompleted()
                                    onExploreDemo()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeStepBody(
    language: AppLanguage,
    onNext: () -> Unit
) {
    val s = stringsFor(language)
    val context = LocalContext.current
    val welcomeImageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_mistri_welcome)
            .crossfade(false)
            .build()
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mistri_welcome)
    } else null

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                AsyncImage(
                    model = welcomeImageRequest,
                    contentDescription = s.appTitle,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(30.dp))
                )
            }

            Spacer(Modifier.height(24.dp))

            MistriBhaiWordmark(
                language = language,
                fontSize = 30.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = s.onboardingWelcomeSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        Button(
            onClick = onNext,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .height(56.dp)
                .testTag("onboarding_get_started_button")
        ) {
            Text(s.getStartedBtn, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun LanguageStepBody(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onContinue: () -> Unit
) {
    val s = stringsFor(selectedLanguage)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = s.chooseLangTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = s.chooseLangSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(28.dp))

            LanguageChoiceCard(
                badge = "বাং",
                title = "বাংলা",
                subtitle = "বাংলাদেশে ব্যবহারের জন্য সহজ ভাষা",
                selected = selectedLanguage == AppLanguage.BN,
                onClick = { onSelectLanguage(AppLanguage.BN) },
                modifier = Modifier.testTag("choose_lang_bn")
            )

            Spacer(Modifier.height(14.dp))

            LanguageChoiceCard(
                badge = "EN",
                title = "English",
                subtitle = "Clean English interface",
                selected = selectedLanguage == AppLanguage.EN,
                onClick = { onSelectLanguage(AppLanguage.EN) },
                modifier = Modifier.testTag("choose_lang_en")
            )
        }

        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .height(56.dp)
                .testTag("onboarding_continue_language_button")
        ) {
            Text(s.continueBtn, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    badge: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.2.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthOrDemoStepBody(
    language: AppLanguage,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onExploreDemo: () -> Unit
) {
    val s = stringsFor(language)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = s.onboardingAuthTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = s.onboardingAuthSubtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GoogleSignInActionButton(
                text = s.signInBtn,
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = onExploreDemo,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("explore_demo_button")
            ) {
                Icon(
                    Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = s.exploreDemoBtn,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
