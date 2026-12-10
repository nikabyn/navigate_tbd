package com.example.railmap

import android.app.Application
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.example.railmap.ui.theme.RailmapTheme
import org.maplibre.compose.expressions.dsl.all
import org.maplibre.compose.expressions.dsl.and
import org.maplibre.compose.expressions.dsl.any
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.exponential
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.gte
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.neq
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.expressions.value.ProjectionType
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.BackgroundLayer
import org.maplibre.compose.layers.FillExtrusionLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MapRuntimeOptions
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.sources.getBaseSource
import org.maplibre.compose.sources.rememberVectorTileSource
import org.maplibre.compose.style.Projection
import org.maplibre.spatialk.geojson.BoundingBox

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
        DefaultMapRuntime.configure(MapRuntimeOptions(requestInterceptor = interceptor))
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            SystemBarStyle.auto(0xffffff, 0x000000),
            SystemBarStyle.auto(0xffffff, 0x000000)
        )
        setContent {
            RailmapTheme {
                RailmapApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun RailmapApp() {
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
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            MyMap(viewportInsets = innerPadding)
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home),
    FAVORITES("Favorites", Icons.Rounded.Favorite),
    PROFILE("Profile", Icons.Rounded.Person),
}

@Composable
fun MyMap(
    viewportInsets: PaddingValues = PaddingValues(0.dp),
) {
//    val styleJson = LocalResources.current.openRawResource(R.raw.base_colored).bufferedReader()
//        .use { it.readText() }

    val baseColor = Color(250, 250, 250)
    val waterColor = Color(191, 217, 242)
    val shallowOceanColor = Color(181, 210, 238, 255)
    val deepOceanColor = Color(62, 104, 180)
    val wetlandColor = Color(147, 201, 197, 255)
    val glacierColor = Color(255, 255, 255)
    val farmlandColor = Color(233, 242, 206)
    val rockColor = Color(206, 206, 206, 255)
    val forestColor = Color(156, 217, 180, 255)
    val grassColor = Color(209, 229, 195)
    val bushColor = Color(230, 238, 199)

    val mapState = rememberMapState(baseStyle = baseStyle()) {
        val versatilesShortbread = rememberVectorTileSource(
            listOf("https://tiles.versatiles.org/tiles/osm-vector/{z}/{x}/{y}"),
            TileSetOptions(
                minZoom = 0,
                maxZoom = 14,
                boundingBox = BoundingBox(-180.0, -90.0, 180.0, 90.0),
                attributionHtml = "<a href=\"https://www.openstreetmap.org/copyright\" target=\"_blank\">&copy; OpenStreetMap contributors</a>",
            ),
        )
        val versatilesBathymetry = rememberVectorTileSource(
            listOf("https://tiles.versatiles.org/tiles/bathymetry-vector/{z}/{x}/{y}"),
            TileSetOptions(
                minZoom = 0,
                maxZoom = 10,
                boundingBox = BoundingBox(-180.0, -81.2550323, 180.0, 85.0511288),
                attributionHtml = "Derived product from the <a href=\"https://www.gebco.net/data_and_products/historical_data_sets/#gebco_2021\">GEBCO 2021 Grid</a>, made with <a href=\"https://www.naturalearthdata.com/\">NaturalEarth</a> by <a href=\"https://opendem.info\">OpenDEM</a>",
            ),
        )
        val versatilesLandcover = rememberVectorTileSource(
            listOf("https://tiles.versatiles.org/tiles/landcover-vector/{z}/{x}/{y}"),
            TileSetOptions(
                minZoom = 0,
                maxZoom = 10,
                boundingBox = BoundingBox(-180.0, -85.051129, 180.0, 85.051129),
                attributionHtml = "<a href=\"https://www.openstreetmap.org/copyright\" target=\"_blank\">&copy; OpenStreetMap contributors</a> · <a href=\"https://esa-worldcover.org/en/data-access\">ESA WorldCover 2021</a> (<a href=\"http://creativecommons.org/licenses/by/4.0/\">CC BY 4.0</a>)",
            ),
        )

        BackgroundLayer(id = "background", color = const(baseColor))


        val landcoverOpacity = interpolate(
            linear(),
            zoom(),
            12 to const(1.0f),
            14 to const(0.25f),
        )
        for ([kind, color] in mapOf(
            "glacier" to glacierColor,
            "farmland" to farmlandColor,
            "bare_rock" to rockColor,
            "forest" to forestColor,
            "grassland" to grassColor,
            "heath" to bushColor,
            "scrub" to bushColor,
            "marsh" to wetlandColor,
            "swamp" to wetlandColor,
        )) {
            FillLayer(
                id = "landcover-$kind",
                source = versatilesLandcover,
                sourceLayer = "landcover",
                color = const(color),
                opacity = landcoverOpacity,
                filter = feature["kind"] eq const(kind),
            )
        }

        FillLayer(
            id = "landcover-water",
            source = versatilesLandcover,
            sourceLayer = "landcover",
            color = const(waterColor),
            opacity = interpolate(
                linear(),
                zoom(),
                10 to const(1.0f),
                12 to const(0f),
            ),
            filter = feature["kind"] eq const("water"),
        )

        FillLayer(
            id = "water-ocean",
            source = versatilesShortbread,
            sourceLayer = "ocean",
            color = const(waterColor),
        )

        FillLayer(
            id = "bathymetry",
            source = versatilesBathymetry,
            sourceLayer = "bathymetry",
            antialias = const(true),
            color = interpolate(
                linear(),
                feature["mindepth"].asNumber(),
                -25 to const(shallowOceanColor),
                -9500 to const(deepOceanColor),
            ),
        )

        LineLayer(
            id = "water-river",
            source = versatilesShortbread,
            sourceLayer = "water_lines",
            minZoom = 9f,
            filter = all(
                feature["kind"] eq const("river"),
                feature["tunnel"] neq const(true),
                feature["bridge"] neq const(true),
            ),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round),
            color = const(waterColor),
            width = interpolate(
                exponential(1.2f),
                zoom(),
                10 to const(0.8.dp),
                20 to const(6.dp),
            ),
            opacity = interpolate(
                exponential(1.2f),
                zoom(),
                9 to const(0),
                10 to const(1),
            ),
        )
        LineLayer(
            id = "water-canal",
            source = versatilesShortbread,
            sourceLayer = "water_lines",
            minZoom = 9f,
            filter = all(
                feature["kind"] eq const("canal"),
                feature["tunnel"] neq const(true),
                feature["bridge"] neq const(true),
            ),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round),
            color = const(waterColor),
            width = interpolate(
                exponential(1.3f),
                zoom(),
                13 to const(0.5.dp),
                20 to const(6.dp),
            ),
            opacity = interpolate(
                exponential(1.2f),
                zoom(),
                9 to const(0),
                10 to const(1),
            ),
        )
        LineLayer(
            id = "water-stream",
            source = versatilesShortbread,
            sourceLayer = "water_lines",
            minZoom = 14f,
            filter = all(
                any(
                    feature["kind"] eq const("stream"),
                    feature["kind"] eq const("ditch"),
                ),
                feature["tunnel"] neq const(true),
                feature["bridge"] neq const(true),
            ),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round),
            color = const(waterColor),
            width = interpolate(
                exponential(1.3f),
                zoom(),
                13 to const(0.5.dp),
                20 to const(6.dp),
            ),
            opacity = interpolate(
                exponential(1.2f),
                zoom(),
                14 to const(0),
                15 to const(1),
            ),
        )

        FillLayer(
            id = "water-area",
            source = versatilesShortbread,
            sourceLayer = "water_polygons",
            minZoom = 4f,
            filter = any(
                feature["kind"] eq const("water"),
                feature["kind"] eq const("river"),
                feature["kind"] eq const("reservoir"),
                feature["kind"] eq const("basin"),
                feature["kind"] eq const("dock"),
            ),
            color = const(waterColor),
            opacity = interpolate(
                exponential(1.2f),
                zoom(),
                4 to const(0),
                5 to const(1),
            ),
        )

//        {
//            "id": "water-dam-area",
//            "type": "fill",
//            "source": "versatiles-shortbread",
//            "source-layer": "dam_polygons",
//            "minzoom": 12,
//            "filter": ["==", ["get", "kind"], "dam"],
//            "paint": {
//            "fill-color": "rgb(248,244,240)",
//            "fill-opacity": ["interpolate", ["linear"], ["zoom"], 12, 0, 13, 1]
//        }
//        },

        Anchor.Below({ it.type == "symbol" }) {
            val railColors = interpolate(
                linear(),
                zoom(),
                3 to const(Color(0xFF5D5D5D)),
                24 to const(Color(0xFF888888)),
            )
            val railWidth = interpolate(
                linear(),
                zoom(),
                0 to const(0.1.dp),
                16 to const(2.dp),
                24 to const(20.dp),
            )
            val ormSpeedLow = VectorTileSource(
                id = "orm-speed-low",
                uri = "$ormUrlBase/speed_railway_line_low"
            )
            val ormLow = VectorTileSource(
                id = "orm-low",
                uri = "$ormUrlBase/standard_railway_line_low"
            )
            val ormHigh = VectorTileSource(
                id = "orm-high",
                uri = "$ormUrlBase/railway_line_high,railway_text_km"
            )
            LineLayer(
                maxZoom = 7.0f,
                id = "orm-low",
                source = ormSpeedLow,
                sourceLayer = "speed_railway_line_low",
                color = railColors,
                width = railWidth,
                filter = feature["state"] eq const("present") and
                        (feature["maxspeed"].asNumber(const(0)) gte interpolate(
                            linear(),
                            zoom(),
                            0 to const(160),
                            7 to const(0),
                        )),
            )
            LineLayer(
                minZoom = 7.0f,
                id = "orm-high",
                source = ormHigh,
                sourceLayer = "railway_line_high",
                color = railColors,
                width = railWidth,
            )
            getBaseSource<VectorTileSource>(id = "openmaptiles")?.let { tiles ->
                FillExtrusionLayer(
                    id = "3d-buildings",
                    source = tiles,
                    sourceLayer = "building",
                    minZoom = 14f,
                    color = const(Color.DarkGray),
                    height = feature["render_height"].asNumber(const(0f)),
                    base = feature["render_min_height"].asNumber(const(0f)),
                )
            }
        }
    }

    LaunchedEffect(mapState, mapState.style.loadState) {
        if (mapState.style.loadState == StyleLoadState.Ready) {
            mapState.style.projection.set(Projection(type = const(ProjectionType.Mercator)))
        }
    }

    @Composable
    fun ZoomLabel(modifier: Modifier = Modifier) {
        val mapState =
            checkNotNull(LocalMapState.current) { "ZoomLabel must be inside a map overlay" }
        Text("Zoom %.1f".format(mapState.cameraPosition.zoom), modifier)
    }

    MaplibreMap(
        state = mapState,
        viewportInsets = viewportInsets,
    ) {
        include(MapOverlay.Default)
        ZoomLabel(
            Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(8.dp)
        )
    }
}