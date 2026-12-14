package xyz.nikabyn.navigate.map


import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.maplibre.compose.expressions.dsl.all
import org.maplibre.compose.expressions.dsl.any
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.neq
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.util.MaplibreComposable
import xyz.nikabyn.navigate.ui.theme.MapColors

@MaplibreComposable
@Composable
fun StreetLayers(colorScheme: MapColors, source: VectorTileSource) {
    val streetColors = colorScheme.streetColors

    LineLayer(
        id = "pedestrian",
        source = source,
        sourceLayer = "transportation",
        filter = all(
            feature["class"] eq const("path"),
            feature["brunnel"] neq const("tunnel"),
        ),
        color = const(streetColors.path),
        width = interpolate(
            linear(),
            zoom(),
            12 to const(1.dp),
            14 to const(1.dp),
            18 to const(4.dp),
            20 to const(20.dp)
        ),
        minZoom = 13f,
        opacity = zoomStops(13 to 0, 13.5 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street-minor",
        source = source,
        sourceLayer = "transportation",
        filter = all(
            feature["class"] eq const("minor"),
//            feature["tunnel"] neq const(true)
        ),
        color = const(streetColors.minorStreet),
        width = interpolate(
            linear(),
            zoom(),
            12 to const(0.dp),
            14 to const(2.dp),
            16 to const(5.dp),
            18 to const(24.dp),
            19 to const(60.dp),
            20 to const(120.dp)
        ),
        minZoom = 12f,
        opacity = zoomStops(12 to 0, 12.5 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street-tertiary",
        source = source,
        sourceLayer = "transportation",
        minZoom = 10f,
        filter = all(
            feature["class"] eq const("tertiary"),
//            feature["tunnel"] neq const(true)
        ),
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
        opacity = zoomStops(10 to 0, 11 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street-secondary",
        source = source,
        sourceLayer = "transportation",
        filter = all(
            feature["class"] eq const("secondary"),
//            feature["tunnel"] neq const(true)
        ),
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
        minZoom = 9f,
        opacity = zoomStops(9 to 0, 10 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )

    LineLayer(
        id = "street_primary",
        source = source,
        sourceLayer = "transportation",
        filter = all(
            any(
                feature["class"] eq const("primary"),
                feature["class"] eq const("primary_construction"), // TODO
            )
//            feature["tunnel"] neq  const(true),
        ),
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

    val motorwayFilter = any(
        feature["class"] eq const("motorway"),
        feature["class"] eq const("trunk"),
    )
    LineLayer(
        id = "motorway_ramp",
        source = source,
        sourceLayer = "transportation",
        filter = all(
            motorwayFilter,
            feature["ramp"] eq const(1),
        ),
        color = const(streetColors.motorway),
        width = interpolate(
            linear(),
            zoom(),
            9 to const(0.dp),
            10 to const(1.dp),
            14 to const(3.dp),
            16 to const(10.dp),
            18 to const(40.dp),
            20 to const(140.dp)
        ),
        minZoom = 9.5f,
        opacity = zoomStops(9.5 to 0, 10 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )
    LineLayer(
        id = "motorway",
        source = source,
        sourceLayer = "transportation",
        filter = all(
            motorwayFilter,
            (feature["ramp"] eq const(1)).not(),
        ),
        color = const(streetColors.motorway),
        width = interpolate(
            linear(),
            zoom(),
            4 to const(0.dp),
            5 to const(1.dp),
            10 to const(2.dp),
            14 to const(4.dp),
            16 to const(12.dp),
            18 to const(36.dp),
            19 to const(80.dp),
            20 to const(160.dp)
        ),
        minZoom = 0f,
        opacity = zoomStops(4 to 0, 5 to 1),
        cap = const(LineCap.Round),
        join = const(LineJoin.Round),
    )
}
