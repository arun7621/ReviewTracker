package com.reviewtracker.ui.screens.amazon

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reviewtracker.data.amazon.AmazonOrderDto
import com.reviewtracker.data.amazon.AmazonScraper
import com.reviewtracker.data.amazon.AmazonScraperInterface
import com.reviewtracker.ui.theme.Amber500
import com.reviewtracker.ui.theme.DarkCard
import com.reviewtracker.ui.theme.DarkSurface
import com.reviewtracker.ui.theme.TextMuted
import com.reviewtracker.ui.theme.TextPrimary
import com.reviewtracker.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AmazonSyncScreen(
    onBack: () -> Unit,
    onOrderSelected: (AmazonOrderDto) -> Unit,
    viewModel: AmazonOrdersViewModel = viewModel()
) {
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val scrapedOrders by viewModel.scrapedOrders.collectAsStateWithLifecycle()

    // Hold the WebView reference so the FAB can trigger JS on it
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (screenState) {
                            AmazonScreenState.BROWSING, AmazonScreenState.SCANNING -> "Amazon Orders"
                            AmazonScreenState.RESULTS -> "Select Orders to Track"
                            AmazonScreenState.NO_RESULTS -> "No Orders Found"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (screenState == AmazonScreenState.RESULTS || screenState == AmazonScreenState.NO_RESULTS) {
                            viewModel.resetToBrowsing()
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkSurface,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextSecondary
                )
            )
        },
        floatingActionButton = {
            // Show "Scan Orders" FAB only while browsing
            if (screenState == AmazonScreenState.BROWSING) {
                ExtendedFloatingActionButton(
                    onClick = {
                        viewModel.setScanning()
                        webViewRef?.evaluateJavascript(AmazonScraper.SCRAPE_SCRIPT, null)
                    },
                    containerColor = Amber500,
                    contentColor = DarkSurface,
                    icon = { Icon(Icons.Rounded.Add, "Add Order") },
                    text = { Text("Add Order", fontWeight = FontWeight.Bold) }
                )
            }
        },
        containerColor = DarkSurface
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (screenState) {
                AmazonScreenState.BROWSING -> {
                    // Full visible WebView — user logs in and navigates to orders
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Hint banner
                        Surface(
                            color = Amber500.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Log in if needed, then go to an Order Details page and tap \"Add Order\"",
                                color = Amber500,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        AndroidView(
                            factory = { context ->
                                WebView(context).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.userAgentString = settings.userAgentString?.replace("; wv", "")

                                    val scraperInterface = AmazonScraperInterface { orders ->
                                        Handler(Looper.getMainLooper()).post {
                                            if (orders.isNotEmpty()) {
                                                onOrderSelected(orders.first())
                                            } else {
                                                viewModel.setScrapedOrders(emptyList())
                                            }
                                        }
                                    }
                                    addJavascriptInterface(scraperInterface, "AndroidScraper")

                                    webViewClient = object : WebViewClient() {
                                        // Let Amazon handle all redirects inside the WebView
                                    }

                                    loadUrl("https://www.amazon.in/your-orders/orders")
                                    webViewRef = this
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                AmazonScreenState.SCANNING -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Amber500)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Scanning page for orders...", color = TextSecondary)
                    }
                }

                AmazonScreenState.NO_RESULTS -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("😕", style = MaterialTheme.typography.displayMedium)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Could not find any orders on this page.",
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Make sure you're on the \"Order Details\" page\nand try scanning again.",
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        OutlinedButton(onClick = { viewModel.resetToBrowsing() }) {
                            Text("Go Back to Browser", color = Amber500)
                        }
                    }
                }

                AmazonScreenState.RESULTS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(scrapedOrders) { order ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOrderSelected(order)
                                    },
                                colors = CardDefaults.cardColors(containerColor = DarkCard),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            order.productName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 2
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row {
                                            if (order.price > 0) {
                                                Text(
                                                    "₹${String.format("%.0f", order.price)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Amber500,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(" • ", color = TextMuted)
                                            }
                                            Text(
                                                order.deliveryStatus.ifBlank { "Status unknown" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
