package xyz.nikabyn.navigate

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.material3.DisappearingCompassButton
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.util.DpPadding
import xyz.nikabyn.navigate.map.BaseMap
import xyz.nikabyn.navigate.map.ZoomLabel
import xyz.nikabyn.navigate.ui.theme.AppTheme

const val ormUrlBase = "http://10.42.0.154:8000"

class App : Application() {
    override fun onCreate() {
        super.onCreate()

        val interceptor = MapRequestInterceptor(
            rewriteUrl = { req ->
                val rewritten = if (req.url.startsWith("http://localhost")) {
                    req.url.replace("localhost", "10.42.0.154")
                } else {
                    req.url
                }

                // Log.d("MapRequests", "${req.url} to $rewritten")
                rewritten
            },
            headers = { req ->
                val headers = mutableMapOf(
                    "Referer" to "nobody01",
//                    "Cache-Control" to "no-cache",
                )
                if (req.url.contains("railway_line_high,railway_text_km|standard_railway_line_low".toRegex()))
                    headers["Accept"] = "application/x-protobuf"
                headers
            }
        )
        DefaultMapRuntime.configure {
            requestInterceptor = interceptor
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setOnExitAnimationListener { splashScreenView ->
// TODO set based on map theme
//            WindowCompat.getInsetsController(window, window.decorView)
//                .isAppearanceLightStatusBars = true
            splashScreenView.remove()
        }

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        setContent {
            AppTheme {
                NavigateUi()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun NavigateUi() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            it.icon,
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        },
        layoutType = NavigationSuiteType.ShortNavigationBarCompact,
    ) {
        Box(Modifier.fillMaxSize()) {
            val topInset = WindowInsets
                .systemBars
                .only(WindowInsetsSides.Top)
                .asPaddingValues()
                .calculateTopPadding()
            var bottomInset by remember { mutableStateOf(0.dp) }

            val dragHandleContent: @Composable BoxScope.() -> Unit = {
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val style = MaterialTheme.typography.titleMedium
                    Text(
                        "RE50",
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.onSurface,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp),
                        fontWeight = FontWeight.Bold,
                        style = style,
                    )
                    Text(
                        "Transfer in 1h 24min in Dresden Neustadt",
                        fontWeight = FontWeight.Bold,
                        style = style,
                    )
                }
            }

            BottomSheet(
                Modifier
                    .zIndex(1f)
                    .fillMaxSize(),
                topInset = topInset,
                onStateChanged = { [_, height] -> bottomInset = height },
                dragHandleContent = dragHandleContent,
            ) {
                val scrollState = rememberScrollState()

                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (i in 0..5) {
                        Card(
                            Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            colors = CardDefaults.cardColors()
                        ) {}
                    }
                }
            }

            BaseMap(
                modifier = Modifier
                    .zIndex(0f)
                    .fillMaxSize(),
                viewportInsets = DpPadding(top = topInset, bottom = bottomInset),
            ) {
                // TODO Add attribution back in
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = topInset + 16.dp
                        )
                ) {
                    ZoomLabel(Modifier.align(Alignment.TopStart))
                    DisappearingCompassButton(Modifier.align(Alignment.TopEnd))
                }
            }
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Plan", Icons.Rounded.Map),
    FAVORITES("Journeys", Icons.Rounded.Route),
    PROFILE("Profile", Icons.Rounded.Person),
}