package com.gigabyte.bookstore.presentation.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.ads.AdConfig
import com.gigabyte.bookstore.data.ads.FacebookRewardAdManager
import com.gigabyte.bookstore.ui.theme.GoldenAccent

/**
 * Compact golden Coin pill action for ThemedTopAppBar.
 * Displays real persisted Learning Bonus Coins and opens an optional rewarded video dialog when tapped.
 */
@Composable
fun AppBarBonusCoinAction(
    isAllowed: Boolean = true,
    rewardAmount: Int = 10
) {
    if (!isAllowed || !AdConfig.isAdsEnabled) return

    val context = LocalContext.current
    val app = context.applicationContext as? BanglaAudiobookApp ?: return
    val coinCount by app.appPreferences.learningBonusCoins.collectAsStateWithLifecycle()

    var showBonusDialog by remember { mutableStateOf(false) }
    var isLoadingAd by remember { mutableStateOf(false) }

    Surface(
        onClick = {
            FacebookRewardAdManager.getInstance(context).preloadAd()
            showBonusDialog = true
        },
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFFD54F).copy(alpha = 0.20f),
        border = BorderStroke(1.dp, GoldenAccent.copy(alpha = 0.75f)),
        modifier = Modifier.padding(end = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = "বোনাস কয়েন",
                tint = GoldenAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = coinCount.toString(),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }

    if (showBonusDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoadingAd) showBonusDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.MonetizationOn,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = "দৈনিক লার্নিং বোনাস কয়েন",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "আপনার মোট কয়েন: $coinCount",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "একটি ছোট রিওয়ার্ড ভিডিও দেখে +$rewardAmount লার্নিং বোনাস কয়েন সংগ্রহ করুন (সম্পূর্ণ ঐচ্ছিক)।",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val activity = context.findActivity()
                        if (activity == null) {
                            Toast.makeText(context, "ভিডিও চালু করা যায়নি, আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isLoadingAd = true
                        var earned = false
                        FacebookRewardAdManager.getInstance(context).showAd(
                            activity = activity,
                            onRewardEarned = {
                                earned = true
                                val newTotal = app.appPreferences.addLearningBonusCoins(rewardAmount)
                                Toast.makeText(
                                    context,
                                    "🎉 অভিনন্দন! +$rewardAmount বোনাস কয়েন যুক্ত হয়েছে (মোট: $newTotal)",
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            onClosed = {
                                isLoadingAd = false
                                if (earned) showBonusDialog = false
                            },
                            onError = {
                                isLoadingAd = false
                                Toast.makeText(
                                    context,
                                    "এই মুহূর্তে বিজ্ঞাপন প্রস্তুত নয়। কিছুক্ষণ পর আবার চেষ্টা করুন।",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    },
                    enabled = !isLoadingAd,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isLoadingAd) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("লোড হচ্ছে...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+$rewardAmount কয়েন নিন", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBonusDialog = false },
                    enabled = !isLoadingAd
                ) {
                    Text("বন্ধ করুন")
                }
            }
        )
    }
}
