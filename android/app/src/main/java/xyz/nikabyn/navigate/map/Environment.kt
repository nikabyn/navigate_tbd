package xyz.nikabyn.navigate.map


import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.maplibre.compose.expressions.dsl.all
import org.maplibre.compose.expressions.dsl.any
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.eq
import org.maplibre.compose.expressions.dsl.exponential
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.neq
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.BackgroundLayer
import org.maplibre.compose.layers.FillLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.TileSetOptions
import org.maplibre.compose.sources.VectorTileSource
import org.maplibre.compose.sources.rememberVectorTileSource
import org.maplibre.compose.util.MaplibreComposable
import org.maplibre.spatialk.geojson.BoundingBox
import xyz.nikabyn.navigate.ui.theme.MapColors

@MaplibreComposable
@Composable
fun EnvironmentLayers(
    colorScheme: MapColors,
    shortbreadSource: VectorTileSource,
) {
    val bathymetrySource = rememberVectorTileSource(
        listOf("https://tiles.versatiles.org/tiles/bathymetry-vector/{z}/{x}/{y}"),
        TileSetOptions {
            minZoom = 0
            maxZoom = 10
            boundingBox = BoundingBox(-180.0, -81.2550323, 180.0, 85.0511288)
            attributionHtml =
                "Derived product from the <a href=\"https://www.gebco.net/data_and_products/historical_data_sets/#gebco_2021\">GEBCO 2021 Grid</a>, made with <a href=\"https://www.naturalearthdata.com/\">NaturalEarth</a> by <a href=\"https://opendem.info\">OpenDEM</a>"
        },
    )
    val landcoverSource = rememberVectorTileSource(
        listOf("https://tiles.versatiles.org/tiles/landcover-vector/{z}/{x}/{y}"),
        TileSetOptions {
            minZoom = 0
            maxZoom = 10
            boundingBox = BoundingBox(-180.0, -85.051129, 180.0, 85.051129)
            attributionHtml =
                "<a href=\"https://www.openstreetmap.org/copyright\" target=\"_blank\">&copy; OpenStreetMap contributors</a> · <a href=\"https://esa-worldcover.org/en/data-access\">ESA WorldCover 2021</a> (<a href=\"http://creativecommons.org/licenses/by/4.0/\">CC BY 4.0</a>)"
        },
    )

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