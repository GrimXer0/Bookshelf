package com.bookshelf.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookshelf.ui.theme.WoodDots
import com.bookshelf.ui.theme.WoodEdge
import com.bookshelf.ui.theme.WoodGradientMid
import com.bookshelf.ui.theme.WoodShadow
import com.bookshelf.ui.theme.WoodSurface

/**
 * A wooden shelf plank matching the reference: books rest on the board,
 * the board has a light top face, a darker front edge, decorative dots
 * along the top, and a soft shadow below.
 */
@Composable
fun ShelfBoard(
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Shelf top face (light wood). Items sit flush on this — no spacer
        // rows between the content and the board, or they look like they float.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(WoodSurface),
        )

        // Front edge (darker wood gradient) with decorative nail dots inset
        // into the edge itself.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(WoodGradientMid, WoodEdge),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(8) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(WoodDots.copy(alpha = 0.7f)),
                    )
                }
            }
        }

        // Soft drop shadow below the shelf
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(WoodShadow.copy(alpha = 0.55f), Color.Transparent),
                    ),
                ),
        )
    }
}

/**
 * A shelf unit: content (books) sitting on a wooden board.
 */
@Composable
fun ShelfUnit(
    modifier: Modifier = Modifier,
    bayHeight: androidx.compose.ui.unit.Dp = 185.dp,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier) {
        // Fixed-height shelf bay — bottom-aligned so books "stand" on the board
        // and wooden planks line up at the exact same Y across all tabs.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bayHeight),
            contentAlignment = Alignment.BottomStart,
        ) {
            content()
        }
        ShelfBoard()
    }
}

/**
 * Vertical (rotated) text used on book spines, like real shelf titles.
 */
@Composable
fun SpineText(
    text: String,
    color: Color = Color.White,
    fontSize: Int = 11,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        lineHeight = (fontSize + 2).sp,
        modifier = modifier,
    )
}
