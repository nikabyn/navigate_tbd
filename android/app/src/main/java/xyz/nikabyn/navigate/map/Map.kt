package xyz.nikabyn.navigate.map

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.UiComposable
import androidx.compose.ui.input.pointer.pointerInput
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.linear
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.layers.Anchor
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
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import xyz.nikabyn.navigate.baseStyle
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
        val openmaptiles = VectorTileSource(
            id = "openmaptiles",
            uri = "https://tiles.openfreemap.org/planet"
        )

        EnvironmentLayers(
            colorScheme,
            shortbreadSource = versatilesShortbread
        )

        Anchor.Below({ it.type == "symbol" }) {
            StreetLayers(colorScheme, source = openmaptiles)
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
