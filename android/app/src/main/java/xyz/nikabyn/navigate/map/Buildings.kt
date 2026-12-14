package xyz.nikabyn.navigate.map


import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.neq
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.util.MaplibreComposable
import xyz.nikabyn.navigate.ui.theme.MapColors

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
