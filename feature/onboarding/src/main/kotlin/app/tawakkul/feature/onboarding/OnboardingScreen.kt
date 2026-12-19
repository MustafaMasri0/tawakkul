package app.tawakkul.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.tawakkul.core.designsystem.component.PlaceholderScreen
import app.tawakkul.core.navigation.OnboardingRoute

fun EntryProviderScope<NavKey>.onboardingEntry(onBack: () -> Unit) {
    entry<OnboardingRoute> {
        OnboardingScreen(onBack = onBack)
    }
}

@Composable
internal fun OnboardingScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = stringResource(R.string.onboarding_onboarding_title),
        onBack = onBack,
        modifier = modifier,
    )
}
