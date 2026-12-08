package com.vampirefamiliar.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class LocationIcon(val label: String) {
    HAVEN("Refugio"), ELYSIUM("Elíseo"), DANGER("Peligro"), OBJECTIVE("Objetivo"), FEEDING("Coto de caza"),
    SHOP("Tienda"), CHURCH("Iglesia"), CEMETERY("Cementerio"), HOSPITAL("Hospital"), CLUB("Club"),
    POLICE("Policía"), SEWER("Alcantarilla"), PARK("Parque"), MEETING("Reunión"),
}

/** A point of interest on a captured map; position in meters from the map's north-west corner. */
@Serializable
data class MapLocation(
    val id: String,
    val icon: LocationIcon,
    val name: String,
    val note: String = "",
    val xM: Double,
    val yM: Double,
    val hidden: Boolean = false,
)

@Serializable
enum class TokenSide(val label: String) { ALLY("Aliado"), ENEMY("Enemigo"), NEUTRAL("Neutral") }
