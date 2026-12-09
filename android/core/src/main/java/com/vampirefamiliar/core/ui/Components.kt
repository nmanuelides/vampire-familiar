package com.vampirefamiliar.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.R
import com.vampirefamiliar.core.model.Clan

/** Row of dots; tap a dot to request that value (the caller validates with the rules engine). */
@Composable
fun DotRating(
    value: Int,
    max: Int = 5,
    modifier: Modifier = Modifier,
    dotSize: Dp = 14.dp,
    enabled: Boolean = true,
    onRequest: ((Int) -> Unit)? = null,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..max) {
            val filled = i <= value
            Canvas(
                Modifier
                    .size(dotSize)
                    .alpha(if (enabled) 1f else 0.5f)
                    .then(if (onRequest != null && enabled) Modifier.clickable { onRequest(if (i == value) i - 1 else i) } else Modifier),
            ) {
                val r = size.minDimension / 2
                if (filled) drawCircle(Palette.Crimson, r)
                drawCircle(if (filled) Palette.BloodBright else Palette.Ash, r - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}

/** Los símbolos de clan son negros: se tiñen de hueso para que se vean sobre el fondo oscuro. */
@androidx.compose.runtime.Composable
fun ClanIcon(clan: Clan, contentDescription: String?, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, tint: androidx.compose.ui.graphics.Color = Palette.Bone) {
    androidx.compose.foundation.Image(
        androidx.compose.ui.res.painterResource(clanIcon(clan)), contentDescription, modifier,
        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint),
    )
}

fun clanIcon(clan: Clan): Int = when (clan) {
    Clan.ASSAMITE -> R.drawable.clan_assamite
    Clan.BRUJAH -> R.drawable.clan_brujah
    Clan.FOLLOWERS_OF_SET -> R.drawable.clan_followers_of_set
    Clan.GANGREL -> R.drawable.clan_gangrel
    Clan.GIOVANNI -> R.drawable.clan_giovanni
    Clan.LASOMBRA -> R.drawable.clan_lasombra
    Clan.MALKAVIAN -> R.drawable.clan_malkavian
    Clan.NOSFERATU -> R.drawable.clan_nosferatu
    Clan.RAVNOS -> R.drawable.clan_ravnos
    Clan.TOREADOR -> R.drawable.clan_toreador
    Clan.TREMERE -> R.drawable.clan_tremere
    Clan.TZIMISCE -> R.drawable.clan_tzimisce
    Clan.VENTRUE -> R.drawable.clan_ventrue
    Clan.CAITIFF -> R.drawable.app_logo
}
