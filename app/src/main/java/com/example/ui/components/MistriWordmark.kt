package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.ui.theme.BalooDa2FontFamily
import com.example.ui.theme.BengalEmerald
import com.example.ui.theme.Marigold
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.Terracotta

/**
 * Stylized vector brand mark + bilingual wordmark logo:
 * - Bangla: "মিস্ত্রি ভাই" set in rounded bold Baloo Da 2
 * - English: "Mistri Bhai" set in geometric bold Poppins
 */
@Composable
fun MistriBhaiWordmark(
    language: AppLanguage,
    fontSize: TextUnit = 26.sp,
    showIcon: Boolean = true,
    modifier: Modifier = Modifier
) {
    val wordmark = remember(language, fontSize) {
        if (language == AppLanguage.BN) {
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = BalooDa2FontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = BengalEmerald,
                        fontSize = (fontSize.value + 1f).sp
                    )
                ) {
                    append("মিস্ত্রি ")
                }
                withStyle(
                    SpanStyle(
                        fontFamily = BalooDa2FontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Terracotta,
                        fontSize = (fontSize.value + 1f).sp
                    )
                ) {
                    append("ভাই")
                }
            }
        } else {
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = BengalEmerald,
                        fontSize = fontSize,
                        letterSpacing = (-0.6).sp
                    )
                ) {
                    append("Mistri ")
                }
                withStyle(
                    SpanStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Terracotta,
                        fontSize = fontSize,
                        letterSpacing = (-0.4).sp
                    )
                ) {
                    append("Bhai")
                }
            }
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showIcon) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(BengalEmerald),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Handyman,
                    contentDescription = if (language == AppLanguage.BN) "মিস্ত্রি ভাই লোগো" else "Mistri Bhai logo",
                    tint = Marigold,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = wordmark,
                maxLines = 1,
                lineHeight = fontSize * 1.15f
            )
            // Subtle two-tone craft accent bar
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(BengalEmerald)
                )
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Marigold)
                )
            }
        }
    }
}
