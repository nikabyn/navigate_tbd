package xyz.nikabyn.navigate

import android.util.Log
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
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
import org.maplibre.compose.expressions.dsl.not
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
import xyz.nikabyn.navigate.ui.theme.MapColors

@Composable
fun BaseMap(
    modifier: Modifier = Modifier,
    viewportInsets: DpPadding = DpPadding(),
    overlay: @Composable @UiComposable MapOverlayScope.() -> Unit = { include(MapOverlay.Default) }
) {
    val colorScheme = if (isSystemInDarkTheme()) MapColors.dark else MapColors.light
    val mapState = rememberMapState(
        baseStyle = baseStyle(),
        initialCameraPosition = CameraPosition(
            center = Position(12.373104451344727, 51.33981239692484),
            zoom = 10.0,
        )
    ) {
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

        EnvironmentLayers(
            colorScheme,
            bathymetrySource = versatilesBathymetry,
            landcoverSource = versatilesLandcover,
            shortbreadSource = versatilesShortbread
        )

        Anchor.Below({ it.type == "symbol" }) {
            StreetLayers(colorScheme, source = versatilesShortbread)
            RailwayLayers(colorScheme)
            BuildingsLayers(colorScheme, source = versatilesShortbread)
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
fun RailwayLayers(colorScheme: MapColors) {
    val railwayColors = colorScheme.railwayColors
    val railWidth = interpolate(
        linear(),
        zoom(),
        0 to const(0.1.dp),
        16 to const(2.dp),
        24 to const(20.dp),
    )
//        width = interpolate(
//            linear(),
//            zoom(),
//            8 to const(0.dp),
//            9 to const(1.dp),
//            10 to const(3.dp),
//            14 to const(2.dp),
//            16 to const(3.dp),
//            18 to const(4.dp),
//            20 to const(30.dp),
//        ),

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
        color = const(railwayColors.main),
        width = railWidth,
        filter = all(
            feature["state"] eq const("present"),
            feature["maxspeed"].asNumber(const(0))
                    gte zoomStops(0 to 160, 7 to 0)
        ),
    )


//    LineLayer(
//        id = "railway-siding",
//        source = source,
//        sourceLayer = "streets",
//        filter = (feature["kind"] eq const("rail"))
//                and feature.has("service")
//                and (feature["tunnel"] neq const(true)),
//        color = const(railwayColors.siding),
//        width = interpolate(
//            linear(),
//            zoom(),
//            14 to const(0.dp),
//            16 to const(3.dp),
//            18 to const(4.dp),
//            20 to const(30.dp),
//        ),
//        minZoom = 14f,
//        opacity = opacity(14, 15),
//        cap = const(LineCap.Round),
//        join = const(LineJoin.Round),
//    )

    //    LineLayer(
//        id = "railway-tunnel",
//        source = source,
//        sourceLayer = "streets",
//        filter = (feature["kind"] eq const("rail"))
//                and feature.has("service").not()
//                and (feature["tunnel"] eq const(true)),
//        color = const(railwayColors.main.copy(alpha = 0.5f)),
//        width = interpolate(
//            linear(),
//            zoom(),
//            8 to const(0.dp),
//            9 to const(1.dp),
//            10 to const(3.dp),
//            14 to const(2.dp),
//            16 to const(3.dp),
//            18 to const(4.dp),
//            20 to const(30.dp),
//        ),
//        minZoom = 8f,
//        opacity = opacity(8, 9),
//        cap = const(LineCap.Round),
//        join = const(LineJoin.Round),
//    )

    LineLayer(
        id = "rail_tunnel",
        source = ormHigh,
        sourceLayer = "railway_line_high",
        filter = all(
            feature["feature"] eq const("rail"),
            feature.has("service").not(),
            feature["state"] eq const("present"),
            feature["tunnel"] eq const(true)
        ),
        color = const(railwayColors.main.copy(alpha = 0.5f)),
        minZoom = 7f,
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "rail_service",
        source = ormHigh,
        sourceLayer = "railway_line_high",
        filter = all(
            feature["feature"] eq const("rail"),
            feature.has("service"),
            feature["state"] eq const("present"),
            feature["tunnel"] neq const(true)
        ),
        color = const(railwayColors.siding),
        width = railWidth,
        minZoom = 13f,
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "rail",
        source = ormHigh,
        sourceLayer = "railway_line_high",
        filter = all(
            feature["feature"] eq const("rail"),
            feature.has("service").not(),
            feature["state"] eq const("present"),
            feature["tunnel"] neq const(true)
        ),
        color = const(railwayColors.main),
        width = railWidth,
        minZoom = 7f,
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )
}

@MaplibreComposable
@Composable
fun StreetLayers(colorScheme: MapColors, source: VectorTileSource) {
    val streetColors = colorScheme.streetColors
    val railwayColors = colorScheme.railwayColors

    LineLayer(
        id = "street-minor",
        source = source,
        sourceLayer = "streets",
        filter = any(
            feature["kind"] eq const("residential"),
            feature["kind"] eq const("unclassified"),
        ) and (feature["tunnel"] neq const(true)),
        color = const(streetColors.tertiaryStreet),
        width = interpolate(
            linear(),
            zoom(),
            12 to const(1.dp),
            14 to const(2.dp),
            16 to const(5.dp),
            18 to const(24.dp),
            19 to const(60.dp),
            20 to const(120.dp)
        ),
        minZoom = 12f,
        opacity = zoomStops(12 to 0, 13 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street-tertiary",
        source = source,
        sourceLayer = "streets",
        minZoom = 10f,
        filter = (feature["kind"] eq const("tertiary"))
                and (feature["tunnel"] neq const(true)),
        color = const(streetColors.minorStreet),
        width = interpolate(
            linear(),
            zoom(),
            12 to const(1.dp),
            14 to const(2.dp),
            16 to const(5.dp),
            18 to const(24.dp),
            19 to const(60.dp),
            20 to const(120.dp)
        ),
        opacity = zoomStops(10 to 0, 11 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street-secondary",
        source = source,
        sourceLayer = "streets",
        minZoom = 9f,
        filter = (feature["kind"] eq const("secondary"))
                and (feature["tunnel"] neq const(true)),
        color = const(streetColors.secondaryStreet),
        width = interpolate(
            linear(),
            zoom(),
            11 to const(1.dp),
            14 to const(4.dp),
            16 to const(6.dp),
            18 to const(28.dp),
            19 to const(64.dp),
            20 to const(130.dp),
        ),
        opacity = zoomStops(9 to 0, 10 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street-primary",
        source = source,
        sourceLayer = "streets",
        filter = (feature["kind"] eq const("primary"))
                and (feature["tunnel"] neq const(true)),
        color = const(streetColors.primaryStreet),
        width = interpolate(
            linear(),
            zoom(),
            8 to const(0.dp),
            9 to const(1.dp),
            10 to const(3.dp),
            14 to const(5.dp),
            16 to const(10.dp),
            18 to const(34.dp),
            19 to const(70.dp),
            20 to const(140.dp),
        ),
        minZoom = 8f,
        opacity = zoomStops(8 to 0, 9 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "motorway",
        source = source,
        sourceLayer = "streets",
        filter = (feature["kind"] eq const("motorway"))
                and (feature["tunnel"] neq const(true)),
        color = const(streetColors.motorway),
        width = interpolate(
            linear(),
            zoom(),
            5 to const(0.dp),
            6 to const(1.dp),
            10 to const(4.dp),
            14 to const(4.dp),
            16 to const(12.dp),
            18 to const(36.dp),
            19 to const(80.dp),
            20 to const(160.dp)
        ),
        minZoom = 5f,
        opacity = zoomStops(5 to 0, 6 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )
}

@MaplibreComposable
@Composable
fun BuildingsLayers(colorScheme: MapColors, source: VectorTileSource) {
    val buildingColors = colorScheme.buildingColors
    val opacity = zoomStops(
        14 to 0,
        15 to 1,
    )

    FillLayer(
        id = "building",
        source = source,
        sourceLayer = "buildings",
        minZoom = 14f,
        filter = (feature["part"] neq const(true)), /*and (feature.has("height").not())*/
        color = const(buildingColors.building),
        outlineColor = const(Color.Black),
        opacity = opacity,
    )
    LineLayer(
        id = "building-outline",
        source = source,
        sourceLayer = "buildings",
        minZoom = 14f,
        filter = feature["part"] neq const(true),
        color = const(buildingColors.buildingOutline),
        width = interpolate(
            linear(),
            zoom(),
            15 to const(Dp.Hairline),
            18 to const(1.dp),
            20 to const(2.dp),
        ),
    )
//    FillExtrusionLayer(
//        id = "building-3d",
//        source = source,
//        sourceLayer = "buildings",
//        minZoom = 14f,
//        filter = feature["height"].asNumber(const(0f)) gt const(0f),
//        color = const(colorScheme.building),
//        height = feature["height"].asNumber(const(0f)),
//        opacity = interpolate(
//            linear(),
//            zoom(),
//            14 to const(0.0f),
//            15 to const(0.8f),
//        ),
//    )
}

@MaplibreComposable
@Composable
fun EnvironmentLayers(
    colorScheme: MapColors,
    bathymetrySource: VectorTileSource,
    landcoverSource: VectorTileSource,
    shortbreadSource: VectorTileSource,
) {
    val landColors = colorScheme.landColors
    val waterColors = colorScheme.waterColors

    BackgroundLayer(id = "background", color = const(colorScheme.base))

    val landcoverOpacity = interpolate(
        linear(),
        zoom(),
        12 to const(1.0f),
        14 to const(0.25f),
    )
    for ([kind, color] in mapOf(
        "glacier" to landColors.glacier,
        "farmland" to landColors.farmland,
        "bare_rock" to landColors.rock,
        "forest" to landColors.forest,
        "grassland" to landColors.grass,
        "heath" to landColors.bush,
        "scrub" to landColors.bush,
        "marsh" to landColors.wetland,
        "swamp" to landColors.wetland,
    )) {
        FillLayer(
            id = "landcover-$kind",
            source = landcoverSource,
            sourceLayer = "landcover",
            color = const(color),
            opacity = landcoverOpacity,
            filter = feature["kind"] eq const(kind),
        )
    }

    FillLayer(
        id = "landcover-water",
        source = landcoverSource,
        sourceLayer = "landcover",
        color = const(waterColors.water),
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
        source = shortbreadSource,
        sourceLayer = "ocean",
        color = const(waterColors.water),
    )

    FillLayer(
        id = "bathymetry",
        source = bathymetrySource,
        sourceLayer = "bathymetry",
        antialias = const(true),
        color = interpolate(
            linear(),
            feature["mindepth"].asNumber(),
            -25 to const(waterColors.shallowOcean),
            -9500 to const(waterColors.deepOcean),
        ),
    )

    LineLayer(
        id = "water-river",
        source = shortbreadSource,
        sourceLayer = "water_lines",
        minZoom = 9f,
        filter = all(
            feature["kind"] eq const("river"),
            feature["tunnel"] neq const(true),
            feature["bridge"] neq const(true),
        ),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
        color = const(waterColors.water),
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
        source = shortbreadSource,
        sourceLayer = "water_lines",
        minZoom = 9f,
        filter = all(
            feature["kind"] eq const("canal"),
            feature["tunnel"] neq const(true),
            feature["bridge"] neq const(true),
        ),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
        color = const(waterColors.water),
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
        source = shortbreadSource,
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
        color = const(waterColors.water),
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
        source = shortbreadSource,
        sourceLayer = "water_polygons",
        minZoom = 4f,
        filter = any(
            feature["kind"] eq const("water"),
            feature["kind"] eq const("river"),
            feature["kind"] eq const("reservoir"),
            feature["kind"] eq const("basin"),
            feature["kind"] eq const("dock"),
        ),
        color = const(waterColors.water),
        opacity = interpolate(
            exponential(1.2f),
            zoom(),
            4 to const(0),
            5 to const(1),
        ),
    )
}

fun zoomStops(vararg stops: Pair<Number, Number>) = interpolate(
    linear(),
    zoom(),
    stops = stops.map { [zoom, value] -> zoom to const(value.toFloat()) }.toTypedArray()
)


@Composable
fun ZoomLabel(modifier: Modifier = Modifier) {
    val mapState =
        checkNotNull(LocalMapState.current) { "ZoomLabel must be inside a map overlay" }
    Text("Zoom %.1f".format(mapState.cameraPosition.zoom), modifier = modifier)
}
