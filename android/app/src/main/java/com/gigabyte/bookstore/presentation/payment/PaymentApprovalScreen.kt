package com.gigabyte.bookstore.presentation.payment

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.gigabyte.bookstore.presentation.components.ThemedTopAppBar
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gigabyte.bookstore.BanglaAudiobookApp
import com.gigabyte.bookstore.data.models.CourseUnlockPolicy
import com.gigabyte.bookstore.data.models.LiveTranslatePolicy
import com.gigabyte.bookstore.data.models.PaymentRequest
import com.gigabyte.bookstore.data.repository.UserRepository
import com.gigabyte.bookstore.data.util.SmsVerificationHelper
import com.gigabyte.bookstore.data.util.SmsVerificationResult
import kotlinx.coroutines.launch

enum class PaymentFilter(val label: String) {
    ALL("সব (All)"),
    PENDING("অপেক্ষমাণ (Pending)"),
    APPROVED("অনুমোদিত (Approved)"),
    REJECTED("বাতিল (Rejected)")
}

fun getPaymentPackageLabel(packageType: String): String {
    return when (packageType) {
        "english_course" -> "🗣️ স্পোকেন ইংলিশ (৳১০০)"
        "quran_course" -> "📖 সহজে কুরআন শিক্ষা (৳১০০)"
        "regional_course" -> "🇧🇩 বিভাগীয় আঞ্চলিক ভাষা (৳১০০)"
        "japanese_course" -> "🇯🇵 জাপানিজ স্পোকেন (৳১০০)"
        "urdu_course" -> "🇵🇰 উর্দু স্পোকেন (৳১০০)"
        "hindi_course" -> "🇮🇳 হিন্দি স্পোকেন (৳১০০)"
        "german_course" -> "🇩🇪 জার্মান স্পোকেন (৳১০০)"
        "chinese_course" -> "🇨🇳 চাইনিজ স্পোকেন (৳১০০)"
        "arabic_course" -> "🇸🇦 আরবি স্পোকেন (৳১০০)"
        "korean_course" -> "🇰🇷 কোরিয়ান স্পোকেন (৳১০০)"
        "mega_bundle" -> "⭐ মেগা বান্ডেল (৩টি কোর্স - ৳২৫০)"
        else -> "📚 অডিওবুক বান্ডেল (৳১০০)"
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentApprovalScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as BanglaAudiobookApp
    val userRepository = remember { UserRepository(context.applicationContext as Application, app.appPreferences) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val isAdmin by app.appPreferences.isAdmin.collectAsStateWithLifecycle()
    val courseUnlockMode by app.appPreferences.courseUnlockMode.collectAsStateWithLifecycle()
    val allowRewardAdUnlock by app.appPreferences.allowRewardAdUnlock.collectAsStateWithLifecycle()
    val adminEmail by app.appPreferences.userEmail.collectAsStateWithLifecycle()
    var isUpdatingPolicy by remember { mutableStateOf(false) }
    val liveTranslateAccessMode by app.appPreferences.liveTranslateAccessMode.collectAsStateWithLifecycle()
    val liveTranslateTrialDays by app.appPreferences.liveTranslateTrialDays.collectAsStateWithLifecycle()
    val liveTranslateAllowAds by app.appPreferences.liveTranslateAllowAds.collectAsStateWithLifecycle()
    var isUpdatingLiveTranslatePolicy by remember { mutableStateOf(false) }

    if (!isAdmin) {
        Scaffold(
            topBar = {
                ThemedTopAppBar(
                    title = { Text("অননুমোদিত অ্যাক্সেস") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "ফিরে যান"
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "অ্যাক্সেস সংরক্ষিত",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "এই পেজটি শুধুমাত্র অ্যাডমিনদের জন্য নির্ধারিত।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onNavigateBack) {
                        Text("ফিরে যান")
                    }
                }
            }
        }
        return
    }

    var requests by remember { mutableStateOf<List<PaymentRequest>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isProcessingAction by remember { mutableStateOf(false) }

    var selectedFilter by remember { mutableStateOf(PaymentFilter.PENDING) }
    var searchQuery by remember { mutableStateOf("") }

    // Dialog states
    var requestToApprove by remember { mutableStateOf<PaymentRequest?>(null) }
    var requestToReject by remember { mutableStateOf<PaymentRequest?>(null) }
    var rejectionReasonInput by remember { mutableStateOf("") }
    var emailToAdjustBalance by remember { mutableStateOf<String?>(null) }
    var showDirectEmailAdjustDialog by remember { mutableStateOf(false) }
    var directEmailInput by remember { mutableStateOf("") }
    var showPaymentNumbersDialog by remember { mutableStateOf(false) }

    // SMS Verification State
    var activeVerificationResult by remember { mutableStateOf<SmsVerificationResult?>(null) }
    var verifyingRequest by remember { mutableStateOf<PaymentRequest?>(null) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            verifyingRequest?.let { req ->
                activeVerificationResult = SmsVerificationHelper.verifyTransaction(context, req.transactionId, req.amount)
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("ইনবক্স থেকে এসএমএস যাচাই করতে READ_SMS পারমিশন প্রয়োজন।")
            }
        }
    }

    fun performSmsCheck(req: PaymentRequest) {
        verifyingRequest = req
        if (SmsVerificationHelper.hasSmsPermission(context)) {
            activeVerificationResult = SmsVerificationHelper.verifyTransaction(context, req.transactionId, req.amount)
        } else {
            smsPermissionLauncher.launch(android.Manifest.permission.READ_SMS)
        }
    }

    fun loadRequests() {
        scope.launch {
            isLoading = true
            errorMessage = null
            val result = userRepository.getAllPaymentRequests()
            result.onSuccess { list ->
                requests = list
                isLoading = false
            }.onFailure { ex ->
                errorMessage = ex.localizedMessage ?: "অনুরোধ লোড করতে ব্যর্থ হয়েছে"
                isLoading = false
            }
        }
    }

    LaunchedEffect(isAdmin) {
        if (isAdmin) {
            loadRequests()
        }
    }

    // Filtered requests
    val filteredRequests = remember(requests, selectedFilter, searchQuery) {
        requests.filter { req ->
            val matchesFilter = when (selectedFilter) {
                PaymentFilter.ALL -> true
                PaymentFilter.PENDING -> req.status.equals("pending", ignoreCase = true)
                PaymentFilter.APPROVED -> req.status.equals("approved", ignoreCase = true)
                PaymentFilter.REJECTED -> req.status.equals("rejected", ignoreCase = true)
            }
            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                req.email.contains(searchQuery.trim(), ignoreCase = true) ||
                        req.transactionId.contains(searchQuery.trim(), ignoreCase = true) ||
                        req.method.contains(searchQuery.trim(), ignoreCase = true)
            }
            matchesFilter && matchesSearch
        }
    }

    // Statistics
    val pendingCount = remember(requests) { requests.count { it.status.equals("pending", ignoreCase = true) } }
    val approvedCount = remember(requests) { requests.count { it.status.equals("approved", ignoreCase = true) } }
    val totalApprovedAmount = remember(requests) {
        requests.filter { it.status.equals("approved", ignoreCase = true) }.sumOf { it.amount }
    }

    // Group requests by normalized Transaction ID to detect duplicates across users (ignore blank legacy IDs)
    val duplicateTrxMap = remember(requests) {
        requests
            .filter { it.transactionId.isNotBlank() }
            .groupBy { it.transactionId.trim().replace("\\s+".toRegex(), "").uppercase() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ThemedTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "পেমেন্ট অনুমোদন",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                        )
                        Text(
                            text = "Payment Request Management",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "ফিরে যান"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPaymentNumbersDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = "পেমেন্ট নম্বর ও মার্চেন্ট লিংক",
                            tint = Color(0xFF6EE7B7)
                        )
                    }
                    IconButton(
                        onClick = {
                            directEmailInput = ""
                            showDirectEmailAdjustDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "ব্যালেন্স সংশোধন",
                            tint = Color(0xFFFFD54F)
                        )
                    }
                    IconButton(
                        onClick = { loadRequests() },
                        enabled = !isLoading && !isProcessingAction
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "রিফ্রেশ করুন"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            // 1. KPI Summary Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "অপেক্ষমাণ (Pending)",
                    value = "$pendingCount টি",
                    color = Color(0xFFF59E0B),
                    icon = Icons.Default.HourglassEmpty
                )
                KpiCard(
                    title = "অনুমোদিত (Approved)",
                    value = "$approvedCount টি",
                    color = Color(0xFF10B981),
                    icon = Icons.Default.CheckCircle
                )
                KpiCard(
                    title = "মোট সংগৃহীত (Revenue)",
                    value = "৳ ${"%.2f".format(totalApprovedAmount)}",
                    color = MaterialTheme.colorScheme.primary,
                    icon = Icons.Default.AccountBalanceWallet
                )
            }

            // Admin Course Unlock Policy Banner
            AdminCoursePolicyCard(
                unlockMode = courseUnlockMode,
                allowRewardAd = allowRewardAdUnlock,
                isUpdating = isUpdatingPolicy,
                onTogglePolicy = { newMode, allowAds ->
                    scope.launch {
                        isUpdatingPolicy = true
                        val res = userRepository.updateCourseUnlockPolicy(
                            unlockMode = newMode,
                            allowRewardedAdUnlock = allowAds,
                            rewardUnlockHours = 24,
                            adminEmail = adminEmail
                        )
                        isUpdatingPolicy = false
                        res.onSuccess {
                            snackbarHostState.showSnackbar(
                                if (allowAds) "বিজ্ঞাপন ও পেইড উভয় মোড ফায়ারবেসে সফলভাবে সক্রিয় হয়েছে!"
                                else "শুধুমাত্র পেইড ইউজার মোড ফায়ারবেসে সফলভাবে সক্রিয় হয়েছে!"
                            )
                        }.onFailure { ex ->
                            snackbarHostState.showSnackbar("পলিসি আপডেটে ত্রুটি: ${ex.localizedMessage}")
                        }
                    }
                }
            )

            // Admin Live Translate Policy Banner (Controlled via Admin Panel)
            AdminLiveTranslatePolicyCard(
                accessMode = liveTranslateAccessMode,
                trialDays = liveTranslateTrialDays,
                allowAds = liveTranslateAllowAds,
                isUpdating = isUpdatingLiveTranslatePolicy,
                onSavePolicy = { newMode, newDays, newAllowAds ->
                    scope.launch {
                        isUpdatingLiveTranslatePolicy = true
                        val res = userRepository.updateLiveTranslatePolicy(
                            accessMode = newMode,
                            trialDays = newDays,
                            allowAdsDuringTrial = newAllowAds,
                            adminEmail = adminEmail
                        )
                        isUpdatingLiveTranslatePolicy = false
                        res.onSuccess {
                            snackbarHostState.showSnackbar(
                                "লাইভ ট্রান্সলেট পলিসি ফায়ারবেসে সফলভাবে আপডেট হয়েছে!"
                            )
                        }.onFailure { ex ->
                            snackbarHostState.showSnackbar("লাইভ ট্রান্সলেট পলিসি আপডেটে ত্রুটি: ${ex.localizedMessage}")
                        }
                    }
                }
            )

            // 2. Search Box
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("ইমেইল বা ট্রানজেকশন আইডি দিয়ে খুঁজুন...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "মুছুন",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // 3. Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentFilter.values().forEach { filter ->
                    val isSelected = selectedFilter == filter
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = filter },
                        label = {
                            val badgeCount = when (filter) {
                                PaymentFilter.ALL -> requests.size
                                PaymentFilter.PENDING -> pendingCount
                                PaymentFilter.APPROVED -> approvedCount
                                PaymentFilter.REJECTED -> requests.count { it.status.equals("rejected", ignoreCase = true) }
                            }
                            Text("${filter.label} ($badgeCount)", fontSize = 12.sp)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            // 4. Content Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                if (isLoading) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "অনুরোধ তালিকা লোড হচ্ছে...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (errorMessage != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage ?: "",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { loadRequests() }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("পুনরায় চেষ্টা করুন")
                        }
                    }
                } else if (filteredRequests.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "কোন পেমেন্ট অনুরোধ পাওয়া যায়নি",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "অন্য ফিল্টার নির্বাচন করুন বা ট্রানজেকশন অনুসন্ধান করুন",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredRequests, key = { it.id }) { req ->
                            val normalizedTrx = req.transactionId.trim().replace("\\s+".toRegex(), "").uppercase()
                            val duplicateList = duplicateTrxMap[normalizedTrx] ?: emptyList()

                            PaymentRequestCard(
                                request = req,
                                duplicateRequests = duplicateList,
                                isProcessing = isProcessingAction,
                                onCopyTrx = { trx ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Transaction ID", trx))
                                    scope.launch {
                                        snackbarHostState.showSnackbar("ট্রানজেকশন আইডি কপি করা হয়েছে: $trx")
                                    }
                                },
                                onApproveClick = {
                                    requestToApprove = req
                                },
                                onRejectClick = {
                                    rejectionReasonInput = ""
                                    requestToReject = req
                                },
                                onVerifySmsClick = {
                                    performSmsCheck(req)
                                },
                                onAdjustBalanceClick = { email ->
                                    emailToAdjustBalance = email
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Approve Confirmation Dialog
    if (requestToApprove != null) {
        val req = requestToApprove!!
        AlertDialog(
            onDismissRequest = { if (!isProcessingAction) requestToApprove = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(text = "পেমেন্ট অনুমোদন নিশ্চিতকরণ", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "আপনি কি এই পেমেন্ট অনুরোধটি অনুমোদন করতে চান?",
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ব্যবহারকারী: ${req.email}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("প্যাকেজ: ${getPaymentPackageLabel(req.packageType)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("মাধ্যম: ${req.method}", fontSize = 12.sp)
                            Text("ট্রানজেকশন আইডি: ${req.transactionId}", fontSize = 12.sp)
                            Text("টাকার পরিমাণ: ৳ ${"%.2f".format(req.amount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                    }

                    val normalizedReqTrx = req.transactionId.trim().replace("\\s+".toRegex(), "").uppercase()
                    val dupes = duplicateTrxMap[normalizedReqTrx] ?: emptyList()
                    if (dupes.size > 1) {
                        val hasApproved = dupes.any { it.id != req.id && it.status.equals("approved", ignoreCase = true) }
                        Surface(
                            color = Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = if (hasApproved) "🚨 মারাত্মক সতর্কতা: এই TrxID ইতিমধ্যে অন্য অ্যাকাউন্টে অনুমোদিত হয়েছে! পুনরায় অনুমোদন করলে জালিয়াতি হবে।" else "⚠️ সতর্কতা: এই Transaction ID-টি আরও ${dupes.size - 1} জন ব্যবহারকারী সাবমিট করেছেন! একই ট্রানজেকশন একাধিকবার অনুমোদন করবেন না।",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB91C1C)
                                )
                            }
                        }
                    }

                    Text(
                        text = "অনুমোদনের পর ব্যবহারকারী '${getPaymentPackageLabel(req.packageType)}' অ্যাক্সেস পাবেন এবং ব্যালেন্স ও প্রযোজ্য রেফারেল বোনাস জমা হবে।",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentReq = req
                        requestToApprove = null
                        isProcessingAction = true
                        scope.launch {
                            val res = userRepository.approvePaymentRequest(
                                requestId = currentReq.id,
                                userEmail = currentReq.email,
                                amount = currentReq.amount
                            )
                            isProcessingAction = false
                            res.onSuccess {
                                snackbarHostState.showSnackbar("পেমেন্ট সফলভাবে অনুমোদন করা হয়েছে (${currentReq.email})")
                                loadRequests()
                            }.onFailure { ex ->
                                snackbarHostState.showSnackbar("অনুমোদনে ত্রুটি: ${ex.localizedMessage}")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    enabled = !isProcessingAction
                ) {
                    Text("হ্যাঁ, অনুমোদন করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { requestToApprove = null },
                    enabled = !isProcessingAction
                ) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Reject Confirmation Dialog
    if (requestToReject != null) {
        val req = requestToReject!!
        AlertDialog(
            onDismissRequest = { if (!isProcessingAction) requestToReject = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Cancel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(text = "অনুরোধ প্রত্যাখ্যান করুন", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "আপনি কি নিশ্চিত যে আপনি এই অনুরোধটি প্রত্যাখ্যান করতে চান?",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = rejectionReasonInput,
                        onValueChange = { rejectionReasonInput = it },
                        label = { Text("প্রত্যাখ্যানের কারণ (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: অবৈধ ট্রানজেকশন আইডি") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val currentReq = req
                        val reason = rejectionReasonInput
                        requestToReject = null
                        isProcessingAction = true
                        scope.launch {
                            val res = userRepository.rejectPaymentRequest(
                                requestId = currentReq.id,
                                reason = reason
                            )
                            isProcessingAction = false
                            res.onSuccess {
                                snackbarHostState.showSnackbar("অনুরোধ প্রত্যাখ্যান করা হয়েছে (${currentReq.email})")
                                loadRequests()
                            }.onFailure { ex ->
                                snackbarHostState.showSnackbar("ত্রুটি: ${ex.localizedMessage}")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    enabled = !isProcessingAction
                ) {
                    Text("প্রত্যাখ্যান করুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { requestToReject = null },
                    enabled = !isProcessingAction
                ) {
                    Text("ফিরে যান")
                }
            }
        )
    }

    // SMS Verification Result Dialog
    if (activeVerificationResult != null && verifyingRequest != null) {
        val result = activeVerificationResult!!
        val req = verifyingRequest!!
        AlertDialog(
            onDismissRequest = {
                activeVerificationResult = null
                verifyingRequest = null
            },
            icon = {
                Icon(
                    imageVector = if (result.isFound) {
                        if (result.isAmountMatching == false) Icons.Default.Warning else Icons.Default.CheckCircle
                    } else Icons.Default.Cancel,
                    contentDescription = null,
                    tint = if (result.isFound) {
                        if (result.isAmountMatching == false) Color(0xFFF59E0B) else Color(0xFF10B981)
                    } else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (result.isFound) "ইনবক্সে এসএমএস পাওয়া গেছে!" else "এসএমএস পাওয়া যায়নি",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (result.isFound) {
                        Surface(
                            color = if (result.isAmountMatching == false) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (result.isAmountMatching == false) Color(0xFFF59E0B) else Color(0xFF10B981)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = if (result.isAmountMatching == false) "⚠️ টাকার পরিমাণে অমিল!" else "✅ ট্রানজেকশন মিলেছে",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = if (result.isAmountMatching == false) Color(0xFFB45309) else Color(0xFF047857)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "প্রেরক (Sender): ${result.sender}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "প্রাপ্তির সময়: ${result.date}",
                                    fontSize = 11.5.sp,
                                    color = Color.Black.copy(alpha = 0.6f)
                                )
                                if (result.extractedAmount != null) {
                                    Text(
                                        text = "এসএমএসে প্রাপ্ত টাকা: ৳${"%.2f".format(result.extractedAmount)} (রিকোয়েস্টে: ৳${"%.2f".format(result.expectedAmount)})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (result.isAmountMatching == false) Color(0xFFB45309) else Color(0xFF047857)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "আসল এসএমএস (SMS Body):",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = result.body,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = result.errorMessage ?: "ইনবক্সে '${req.transactionId}' ট্রানজেকশন আইডির কোনো এসএমএস নেই।",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "পরামর্শ: নিশ্চিত করুন যে বিকাশ/নগদ এর নোটিফিকেশন এসএমএস এই ফোনে এসেছে এবং ব্যবহারকারী সঠিক TrxID দিয়েছে।",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (result.isFound) {
                    Button(
                        onClick = {
                            activeVerificationResult = null
                            requestToApprove = req
                            verifyingRequest = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("অনুমোদনে যান")
                    }
                } else {
                    Button(
                        onClick = {
                            activeVerificationResult = null
                            verifyingRequest = null
                        }
                    ) {
                        Text("ঠিক আছে")
                    }
                }
            },
            dismissButton = {
                if (result.isFound) {
                    TextButton(
                        onClick = {
                            activeVerificationResult = null
                            verifyingRequest = null
                        }
                    ) {
                        Text("বন্ধ করুন")
                    }
                }
            }
        )
    }

    // Direct Email Balance Adjustment Input Dialog
    if (showDirectEmailAdjustDialog) {
        AlertDialog(
            onDismissRequest = { showDirectEmailAdjustDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text("ব্যালেন্স সংশোধন", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "যে ব্যবহারকারীর ওয়ালেট ব্যালেন্স সংশোধন করতে চান তার ইমেইল ঠিকানা দিন:",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = directEmailInput,
                        onValueChange = { directEmailInput = it },
                        placeholder = { Text("user@example.com") },
                        label = { Text("ইউজারের ইমেইল") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = directEmailInput.trim().lowercase()
                        if (trimmed.isNotBlank()) {
                            showDirectEmailAdjustDialog = false
                            emailToAdjustBalance = trimmed
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                    enabled = directEmailInput.trim().isNotBlank()
                ) {
                    Text("খুঁজুন ও সংশোধন করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDirectEmailAdjustDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Adjust User Balance Dialog
    if (emailToAdjustBalance != null) {
        AdjustUserBalanceDialog(
            userEmail = emailToAdjustBalance!!,
            userRepository = userRepository,
            onDismiss = { emailToAdjustBalance = null },
            onBalanceUpdated = { targetEmail, newBal ->
                emailToAdjustBalance = null
                scope.launch {
                    snackbarHostState.showSnackbar("$targetEmail এর ওয়ালেট ব্যালেন্স ৳ ${"%.2f".format(newBal)} সফলভাবে সেট করা হয়েছে")
                }
            }
        )
    }

    // Admin Payment Numbers & Merchant Links Settings Dialog
    if (showPaymentNumbersDialog) {
        AdminPaymentNumbersDialog(
            userRepository = userRepository,
            adminEmail = adminEmail,
            onDismiss = { showPaymentNumbersDialog = false },
            onSaved = {
                showPaymentNumbersDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("বিকাশ, নগদ ও রকেট নম্বর ও মার্চেন্ট সেটিংস সফলভাবে আপডেট হয়েছে!")
                }
            }
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.width(150.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = value,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PaymentRequestCard(
    request: PaymentRequest,
    duplicateRequests: List<PaymentRequest> = emptyList(),
    isProcessing: Boolean,
    onCopyTrx: (String) -> Unit,
    onApproveClick: () -> Unit,
    onRejectClick: () -> Unit,
    onVerifySmsClick: () -> Unit,
    onAdjustBalanceClick: ((String) -> Unit)? = null
) {
    val methodColor = when (request.method.lowercase()) {
        "bkash" -> Color(0xFFE2136E)
        "nagad" -> Color(0xFFFA6400)
        "rocket" -> Color(0xFF8C3494)
        else -> MaterialTheme.colorScheme.primary
    }

    val isPending = request.status.equals("pending", ignoreCase = true)
    val isApproved = request.status.equals("approved", ignoreCase = true)
    val isRejected = request.status.equals("rejected", ignoreCase = true)

    val statusColor = when {
        isApproved -> Color(0xFF10B981)
        isRejected -> MaterialTheme.colorScheme.error
        else -> Color(0xFFF59E0B)
    }

    val statusText = when {
        isApproved -> "অনুমোদিত"
        isRejected -> "বাতিল"
        else -> "অপেক্ষমাণ"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Method + Amount + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Method Badge
                Surface(
                    color = methodColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(methodColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = request.method.ifBlank { "Manual" },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = methodColor
                        )
                    }
                }

                // Amount
                Text(
                    text = "৳ ${"%.2f".format(request.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Status Badge
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                isApproved -> Icons.Default.CheckCircle
                                isRejected -> Icons.Default.Cancel
                                else -> Icons.Default.HourglassEmpty
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // User Email Row + Adjust Balance Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = request.email.ifBlank { "অজ্ঞাত ব্যবহারকারী" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onAdjustBalanceClick != null && request.email.isNotBlank()) {
                    Surface(
                        color = Color(0xFFD97706).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onAdjustBalanceClick(request.email) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ব্যালেন্স ঠিক করুন",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD97706)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Package Badge
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "কোর্স: ${getPaymentPackageLabel(request.packageType)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Transaction ID with Copy Button
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ট্রানজেকশন আইডি (TrxID)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = request.transactionId.ifBlank { "N/A" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { onCopyTrx(request.transactionId) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "কপি করুন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        FilledTonalButton(
                            onClick = onVerifySmsClick,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color(0xFF0284C7).copy(alpha = 0.15f),
                                contentColor = Color(0xFF0284C7)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "এসএমএস চেক",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val duplicateCount = duplicateRequests.size
            if (duplicateCount > 1) {
                val hasAlreadyApprovedOther = duplicateRequests.any { it.id != request.id && it.status.equals("approved", ignoreCase = true) }
                val otherEmails = duplicateRequests.filter { it.id != request.id }.map { it.email }.distinct()

                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = Color(0xFFFEE2E2),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasAlreadyApprovedOther) "🚨 জালিয়াতি সতর্কতা: TrxID ইতিমধ্যে অনুমোদিত!" else "⚠️ সতর্কতা: একই TrxID মোট $duplicateCount বার ব্যবহৃত!",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFFB91C1C)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "অন্যান্য ইউজার: ${otherEmails.joinToString(", ")}",
                            fontSize = 11.sp,
                            color = Color(0xFF7F1D1D)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Timestamps and Device ID
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = request.submittedAt.ifBlank { "তারিখ নেই" },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (request.deviceId.isNotBlank()) {
                    Text(
                        text = "ডিভাইস: ${request.deviceId.take(8)}...",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            // Reviewed details if available
            if (request.reviewedAt.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "যাচাই করা হয়েছে: ${request.reviewedAt}" + if (request.rejectionReason.isNotBlank()) " (${request.rejectionReason})" else "",
                    fontSize = 11.sp,
                    color = statusColor.copy(alpha = 0.85f)
                )
            }

            // Action Buttons (for pending status)
            if (isPending) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Approve Button
                    Button(
                        onClick = onApproveClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessing,
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("অনুমোদন", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    // Reject Button
                    OutlinedButton(
                        onClick = onRejectClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(10.dp),
                        enabled = !isProcessing,
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("বাতিল", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCoursePolicyCard(
    unlockMode: String,
    allowRewardAd: Boolean,
    isUpdating: Boolean,
    onTogglePolicy: (String, Boolean) -> Unit
) {
    val isPaidOnly = unlockMode == CourseUnlockPolicy.MODE_PAID_ONLY || !allowRewardAd

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPaidOnly) Color(0xFFFEF3C7) else Color(0xFFECFDF5)
        ),
        border = BorderStroke(
            1.5.dp,
            if (isPaidOnly) Color(0xFFF59E0B) else Color(0xFF10B981)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPaidOnly) Icons.Default.Lock else Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = if (isPaidOnly) Color(0xFFB45309) else Color(0xFF047857),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "কোর্স আনলক পলিসি (Firebase Remote)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaidOnly) Color(0xFF78350F) else Color(0xFF064E3B)
                    )
                }

                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = if (isPaidOnly) Color(0xFFB45309) else Color(0xFF047857)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (isPaidOnly) {
                    "🔒 বর্তমান মোড: শুধুমাত্র পেইড ইউজার (Paid Only)। ট্রায়াল ইউজাররা বিজ্ঞাপন দেখে মডিউল আনলক করতে পারবে না।"
                } else {
                    "🎬 বর্তমান মোড: বিজ্ঞাপন ও পেইড উভয়ই চালু। ট্রায়াল ইউজাররা ভিডিও অ্যাড দেখে ২৪ ঘণ্টা আনলক করতে পারবে।"
                },
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = if (isPaidOnly) Color(0xFF92400E) else Color(0xFF065F46)
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Button 1: Ad + Paid
                Button(
                    onClick = {
                        if (!isUpdating && isPaidOnly) {
                            onTogglePolicy(CourseUnlockPolicy.MODE_AD_AND_PAID, true)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isPaidOnly) Color(0xFF047857) else Color(0xFFE5E7EB),
                        contentColor = if (!isPaidOnly) Color.White else Color(0xFF374151)
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                ) {
                    Text(
                        text = if (!isPaidOnly) "✓ বিজ্ঞাপন চালু" else "বিজ্ঞাপন চালু করুন",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Button 2: Paid Only
                Button(
                    onClick = {
                        if (!isUpdating && !isPaidOnly) {
                            onTogglePolicy(CourseUnlockPolicy.MODE_PAID_ONLY, false)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPaidOnly) Color(0xFFB45309) else Color(0xFFE5E7EB),
                        contentColor = if (isPaidOnly) Color.White else Color(0xFF374151)
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                ) {
                    Text(
                        text = if (isPaidOnly) "✓ শুধু পেইড সক্রিয়" else "শুধু পেইড সেট করুন",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminLiveTranslatePolicyCard(
    accessMode: String,
    trialDays: Int,
    allowAds: Boolean,
    isUpdating: Boolean,
    onSavePolicy: (String, Int, Boolean) -> Unit
) {
    var selectedMode by remember(accessMode) { mutableStateOf(accessMode) }
    var selectedDays by remember(trialDays) { mutableStateOf(trialDays) }
    var selectedAllowAds by remember(allowAds) { mutableStateOf(allowAds) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = when (selectedMode) {
                LiveTranslatePolicy.MODE_PAID_ONLY -> Color(0xFFFEF2F2)
                LiveTranslatePolicy.MODE_FREE_FOR_ALL -> Color(0xFFEFF6FF)
                else -> Color(0xFFF0FDF4)
            }
        ),
        border = BorderStroke(
            1.5.dp,
            when (selectedMode) {
                LiveTranslatePolicy.MODE_PAID_ONLY -> Color(0xFFEF4444)
                LiveTranslatePolicy.MODE_FREE_FOR_ALL -> Color(0xFF3B82F6)
                else -> Color(0xFF10B981)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = null,
                        tint = when (selectedMode) {
                            LiveTranslatePolicy.MODE_PAID_ONLY -> Color(0xFFDC2626)
                            LiveTranslatePolicy.MODE_FREE_FOR_ALL -> Color(0xFF2563EB)
                            else -> Color(0xFF059669)
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "লাইভ ট্রান্সলেট এডমিন পলিসি (Firebase Remote)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (selectedMode) {
                            LiveTranslatePolicy.MODE_PAID_ONLY -> Color(0xFF991B1B)
                            LiveTranslatePolicy.MODE_FREE_FOR_ALL -> Color(0xFF1E40AF)
                            else -> Color(0xFF065F46)
                        }
                    )
                }

                if (isUpdating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF059669)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = when (selectedMode) {
                    LiveTranslatePolicy.MODE_PAID_ONLY -> "🔒 বর্তমান মোড: শুধু পেইড ইউজার। কোনো ফ্রি ট্রায়াল নেই।"
                    LiveTranslatePolicy.MODE_FREE_FOR_ALL -> "🌍 বর্তমান মোড: সবার জন্য উন্মুক্ত (অ্যাড সহ)।"
                    else -> "🎁 বর্তমান মোড: $selectedDays দিনের ফ্রি ট্রায়াল + মেয়াদ শেষে কোর্স লক।"
                },
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))

            // 1. Mode Selectors
            Text(
                text = "অ্যাক্সেস মোড নির্ধারণ করুন:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Option A: Trial + Paid
                FilterChip(
                    selected = selectedMode == LiveTranslatePolicy.MODE_TRIAL_AND_PAID,
                    onClick = { selectedMode = LiveTranslatePolicy.MODE_TRIAL_AND_PAID },
                    label = { Text("ফ্রি ট্রায়াল + লক", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f)
                )
                // Option B: Paid Only
                FilterChip(
                    selected = selectedMode == LiveTranslatePolicy.MODE_PAID_ONLY,
                    onClick = { selectedMode = LiveTranslatePolicy.MODE_PAID_ONLY },
                    label = { Text("শুধু পেইড", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f)
                )
                // Option C: Free for all
                FilterChip(
                    selected = selectedMode == LiveTranslatePolicy.MODE_FREE_FOR_ALL,
                    onClick = { selectedMode = LiveTranslatePolicy.MODE_FREE_FOR_ALL },
                    label = { Text("সবার জন্য ফ্রি", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Trial Days Selector (if mode is trial_and_paid)
            if (selectedMode == LiveTranslatePolicy.MODE_TRIAL_AND_PAID) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ট্রায়ালের মেয়াদ:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 5, 7).forEach { days ->
                            FilterChip(
                                selected = selectedDays == days,
                                onClick = { selectedDays = days },
                                label = { Text("$days দিন", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 3. Ads Toggle Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ফ্রি ইউজারদের বিজ্ঞাপন দেখান",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ব্যানার ও স্মার্ট ইন্টারস্টিশিয়াল অ্যাড",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = selectedAllowAds,
                    onCheckedChange = { selectedAllowAds = it }
                )
            }

            Spacer(Modifier.height(10.dp))

            // 4. Save Button
            val hasChanges = selectedMode != accessMode || selectedDays != trialDays || selectedAllowAds != allowAds
            Button(
                onClick = {
                    onSavePolicy(selectedMode, selectedDays, selectedAllowAds)
                },
                enabled = !isUpdating && hasChanges,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isUpdating) "আপডেট হচ্ছে..." else "লাইভ পলিসি সেভ করুন",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AdjustUserBalanceDialog(
    userEmail: String,
    userRepository: UserRepository,
    onDismiss: () -> Unit,
    onBalanceUpdated: (String, Double) -> Unit
) {
    var currentBalance by remember { mutableStateOf<Double?>(null) }
    var inputBalance by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(userEmail) {
        isLoading = true
        val res = userRepository.getUserBalance(userEmail)
        res.onSuccess { bal ->
            currentBalance = bal
            inputBalance = bal.toString()
            isLoading = false
        }.onFailure { ex ->
            errorMessage = ex.localizedMessage ?: "ব্যালেন্স লোড করা যায়নি"
            isLoading = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = Color(0xFFD97706),
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "ইউজার ব্যালেন্স সংশোধন",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ব্যবহারকারী: $userEmail",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("বর্তমান ব্যালেন্স আনা হচ্ছে...", fontSize = 12.sp)
                    }
                } else {
                    Surface(
                        color = Color(0xFFFFFBEB),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বর্তমান ব্যালেন্স:",
                                fontSize = 13.sp,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = "৳ ${"%.2f".format(currentBalance ?: 0.0)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }

                    // Quick 0 Tk reset button
                    OutlinedButton(
                        onClick = { inputBalance = "0.0" },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                    ) {
                        Icon(imageVector = Icons.Default.RotateLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ব্যালেন্স ০.০০ টাকা করুন (Reset to 0)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = inputBalance,
                        onValueChange = { inputBalance = it },
                        label = { Text("নতুন ব্যালেন্স (টাকা)") },
                        placeholder = { Text("0.0") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetBal = inputBalance.toDoubleOrNull()
                    if (targetBal != null && targetBal >= 0.0) {
                        isSaving = true
                        scope.launch {
                            val res = userRepository.updateUserBalance(userEmail, targetBal)
                            isSaving = false
                            res.onSuccess {
                                onBalanceUpdated(userEmail, targetBal)
                            }.onFailure { ex ->
                                errorMessage = ex.localizedMessage ?: "আপডেট ব্যর্থ হয়েছে"
                            }
                        }
                    } else {
                        errorMessage = "অনুগ্রহ করে একটি সঠিক টাকার অঙ্ক দিন"
                    }
                },
                enabled = !isLoading && !isSaving && inputBalance.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White)
                } else {
                    Text("সংরক্ষণ করুন")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
private fun AdminPaymentNumbersDialog(
    userRepository: UserRepository,
    adminEmail: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var bkashNumber by remember { mutableStateOf("") }
    var bkashType by remember { mutableStateOf("Personal") }
    var bkashLink by remember { mutableStateOf("") }

    var nagadNumber by remember { mutableStateOf("") }
    var nagadType by remember { mutableStateOf("Personal") }
    var nagadLink by remember { mutableStateOf("") }

    var rocketNumber by remember { mutableStateOf("") }
    var rocketType by remember { mutableStateOf("Personal") }
    var rocketLink by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        isLoading = true
        val config = userRepository.getPaymentNumbers()
        bkashNumber = config.numbers["bKash"] ?: ""
        bkashType = if (config.types["bKash"].equals("Merchant", ignoreCase = true)) "Merchant" else "Personal"
        bkashLink = config.paymentLinks["bKash"] ?: ""

        nagadNumber = config.numbers["Nagad"] ?: ""
        nagadType = if (config.types["Nagad"].equals("Merchant", ignoreCase = true)) "Merchant" else "Personal"
        nagadLink = config.paymentLinks["Nagad"] ?: ""

        rocketNumber = config.numbers["Rocket"] ?: ""
        rocketType = if (config.types["Rocket"].equals("Merchant", ignoreCase = true)) "Merchant" else "Personal"
        rocketLink = config.paymentLinks["Rocket"] ?: ""
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Payments,
                contentDescription = null,
                tint = Color(0xFF059669),
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = "পেমেন্ট নম্বর ও মার্চেন্ট লিংক",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("বর্তমান নম্বর লোড হচ্ছে...", fontSize = 12.5.sp)
                    }
                } else {
                    PaymentMethodConfigSection(
                        providerLabel = "bKash (বিকাশ)",
                        accentColor = Color(0xFFE2136E),
                        number = bkashNumber,
                        onNumberChange = { bkashNumber = it; errorMessage = null },
                        accountType = bkashType,
                        onTypeChange = { bkashType = it; errorMessage = null },
                        paymentLink = bkashLink,
                        onPaymentLinkChange = { bkashLink = it; errorMessage = null }
                    )

                    PaymentMethodConfigSection(
                        providerLabel = "Nagad (নগদ)",
                        accentColor = Color(0xFFF26522),
                        number = nagadNumber,
                        onNumberChange = { nagadNumber = it; errorMessage = null },
                        accountType = nagadType,
                        onTypeChange = { nagadType = it; errorMessage = null },
                        paymentLink = nagadLink,
                        onPaymentLinkChange = { nagadLink = it; errorMessage = null }
                    )

                    PaymentMethodConfigSection(
                        providerLabel = "Rocket (রকেট)",
                        accentColor = Color(0xFF8C3494),
                        number = rocketNumber,
                        onNumberChange = { rocketNumber = it; errorMessage = null },
                        accountType = rocketType,
                        onTypeChange = { rocketType = it; errorMessage = null },
                        paymentLink = rocketLink,
                        onPaymentLinkChange = { rocketLink = it; errorMessage = null }
                    )

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bNum = bkashNumber.trim()
                    val nNum = nagadNumber.trim()
                    val rNum = rocketNumber.trim()
                    val bUrl = bkashLink.trim()
                    val nUrl = nagadLink.trim()
                    val rUrl = rocketLink.trim()

                    if (bNum.isBlank() || nNum.isBlank() || rNum.isBlank()) {
                        errorMessage = "বিকাশ, নগদ ও রকেটের তিনটি নম্বরই পূরণ করুন।"
                        return@Button
                    }
                    if (bkashType == "Merchant" && !(bUrl.startsWith("https://") || bUrl.startsWith("http://"))) {
                        errorMessage = "বিকাশ Merchant-এর জন্য সঠিক পেমেন্ট লিংক (https://...) দিন।"
                        return@Button
                    }
                    if (nagadType == "Merchant" && !(nUrl.startsWith("https://") || nUrl.startsWith("http://"))) {
                        errorMessage = "নগদ Merchant-এর জন্য সঠিক পেমেন্ট লিংক (https://...) দিন।"
                        return@Button
                    }
                    if (rocketType == "Merchant" && !(rUrl.startsWith("https://") || rUrl.startsWith("http://"))) {
                        errorMessage = "রকেট Merchant-এর জন্য সঠিক পেমেন্ট লিংক (https://...) দিন।"
                        return@Button
                    }

                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val res = userRepository.updatePaymentNumbers(
                            bkash = bNum,
                            bkashType = bkashType,
                            bkashPaymentLink = bUrl,
                            nagad = nNum,
                            nagadType = nagadType,
                            nagadPaymentLink = nUrl,
                            rocket = rNum,
                            rocketType = rocketType,
                            rocketPaymentLink = rUrl,
                            adminEmail = adminEmail
                        )
                        isSaving = false
                        res.onSuccess {
                            onSaved()
                        }.onFailure { ex ->
                            errorMessage = ex.localizedMessage ?: "আপডেট করতে সমস্যা হয়েছে"
                        }
                    }
                },
                enabled = !isLoading && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
private fun PaymentMethodConfigSection(
    providerLabel: String,
    accentColor: Color,
    number: String,
    onNumberChange: (String) -> Unit,
    accountType: String,
    onTypeChange: (String) -> Unit,
    paymentLink: String,
    onPaymentLinkChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = providerLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = accentColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Personal", "Merchant").forEach { typeOption ->
                        FilterChip(
                            selected = accountType.equals(typeOption, ignoreCase = true),
                            onClick = { onTypeChange(typeOption) },
                            label = {
                                Text(
                                    text = typeOption,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = accentColor
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = number,
                onValueChange = onNumberChange,
                label = { Text("$providerLabel নম্বর") },
                placeholder = { Text("01XXXXXXXXX") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            )

            AnimatedVisibility(visible = accountType.equals("Merchant", ignoreCase = true)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = paymentLink,
                        onValueChange = onPaymentLinkChange,
                        label = { Text("মার্চেন্ট পেমেন্ট লিংক (URL) *") },
                        placeholder = { Text("https://.../?amount={amount}&email={email}") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Text(
                        text = "ঐচ্ছিক প্লেসহোল্ডার: {amount}, {email}, {package}। পেমেন্ট সাকসেস রিডাইরেক্টে অটো-আনলক হবে।",
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
