package com.nursingexam.mcq.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class HighlightItem(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaText: String = "Explore Now →",
    val gradientStart: Color,
    val gradientEnd: Color,
    val targetExamId: String? = null
)

/**
 * Add, remove, or edit your display highlights here.
 * Each item appears as a swipeable banner card on the Home screen.
 */
object AppHighlightsConfig {
    val items: List<HighlightItem> = listOf(
        HighlightItem(
            id = "highlight_1",
            badge = "FEATURED",
            title = "Highlight Banner 1",
            subtitle = "Add your announcement, course launch, or daily challenge highlight here.",
            ctaText = "Explore Now →",
            gradientStart = Color(0xFFFFEBEE),
            gradientEnd = Color(0xFFFFCDD2)
        ),
        HighlightItem(
            id = "highlight_2",
            badge = "TEST SERIES",
            title = "17,400+ Nursing MCQs",
            subtitle = "NORCET, PGIMER, RRB, NCLEX & Gulf Prometric with full rationales.",
            ctaText = "Start Practicing →",
            gradientStart = Color(0xFFE3F2FD),
            gradientEnd = Color(0xFFBBDEFB)
        ),
        HighlightItem(
            id = "highlight_3",
            badge = "NEW",
            title = "Highlight Banner 3",
            subtitle = "Customize this slide later for upcoming batches, offers, or E-Notes.",
            ctaText = "View Details →",
            gradientStart = Color(0xFFE8F5E9),
            gradientEnd = Color(0xFFC8E6C9)
        ),
        HighlightItem(
            id = "highlight_4",
            badge = "UPDATE",
            title = "Highlight Banner 4",
            subtitle = "Reserve this slot for live mock tests or special Sunday challenges.",
            ctaText = "Check Now →",
            gradientStart = Color(0xFFFFF3E0),
            gradientEnd = Color(0xFFFFE0B2)
        )
    )
}

@Composable
fun HighlightsCarousel(
    highlights: List<HighlightItem> = AppHighlightsConfig.items,
    onHighlightClick: (HighlightItem) -> Unit = {}
) {
    if (highlights.isEmpty()) return

    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { highlights.size })

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 4.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        ) { page ->
            val item = highlights[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(item.gradientStart, item.gradientEnd)
                        )
                    )
                    .clickable {
                        if (item.targetExamId != null) {
                            onHighlightClick(item)
                        } else {
                            Toast
                                .makeText(context, item.title, Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Surface(
                            color = Color(0xFFC62828),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = item.badge,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFB71C1C)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF37474F),
                            maxLines = 2
                        )
                    }

                    Surface(
                        color = Color(0xFFD32F2F),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = item.ctaText,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Page indicator dots (active pill + inactive dots)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(highlights.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (isSelected) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) Color(0xFFE65100) else Color(0xFFBDBDBD)
                        )
                )
            }
        }
    }
}
