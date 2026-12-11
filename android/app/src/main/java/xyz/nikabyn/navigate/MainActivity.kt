package xyz.nikabyn.navigate

import android.app.Application
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.material3.DisappearingCompassButton
import org.maplibre.compose.material3.ZoomButtons
import org.maplibre.compose.resource.MapRequestInterceptor
import xyz.nikabyn.navigate.ui.theme.UiTheme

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

                Log.d("MapRequests", "${req.url} to $rewritten")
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
            WindowCompat.getInsetsController(window, window.decorView)
                .isAppearanceLightStatusBars = true
            splashScreenView.remove()
        }

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false

        setContent {
            UiTheme {
                NavigateUi()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@PreviewScreenSizes
@Composable
fun NavigateUi() {
    val scope = rememberCoroutineScope()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    val bottomSheetScaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            confirmValueChange = { it != SheetValue.Hidden }
        )
    )

    val bottomSheetScrollState = rememberScrollState()
    var rememberDragDelta = rememberSaveable { 0f }
    val baseMapInsets by remember {
        derivedStateOf {
            when (bottomSheetScaffoldState.bottomSheetState.currentValue) {
                SheetValue.Expanded ->
                    PaddingValues(bottom = 400.dp)

                SheetValue.PartiallyExpanded ->
                    PaddingValues(bottom = 32.dp)

                else -> PaddingValues.Zero
            }
        }
    }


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
        BottomSheetScaffold(
            sheetSwipeEnabled = false,
            sheetDragHandle = {
                BottomSheetDefaults.DragHandle(
                    modifier = Modifier.draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            rememberDragDelta += delta
                        },
                        onDragStopped = { velocity ->
                            scope.launch {
                                if (velocity < 0) {
                                    bottomSheetScaffoldState.bottomSheetState.expand()
                                } else {
                                    bottomSheetScaffoldState.bottomSheetState.partialExpand()
                                }
                            }
                        }
                    )
                )
            },
            sheetContent = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .fillMaxHeight()
                        .verticalScroll(bottomSheetScrollState)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) { }

                    Spacer(Modifier.height(50.dp))

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) { }

                    Spacer(Modifier.height(50.dp))

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) { }
                }
            },
            scaffoldState = bottomSheetScaffoldState,
        ) {
            // Fix for flickering when resizing bottom sheet
            val showingBottomSheet = bottomSheetScaffoldState.bottomSheetState.isVisible
            BaseMap(
                modifier = Modifier.padding(bottom = if (showingBottomSheet) 1.dp else 0.dp),
                viewportInsets = baseMapInsets,
            ) {
                // TODO Add attribution back in

                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = 16.dp
                        )
                        .windowInsetsPadding(
                            WindowInsets.statusBars.only(WindowInsetsSides.Top)
                        )
                ) {
                    ZoomLabel(Modifier.align(Alignment.TopStart))
                    Column(
                        Modifier.align(Alignment.TopEnd),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ZoomButtons()
                        DisappearingCompassButton()
                    }
                }
            }
        }
    }
}

@Composable
fun BottomSheet() {
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Plan", Icons.Rounded.Map),
    FAVORITES("Journeys", Icons.Rounded.Route),
    PROFILE("Profile", Icons.Rounded.Person),
}