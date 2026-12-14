package xyz.nikabyn.navigate.map


import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.maplibre.compose.expressions.dsl.all
import org.maplibre.compose.expressions.dsl.and
import org.maplibre.compose.expressions.dsl.any
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.neq
import org.maplibre.compose.expressions.dsl.not
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.util.MaplibreComposable
import xyz.nikabyn.navigate.ormUrlBase
import xyz.nikabyn.navigate.ui.theme.MapColors


@MaplibreComposable
@Composable
fun RailwayLayers(colorScheme: MapColors) {
    val ormLow = VectorTileSource(
        id = "orm-low",
        uri = "${ormUrlBase}/track_railway_line_low"
    )
    val ormHigh = VectorTileSource(
        id = "orm-high",
        uri = "${ormUrlBase}/railway_line_high,railway_text_km"
    )

    val railwayColors = colorScheme.railwayColors
    val widthStops = arrayOf(
        2 to arrayOf(0.1.dp, 0.1.dp),
        14 to arrayOf(1.dp, 2.dp),
        18 to arrayOf(4.dp, 7.dp),
        20 to arrayOf(30.dp, 40.dp),
    )
    val widthLine = interpolate(
        linear(),
        zoom(),
        stops = widthStops.map { it.first to const(it.second[0]) }.toTypedArray()
    )
    val widthCasing = interpolate(
        linear(),
        zoom(),
        stops = widthStops.map { it.first to const(it.second[1]) }.toTypedArray()
    )

    for ([id, width, color] in arrayOf(
        Triple("orm_low_casing", widthCasing, railwayColors.mainCasing),
        Triple("orm_low_line", widthLine, railwayColors.main),
    )) {
        LineLayer(
            id,
            source = ormLow,
            sourceLayer = "track_railway_line_low",
            color = const(color),
            width = width,
            maxZoom = 7.0f,
            filter = all(
                feature["state"] eq const("present"),
//                feature["passenger_lines"].asNumber(const(0))
//                        gte zoomStops(0 to 2, 7 to 0)
            ),
            opacity = zoomStops(2 to 0, 4 to 1),
        )
    }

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

    val railFilter = all(
        any(
            feature["feature"] eq const("rail"),
            feature["feature"] eq const("light_rail"),
            feature["feature"] eq const("subway"),
        ),
        feature.has("service").not(),
        feature["state"] eq const("present"),
    )
    for ([width, color] in arrayOf(
        widthCasing to railwayColors.tunnelCasing,
        widthLine to railwayColors.tunnel
    )) {
        LineLayer(
            id = "rail_tunnel_${width.hashCode()}",
            source = ormHigh,
            sourceLayer = "railway_line_high",
            minZoom = 7f,
            filter = railFilter and (feature["tunnel"] eq const(true)),
            color = const(color),
            width = width,
        )
    }

    LineLayer(
        id = "rail_service",
        source = ormHigh,
        sourceLayer = "railway_line_high",
        minZoom = 13f,
        filter = all(
            feature["feature"] eq const("rail"),
            feature.has("service"),
            feature["state"] eq const("present"),
        ),
        color = const(railwayColors.main),
        width = const(1.dp),
        opacity = zoomStops(13 to 0, 14 to 1)
    )

    LineLayer(
        id = "rail_casing",
        source = ormHigh,
        sourceLayer = "railway_line_high",
        minZoom = 7f,
        filter = railFilter and (feature["tunnel"] neq const(true)),
        color = const(railwayColors.mainCasing),
        width = widthCasing,
    )
    LineLayer(
        id = "rail_line",
        source = ormHigh,
        sourceLayer = "railway_line_high",
        minZoom = 7f,
        filter = railFilter and (feature["tunnel"] neq const(true)),
        color = const(railwayColors.main),
        width = widthLine,
    )
}

