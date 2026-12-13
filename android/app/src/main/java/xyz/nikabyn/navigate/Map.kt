package xyz.nikabyn.navigate

import android.util.Log
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.maplibre.compose.camera.CameraPosition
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
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.interaction.MomentumPlanner
import org.maplibre.compose.layers.Anchor
import org.maplibre.compose.layers.BackgroundLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.CameraConstraints
import org.maplibre.compose.map.LocalMapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.MapOverlayScope
import org.maplibre.compose.overlay.include
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.sources.rememberVectorTileSource
import org.maplibre.compose.util.DpPadding
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position


@Immutable
data class MapColorScheme(
    val baseColor: Color,
    val waterColor: Color,
    val shallowOceanColor: Color,
    val deepOceanColor: Color,
    val glacierColor: Color,
    val farmlandColor: Color,
    val rockColor: Color,
    val forestColor: Color,
    val grassColor: Color,
    val bushColor: Color,
    val wetlandColor: Color,
) {
    companion object ColorSchemes {
        val light = MapColorScheme(
            baseColor = Color(250, 250, 250),
            waterColor = Color(123, 148, 184, 255),
            shallowOceanColor = Color(116, 142, 179, 255),
            deepOceanColor = Color(62, 104, 180),
            wetlandColor = Color(147, 201, 197),
            glacierColor = Color(255, 255, 255),
            farmlandColor = Color(233, 242, 206),
            rockColor = Color(206, 206, 206),
            forestColor = Color(156, 217, 180),
            grassColor = Color(209, 229, 195),
            bushColor = Color(230, 238, 199),
        )

        val dark = MapColorScheme(
            baseColor = Color(38, 53, 64, 255),
            waterColor = Color(10, 27, 41, 255),
            shallowOceanColor = Color(8, 24, 38, 255),
            deepOceanColor = Color(1, 6, 10, 255),
            wetlandColor = Color(16, 34, 46, 255),
            glacierColor = Color(133, 149, 157, 255),
            farmlandColor = Color(68, 70, 66, 0),
            rockColor = Color(31, 45, 54, 255),
            forestColor = Color(43, 82, 82, 255),
            grassColor = Color(99, 108, 92, 0),
            bushColor = Color(101, 105, 88, 0),
        )
    }
}


@Composable
fun BaseMap(
    modifier: Modifier = Modifier,
    viewportInsets: DpPadding = DpPadding(),
    overlay: @Composable @UiComposable MapOverlayScope.() -> Unit = { include(MapOverlay.Default) }
) {
    val colorScheme = if (isSystemInDarkTheme()) MapColorScheme.dark else MapColorScheme.light
    val mapState = rememberMapState(
        baseStyle = baseStyle(),
        initialCameraPosition = CameraPosition(
            center = Position(10.447683, 51.163375),
            zoom = 4.5,
        )
    ) {
        EnvironmentLayers(colorScheme)

        Anchor.Below({ it.type == "symbol" }) {
            RailwayLayers(colorScheme)
        }
    }

    LaunchedEffect(viewportInsets) {
        val pos = mapState.cameraPosition
        mapState.setCameraPosition(
            CameraPosition(
                pos.center,
                pos.zoom,
                pos.bearing,
                pos.pitch,
                viewportInsets
            )
        )
    }

    LaunchedEffect(mapState) {
        snapshotFlow { mapState.isCameraMoving }
            .collect { moving ->
                Log.d("MapDebug", "Camera moving: $moving")
            }
    }

    MaplibreMap(
        modifier = modifier.pointerInput(mapState) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                mapState.stopCameraMovement()
            }
        },
        state = mapState,
        overlay = overlay,
        cameraConstraints = CameraConstraints {
            minZoom = 1.0
        },
        interactions = MapInteractions {
            camera {
                pan {
                    momentum {
                        ease(MomentumPlanner.AndroidFling) {
                            // TODO
                        }
                    }
                }
            }
        }
    )
}

@MaplibreComposable
@Composable
fun RailwayLayers(colorScheme: MapColorScheme) {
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
}

@MaplibreComposable
@Composable
fun BuildingsLayers(colorScheme: MapColorScheme) {
//            getBaseSource<VectorTileSource>(id = "openmaptiles")?.let { tiles ->
//                FillExtrusionLayer(
//                    id = "3d-buildings",
//                    source = tiles,
//                    sourceLayer = "building",
//                    minZoom = 14f,
//                    color = const(Color.DarkGray),
//                    height = feature["render_height"].asNumber(const(0f)),
//                    base = feature["render_min_height"].asNumber(const(0f)),
//                )
//            }
}

@MaplibreComposable
@Composable
fun EnvironmentLayers(colorScheme: MapColorScheme) {
    val versatilesShortbread = rememberVectorTileSource(
        listOf("https://tiles.versatiles.org/tiles/osm-vector/{z}/{x}/{y}"),
        TileSetOptions {
            minZoom = 0
            maxZoom = 14
            boundingBox = BoundingBox(-180.0, -90.0, 180.0, 90.0)
            attributionHtml =
                "<a href=\"https://www.openstreetmap.org/copyright\" target=\"_blank\">&copy; OpenStreetMap contributors</a>"
        },
    )
    val versatilesBathymetry = rememberVectorTileSource(
        listOf("https://tiles.versatiles.org/tiles/bathymetry-vector/{z}/{x}/{y}"),
        TileSetOptions {
            minZoom = 0
            maxZoom = 10
            boundingBox = BoundingBox(-180.0, -81.2550323, 180.0, 85.0511288)
            attributionHtml =
                "Derived product from the <a href=\"https://www.gebco.net/data_and_products/historical_data_sets/#gebco_2021\">GEBCO 2021 Grid</a>, made with <a href=\"https://www.naturalearthdata.com/\">NaturalEarth</a> by <a href=\"https://opendem.info\">OpenDEM</a>"
        },
    )
    val versatilesLandcover = rememberVectorTileSource(
        listOf("https://tiles.versatiles.org/tiles/landcover-vector/{z}/{x}/{y}"),
        TileSetOptions {
            minZoom = 0
            maxZoom = 10
            boundingBox = BoundingBox(-180.0, -85.051129, 180.0, 85.051129)
            attributionHtml =
                "<a href=\"https://www.openstreetmap.org/copyright\" target=\"_blank\">&copy; OpenStreetMap contributors</a> · <a href=\"https://esa-worldcover.org/en/data-access\">ESA WorldCover 2021</a> (<a href=\"http://creativecommons.org/licenses/by/4.0/\">CC BY 4.0</a>)"
        },
    )

    BackgroundLayer(id = "background", color = const(colorScheme.baseColor))


    val landcoverOpacity = interpolate(
        linear(),
        zoom(),
        12 to const(1.0f),
        14 to const(0.25f),
    )
    for ([kind, color] in mapOf(
        "glacier" to colorScheme.glacierColor,
        "farmland" to colorScheme.farmlandColor,
        "bare_rock" to colorScheme.rockColor,
        "forest" to colorScheme.forestColor,
        "grassland" to colorScheme.grassColor,
        "heath" to colorScheme.bushColor,
        "scrub" to colorScheme.bushColor,
        "marsh" to colorScheme.wetlandColor,
        "swamp" to colorScheme.wetlandColor,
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
        color = const(colorScheme.waterColor),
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
        color = const(colorScheme.waterColor),
    )

    FillLayer(
        id = "bathymetry",
        source = versatilesBathymetry,
        sourceLayer = "bathymetry",
        antialias = const(true),
        color = interpolate(
            linear(),
            feature["mindepth"].asNumber(),
            -25 to const(colorScheme.shallowOceanColor),
            -9500 to const(colorScheme.deepOceanColor),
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
        color = const(colorScheme.waterColor),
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
        color = const(colorScheme.waterColor),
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
        color = const(colorScheme.waterColor),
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
        color = const(colorScheme.waterColor),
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
}

@Composable
fun ZoomLabel(modifier: Modifier = Modifier) {
    val mapState =
        checkNotNull(LocalMapState.current) { "ZoomLabel must be inside a map overlay" }
    Text("Zoom %.1f".format(mapState.cameraPosition.zoom), modifier = modifier)
}
