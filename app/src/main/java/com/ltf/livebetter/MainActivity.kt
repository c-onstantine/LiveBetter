package com.ltf.livebetter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.ltf.livebetter.data.AppState
import com.ltf.livebetter.data.Route
import com.ltf.livebetter.ui.AboutScreen
import com.ltf.livebetter.ui.BrowseScreen
import com.ltf.livebetter.ui.EntryDetailScreen
import com.ltf.livebetter.ui.GlossaryScreen
import com.ltf.livebetter.ui.HairLine
import com.ltf.livebetter.ui.HomeScreen
import com.ltf.livebetter.ui.LoadingScreen
import com.ltf.livebetter.ui.LocalApp
import com.ltf.livebetter.ui.LongformScreen
import com.ltf.livebetter.ui.MyListScreen
import com.ltf.livebetter.ui.NavGlyph
import com.ltf.livebetter.ui.OnboardingScreen
import com.ltf.livebetter.ui.ScenarioDetailScreen
import com.ltf.livebetter.ui.ScenariosScreen
import com.ltf.livebetter.ui.SectionDetailScreen
import com.ltf.livebetter.ui.SelfCheckResultScreen
import com.ltf.livebetter.ui.SelfCheckScreen
import com.ltf.livebetter.ui.SettingsScreen
import com.ltf.livebetter.ui.pressScale
import com.ltf.livebetter.ui.pw

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val app = remember { AppState(applicationContext) }
            LaunchedEffect(Unit) { app.load() }
            val dark = when (app.themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            com.ltf.livebetter.ui.theme.LiveBetterTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalApp provides app) {
                    AppRoot(app)
                }
            }
        }
    }
}

@Composable
private fun AppRoot(app: AppState) {
    val p = pw()
    if (!app.onboarded) {
        OnboardingScreen { app.finishOnboarding() }
        return
    }
    if (app.loading) {
        LoadingScreen()
        return
    }
    val err = app.loadError
    if (err != null) {
        Box(Modifier.fillMaxSize().background(p.paper), contentAlignment = Alignment.Center) {
            Text("内容加载失败：$err", color = p.seal, modifier = Modifier.padding(24.dp))
        }
        return
    }
    if (app.content == null) {
        LoadingScreen()
        return
    }

    BackHandler(enabled = app.stack.size > 1) { app.pop() }

    val route = app.current
    val tabRoute = route is Route.Home || route is Route.Scenarios || route is Route.Browse

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (p.isDark) p.paper else androidx.compose.ui.graphics.Color(0xFFE7F8F0),
                        p.paper,
                    ),
                    endY = 760f,
                )
            )
    ) {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            bottomBar = { if (tabRoute) BottomBar(app) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                ScreenFor(route)
            }
        }
    }
}

@Composable
private fun ScreenFor(route: Route) {
    // 每个页面一个 saveable key，返回时滚动位置和展开状态还在
    val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 22 }) togetherWith fadeOut(tween(140))
        },
        label = "page",
    ) { r ->
        holder.SaveableStateProvider(routeKey(r)) { ScreenBody(r) }
    }
}

private fun routeKey(route: Route): String = when (route) {
    is Route.Home -> "home"
    is Route.Scenarios -> "scenarios"
    is Route.Browse -> "browse"
    is Route.MyList -> "list"
    is Route.Settings -> "settings"
    is Route.About -> "about"
    is Route.Glossary -> "glossary"
    is Route.SelfCheck -> "check"
    is Route.SelfCheckResult -> "result"
    is Route.EntryDetail -> "entry-${route.id}"
    is Route.SectionDetail -> "sec-${route.n}"
    is Route.ScenarioDetail -> "sc-${route.id}"
    is Route.LongformDetail -> "lf-${route.id}"
}

@Composable
private fun ScreenBody(r: Route) {
    when (r) {
        is Route.Home -> HomeScreen()
        is Route.Scenarios -> ScenariosScreen()
        is Route.Browse -> BrowseScreen()
        is Route.MyList -> MyListScreen()
        is Route.Settings -> SettingsScreen()
        is Route.About -> AboutScreen()
        is Route.Glossary -> GlossaryScreen()
        is Route.SelfCheck -> SelfCheckScreen()
        is Route.SelfCheckResult -> SelfCheckResultScreen()
        is Route.EntryDetail -> EntryDetailScreen(r.id, r.from)
        is Route.SectionDetail -> SectionDetailScreen(r.n)
        is Route.ScenarioDetail -> ScenarioDetailScreen(r.id)
        is Route.LongformDetail -> LongformScreen(r.id)
    }
}

@Composable
private fun BottomBar(app: AppState) {
    val p = pw()
    val route = app.current
    val tabs = listOf(
        Triple("首页", "home", Route.Home),
        Triple("遇事", "compass", Route.Scenarios),
        Triple("检索", "search", Route.Browse),
    )
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = if (p.isDark) 0.dp else 14.dp,
                    shape = shape,
                    ambientColor = p.seal.copy(alpha = 0.10f),
                    spotColor = p.seal.copy(alpha = 0.14f),
                )
                .clip(shape)
                .background(p.surface)
                .border(1.dp, p.line.copy(alpha = if (p.isDark) 0.9f else 0.55f), shape)
        ) {
            tabs.forEach { (label, icon, target) ->
                val selected = route::class == target::class
                val interaction = remember { MutableInteractionSource() }
                val tint by animateColorAsState(
                    targetValue = if (selected) p.seal else p.muted,
                    animationSpec = tween(220),
                    label = "tab-tint",
                )
                val pill by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                    label = "tab-pill",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(interactionSource = interaction, indication = null) {
                            if (!selected) app.switchTab(target)
                        }
                        .pressScale(interaction, 0.9f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(width = 52.dp, height = 28.dp)
                            .graphicsLayer {
                                scaleX = 0.88f + 0.12f * pill
                                scaleY = 0.88f + 0.12f * pill
                            }
                            .clip(RoundedCornerShape(50))
                            .background(p.sealSoft.copy(alpha = 0.95f * pill)),
                        contentAlignment = Alignment.Center,
                    ) {
                        NavGlyph(icon, tint, 20.dp)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = tint,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}