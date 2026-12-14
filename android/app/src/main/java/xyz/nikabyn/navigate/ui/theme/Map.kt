package xyz.nikabyn.navigate.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class MapColors(
    val base: Color,
    val landColors: LandColors,
    val waterColors: WaterColors,
    val streetColors: StreetColors,
    val railwayColors: RailwayColors,
    val buildingColors: BuildingColors,
) {
    companion object Defaults {
        val light = MapColors(
            base = Color(250, 250, 250),
            landColors = LandColors.light,
            waterColors = WaterColors.light,
            streetColors = StreetColors.light,
            railwayColors = RailwayColors.light,
            buildingColors = BuildingColors.light,
        )

        val dark = MapColors(
            base = Color(38, 53, 64, 255),
            landColors = LandColors.dark,
            waterColors = WaterColors.dark,
            streetColors = StreetColors.dark,
            railwayColors = RailwayColors.dark,
            buildingColors = BuildingColors.dark,
        )
    }
}

@Immutable
data class WaterColors(
    val water: Color,
    val shallowOcean: Color,
    val deepOcean: Color,
) {
    companion object Defaults {
        val light = WaterColors(
            water = Color(123, 148, 184, 255),
            shallowOcean = Color(116, 142, 179, 255),
            deepOcean = Color(62, 104, 180),
        )

        val dark = WaterColors(
            water = Color(10, 27, 41, 255),
            shallowOcean = Color(8, 24, 38, 255),
            deepOcean = Color(1, 6, 10, 255),
        )
    }
}

@Immutable
data class LandColors(
    val farmland: Color,
    val rock: Color,
    val forest: Color,
    val grass: Color,
    val bush: Color,
    val wetland: Color,
    val glacier: Color,
) {
    companion object Defaults {
        val light = LandColors(
            farmland = Color(233, 242, 206),
            rock = Color(206, 206, 206),
            forest = Color(156, 217, 180),
            grass = Color(209, 229, 195),
            bush = Color(230, 238, 199),
            wetland = Color(147, 201, 197),
            glacier = Color(255, 255, 255),
        )

        val dark = LandColors(
            farmland = Color(68, 70, 66, 0),
            rock = Color(31, 45, 54, 255),
            forest = Color(38, 67, 77, 255),
            grass = Color(99, 108, 92, 0),
            bush = Color(101, 105, 88, 0),
            wetland = Color(16, 34, 46, 255),
            glacier = Color(133, 149, 157, 255),
        )
    }
}

@Immutable
data class StreetColors(
    val motorway: Color,
    val primaryStreet: Color,
    val secondaryStreet: Color,
    val tertiaryStreet: Color,
    val minorStreet: Color,
    val path: Color,
) {
    companion object Defaults {
        val light = StreetColors(
            motorway = Color(191, 183, 163, 255),
            primaryStreet = Color(204, 195, 173, 255),
            secondaryStreet = Color(217, 210, 195, 255),
            tertiaryStreet = Color(230, 226, 218, 255),
            minorStreet = Color(237, 233, 225, 255),
            path = Color(237, 233, 225, 255),
        )

        val dark = StreetColors(
            motorway = Color(68, 95, 115, 255),
            primaryStreet = Color(60, 85, 102, 255),
            secondaryStreet = Color(52, 73, 89, 255),
            tertiaryStreet = Color(47, 67, 82, 255),
            minorStreet = Color(44, 63, 77, 255),
            path = Color(44, 63, 77, 255),
        )
    }
}

@Immutable
data class RailwayColors(
    val main: Color,
    val mainCasing: Color,
    val tunnel: Color,
    val tunnelCasing: Color,
    val service: Color,
) {
    companion object Defaults {
        val light = RailwayColors(
            main = Color(0xFF666564),
            mainCasing = Color(0xFF403F3E),
            tunnel = Color(0xff999897),
            tunnelCasing = Color(0xff595857),
            service = Color(0xffB3B1AF),
        )

        val dark = RailwayColors(
            main = Color(0xFF62798C),
            mainCasing = Color(0xFF6B8499),
            tunnel = Color(0xFF36424D),
            tunnelCasing = Color(0xFF475866),
            service = Color(0xFF39434D),
        )
    }
}

@Immutable
data class BuildingColors(
    val building: Color,
    val buildingOutline: Color,
) {
    companion object Defaults {
        val light = BuildingColors(
            building = Color(242, 238, 230, 255),
            buildingOutline = Color(242, 238, 230, 255),
        )
        val dark = BuildingColors(
            building = Color(44, 70, 89, 255),
            buildingOutline = Color(37, 60, 77, 255),
        )
    }
}
