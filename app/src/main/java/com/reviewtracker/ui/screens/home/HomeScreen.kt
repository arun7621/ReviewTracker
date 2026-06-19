package com.reviewtracker.ui.screens.home

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reviewtracker.data.model.Order
import com.reviewtracker.ui.components.OrderCard
import com.reviewtracker.ui.components.SummaryCards
import com.reviewtracker.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddOrder: () -> Unit,
    onOrderClick: (Int) -> Unit,
    onSettingsClick: () -> Unit,
    onAmazonSyncClick: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val orderedOrders by viewModel.orderedOrders.collectAsStateWithLifecycle()
    val reviewOrders by viewModel.reviewOrders.collectAsStateWithLifecycle()
    val refundFormOrders by viewModel.refundFormOrders.collectAsStateWithLifecycle()
    val paymentPendingOrders by viewModel.paymentPendingOrders.collectAsStateWithLifecycle()
    val completedOrders by viewModel.completedOrders.collectAsStateWithLifecycle()
    
    val totalOrderCount by viewModel.totalOrderCount.collectAsStateWithLifecycle()
    val totalPendingAmount by viewModel.totalPendingAmount.collectAsStateWithLifecycle()
    val refundFormCount by viewModel.refundFormCount.collectAsStateWithLifecycle()
    val totalEarnings by viewModel.totalEarnings.collectAsStateWithLifecycle()

    val tabs = listOf("Order", "Review", "Refund Form", "Payment Pending", "Completed")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "ReviewTracker",
                        fontWeight = FontWeight.Bold,
                        color = Amber500
                    )
                },
                actions = {
                    IconButton(onClick = onAmazonSyncClick) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Sync Amazon",
                            tint = Amber500
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkSurface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddOrder,
                containerColor = Amber500,
                contentColor = DarkSurface
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Order")
            }
        },
        containerColor = DarkSurface
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Summary cards
            SummaryCards(
                totalOrders = totalOrderCount,
                pendingAmount = totalPendingAmount,
                refundForms = refundFormCount,
                totalEarnings = totalEarnings,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tab bar
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = DarkSurface,
                contentColor = Amber500,
                indicator = { tabPositions ->
                    if (pagerState.currentPage < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                            color = Amber500
                        )
                    }
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    val count = when (index) {
                        0 -> orderedOrders.size
                        1 -> reviewOrders.size
                        2 -> refundFormOrders.size
                        3 -> paymentPendingOrders.size
                        4 -> completedOrders.size
                        else -> 0
                    }
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                        text = {
                            Text(
                                "$title ($count)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pagerState.currentPage == index) Amber500 else TextMuted
                            )
                        }
                    )
                }
            }

            // Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val orders = when (page) {
                    0 -> orderedOrders
                    1 -> reviewOrders
                    2 -> refundFormOrders
                    3 -> paymentPendingOrders
                    4 -> completedOrders
                    else -> emptyList()
                }

                if (orders.isEmpty()) {
                    EmptyState(
                        message = when (page) {
                            0 -> "No active orders.\nTap + to add one!"
                            1 -> "No orders pending review."
                            2 -> "No pending refund forms."
                            3 -> "No pending payments."
                            4 -> "No completed orders yet."
                            else -> ""
                        }
                    )
                } else {
                    OrderList(
                        orders = orders,
                        onOrderClick = { onOrderClick(it.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderList(
    orders: List<Order>,
    onOrderClick: (Order) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(orders, key = { it.id }) { order ->
            OrderCard(
                order = order,
                onClick = { onOrderClick(order) }
            )
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}
