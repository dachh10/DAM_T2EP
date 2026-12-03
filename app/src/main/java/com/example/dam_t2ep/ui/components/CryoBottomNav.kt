package com.example.dam_t2ep.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.ChromeActiveIndicator
import com.example.dam_t2ep.ui.theme.ChromeDivider
import com.example.dam_t2ep.ui.theme.CryoElevation
import com.example.dam_t2ep.ui.theme.CryoMedicalBlue
import com.example.dam_t2ep.ui.theme.CryoShapes
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoTaglineGrey

/** Tabs of the persistent bottom navigation shared by the three top-level screens. */
enum class CryoNavTab(
    val label: String,
    @param:DrawableRes val iconRes: Int
) {
    HOME("Inicio", R.drawable.ic_local_shipping),
    REPORTS("Reportes", R.drawable.ic_assignment),
    ABOUT("Acerca de", R.drawable.ic_info)
}

/**
 * Bottom navigation bar of the signed-in shell.
 *
 * Ported from the Stitch artboard "CryoCustody - Bottom Navigation Bar (Material
 * 3)", whose white bar measures 160px of a 720px-wide canvas, i.e. 80dp at the
 * design's 2x scale, split into three 240px / 120dp destinations that the
 * `weight(1f)` items reproduce exactly. The active destination is marked with the
 * artboard's 128x64px pill, i.e. 64x32dp with a 16dp corner radius.
 *
 * The artboards use a translucent bar with a backdrop blur; `Modifier.blur` needs
 * API 31 and this app supports 26, so the bar is drawn opaque with the artboard's
 * hairline rule and a soft top elevation instead of faking the translucency.
 *
 * Sizes come from the shared scale so the bar cannot drift: the labels use the
 * 12sp scale step, with the weight distinguishing the active destination, exactly
 * as the artboard sets 700 against 500.
 */
@Composable
fun CryoBottomNav(
    selected: CryoNavTab,
    onSelect: (CryoNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = CryoElevation.floating
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CryoSize.hairline)
                    .background(ChromeDivider)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(80.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CryoNavTab.entries.forEach { tab ->
                    val active = tab == selected
                    val tint = if (active) CryoMedicalBlue else CryoTaglineGrey

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(80.dp)
                            .clickable(onClickLabel = tab.label) { onSelect(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 32.dp)
                                .clip(CryoShapes.large)
                                .background(
                                    if (active) ChromeActiveIndicator else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
