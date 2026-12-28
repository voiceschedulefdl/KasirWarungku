package com.fdl.kasirwarungku

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class NavItem(
    @StringRes val labelRes: Int,
    val index: Int,
    val activeColor: Color
)

@Composable
fun rememberNavItems(): List<NavItem> {
    return remember {
        listOf(
            NavItem(R.string.tab_cashier, 0, Color(0xFF6750A4)),
            NavItem(R.string.tab_items, 1, Color(0xFF2E7D32)),
            NavItem(R.string.tab_debt, 2, Color(0xFFC62828)),
            NavItem(R.string.tab_reports, 3, Color(0xFF1565C0)),
            NavItem(R.string.tab_shopping, 4, Color(0xFFEF6C00))
        )
    }
}

@Composable
fun AppBottomNavigation(
    selectedTab: Int,
    onTabChange: (Int) -> Unit
) {
    val config = LocalConfiguration.current
    val screenWidthDp = config.screenWidthDp

    val indicatorSize = when {
        screenWidthDp < 360 -> 6.dp
        screenWidthDp <= 400 -> 7.dp
        else -> 8.dp
    }

    val labelFontSize = when {
        screenWidthDp < 360 -> 11.sp
        screenWidthDp <= 400 -> 12.sp
        else -> 13.sp
    }

    val navItems = rememberNavItems()

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        navItems.forEach { item ->
            val isSelected = selectedTab == item.index
            val labelText = stringResource(item.labelRes)

            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabChange(item.index) },
                label = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(indicatorSize)
                                    .clip(CircleShape)
                                    .background(item.activeColor)
                            )
                        } else {
                            Spacer(modifier = Modifier.size(indicatorSize))
                        }

                        Text(
                            text = labelText,
                            fontSize = labelFontSize,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) item.activeColor else Color.Gray,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                icon = {
                    Spacer(modifier = Modifier.size(0.dp))
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = item.activeColor,
                    unselectedIconColor = Color.Transparent,
                    selectedTextColor = item.activeColor,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}
