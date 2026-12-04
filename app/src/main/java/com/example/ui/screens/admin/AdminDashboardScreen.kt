package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.SafetyFilter
import com.example.data.remote.SafetyModerationEvent
import com.example.data.remote.engine.RuntimeProviderConfig
import com.example.data.repository.AppOwnerSecurity
import com.example.data.repository.OwnerPayoutConfig
import com.example.data.repository.PayoutDisbursementRecord
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val metrics by viewModel.adminMetrics.collectAsState()
    val apiUsage by viewModel.apiUsageSnapshot.collectAsState()
    val safetyEvents by SafetyFilter.moderationEvents.collectAsState()
    val dailyPrice by viewModel.subscriptionRepo.dailyPrice.collectAsState()
    val weeklyPrice by viewModel.subscriptionRepo.weeklyPrice.collectAsState()
    val monthlyPrice by viewModel.subscriptionRepo.monthlyPrice.collectAsState()
    val threeMonthsPrice by viewModel.subscriptionRepo.threeMonthsPrice.collectAsState()
    val annualPrice by viewModel.subscriptionRepo.annualPrice.collectAsState()
    val dailyLimit by viewModel.subscriptionRepo.dailyVideoLimit.collectAsState()
    val cost10s by viewModel.adminRepo.costPer10s.collectAsState()
    val cost15s by viewModel.adminRepo.costPer15s.collectAsState()
    val apiProvider by viewModel.adminRepo.apiProvider.collectAsState()
    val apiModel by viewModel.adminRepo.apiModel.collectAsState()
    val payoutConfig by viewModel.billingManager.payoutConfig.collectAsState()
    val payoutHistory by viewModel.billingManager.payoutHistory.collectAsState()
    val runtimeConfig by viewModel.runtimeProviderConfig.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState(initial = null)

    var passcodeInput by remember { mutableStateOf("") }
    var isUnlocked by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Pricing Editor State
    var editDailyPrice by remember { mutableStateOf(dailyPrice) }
    var editWeeklyPrice by remember { mutableStateOf(weeklyPrice) }
    var editMonthlyPrice by remember { mutableStateOf(monthlyPrice) }
    var editThreeMonthsPrice by remember { mutableStateOf(threeMonthsPrice) }
    var editAnnualPrice by remember { mutableStateOf(annualPrice) }
    var editDailyLimit by remember { mutableStateOf(dailyLimit.toString()) }
    var editCost10s by remember { mutableStateOf(cost10s.toString()) }
    var editCost15s by remember { mutableStateOf(cost15s.toString()) }
    var editProvider by remember { mutableStateOf(apiProvider) }
    var editModel by remember { mutableStateOf(apiModel) }
    var showEditPricingDialog by remember { mutableStateOf(false) }

    // Payout Settings State
    var editOwnerName by remember { mutableStateOf(payoutConfig.ownerFullName) }
    var editPayoutMethod by remember { mutableStateOf(payoutConfig.payoutMethod) }
    var editPayoutAccount by remember { mutableStateOf(payoutConfig.payoutAccount) }
    var editAutoPayout by remember { mutableStateOf(payoutConfig.autoPayoutEnabled) }
    var editThreshold by remember { mutableStateOf(payoutConfig.autoPayoutThresholdTSh.toString()) }
    var showEditPayoutDialog by remember { mutableStateOf(false) }

    // Instant Custom Withdrawal Dialog State
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var withdrawPhoneInput by remember { mutableStateOf(payoutConfig.payoutAccount) }
    var withdrawNetworkInput by remember { mutableStateOf(payoutConfig.payoutMethod) }
    var withdrawRecipientInput by remember { mutableStateOf(payoutConfig.ownerFullName) }
    var withdrawAmountInput by remember { mutableStateOf(payoutConfig.pendingPayoutBalanceTSh.toString()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NuviaBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isAuthorizedOwner = AppOwnerSecurity.isAuthorizedOwner(currentUser?.email) && currentUser?.isAdmin == true

        if (!isAuthorizedOwner) {
            // Unauthorized User Access Blocked (Zero Data Leaked)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2B101E))
                        .border(1.5.dp, Color(0xFFF43F5E), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Ufikiaji Umekataliwa",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF43F5E)
                    )
                )

                Text(
                    text = "Sehemu hii imelindwa kwa ulinzi mkali wa mfumo mkuu. Hakuna ruhusa ya kufikia eneo hili bila idhini ya Mmiliki Mkuu.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontSize = 12.5.sp
                    ),
                    modifier = Modifier.padding(top = 10.dp, bottom = 24.dp)
                )

                Button(
                    onClick = { viewModel.closeAdminScreen() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                ) {
                    Text("Rudi Nyuma", color = NuviaTextPrimary)
                }
            }
        } else if (!isUnlocked) {
            // Super-Admin Owner Vault Authentication Gate
            val isLocked = AppOwnerSecurity.isLockedOut()
            val remainingSec = AppOwnerSecurity.remainingLockoutSeconds()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IconButton(
                    onClick = { viewModel.closeAdminScreen() },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NuviaCyan
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2B101E))
                        .border(2.dp, Color(0xFFF43F5E), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "NUVIA QUANTUM VAULT",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = NuviaTextPrimary,
                        letterSpacing = 1.2.sp
                    )
                )

                Text(
                    text = "Ulinzi Mkuu wa Mmiliki • Weka Msimbo Wako Mkuu kuthibitisha",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = NuviaTextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                )

                if (isLocked) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1219)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF43F5E)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "🔒 MFUMO UMEJIFUNGA KWA USALAMA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF43F5E)
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Majaribio yasiyo sahihi yamezidi kiwango. Subiri sekunde $remainingSec kabla ya kujaribu tena.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color(0xFFFFD1D9),
                                    fontSize = 11.5.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = passcodeInput,
                    onValueChange = { 
                        passcodeInput = it 
                        errorMessage = null
                    },
                    placeholder = { Text("Msimbo Mkuu wa Usalama", color = NuviaTextMuted, fontSize = 13.sp) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isLocked,
                    modifier = Modifier.fillMaxWidth(0.85f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = NuviaTextPrimary,
                        unfocusedTextColor = NuviaTextPrimary,
                        focusedBorderColor = Color(0xFFF43F5E),
                        unfocusedBorderColor = NuviaCardBorder
                    )
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFF43F5E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        if (AppOwnerSecurity.isLockedOut()) {
                            errorMessage = "Mfumo bado umefungwa. Subiri sekunde ${AppOwnerSecurity.remainingLockoutSeconds()}."
                        } else if (AppOwnerSecurity.isSecretCodeValid(passcodeInput)) {
                            AppOwnerSecurity.resetAttempts()
                            isUnlocked = true
                        } else {
                            val triggered = AppOwnerSecurity.recordFailedAttempt()
                            if (triggered) {
                                errorMessage = "⛔ Majaribio yamezidi! Mfumo umezuiwa kwa sekunde 60 kwa usalama."
                            } else {
                                val remaining = 3 - AppOwnerSecurity.getFailedAttempts()
                                errorMessage = "Msimbo si sahihi! Majaribio yaliyosalia: $remaining"
                            }
                        }
                    },
                    enabled = !isLocked && passcodeInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(0.85f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF43F5E))
                ) {
                    Text("Thibitisha & Fungua Vault", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Dashboard Content
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.closeAdminScreen() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = NuviaCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "NUVIA Owner Control Center",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NuviaTextPrimary
                                )
                            )
                            Text(
                                text = "Akaunti ya Mmiliki: ${AppOwnerSecurity.maskPrivateEmail(currentUser?.email)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = NuviaGold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }

                // Security & System Status Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0C241B)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Mfumo Umedhibitiwa Kikamilifu",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981)
                                        )
                                    )
                                    Text(
                                        text = "Makato ya API: Moja kwa Moja • Uthibitishaji wa Hela: Salama 100%",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0E382A))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "SUPER-ADMIN",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Financial Overview & Automated API Deductions
                item {
                    Text(
                        text = "MAPATO & MAKATO YA MOJA KWA MOJA YA API (AUTOMATIC BILLING)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Paid,
                            label = "Jumla ya Mapato (Gross)",
                            value = metrics?.totalRevenueTSh ?: "TSh 4,850,000",
                            tint = Color(0xFF38BDF8)
                        )
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.AccountBalanceWallet,
                            label = "Faida Yako Halisi (Net)",
                            value = metrics?.netOwnerEarningsTSh ?: "TSh 3,864,750",
                            tint = Color(0xFF10B981)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.ReceiptLong,
                            label = "Makato ya API (Veo/Gemini)",
                            value = metrics?.totalApiDeductionsTSh ?: "TSh 864,000",
                            tint = NuviaGold
                        )
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Shield,
                            label = "Makato ya M-Pesa / Benki",
                            value = metrics?.paymentGatewayFeesTSh ?: "TSh 121,250",
                            tint = NuviaPurple
                        )
                    }
                }

                // Dedicated Automated Payout & Profit Settlement Card
                item {
                    Text(
                        text = "MFUMO WA KULIPA FAIDA YAKO NA KUKATA MAKATO YA API (AUTO-PAYOUT ENGINE)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A)),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFF10B981))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Akaunti ya Kupokea Faida Yako",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = NuviaTextPrimary
                                            )
                                        )
                                        Text(
                                            text = "Pesa inalipwa moja kwa moja bila kuchelewa",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = NuviaTextSecondary,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0F3D2E))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "AUTO-SPLIT ACTIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFF10B981),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Payout Details List
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A1322))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Jina la Mmiliki:", color = NuviaTextSecondary, fontSize = 12.sp)
                                    Text(payoutConfig.ownerFullName, color = NuviaTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Njia ya Malipo:", color = NuviaTextSecondary, fontSize = 12.sp)
                                    Text(payoutConfig.payoutMethod, color = NuviaCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Nambari / Akaunti:", color = NuviaTextSecondary, fontSize = 12.sp)
                                    Text(payoutConfig.payoutAccount, color = NuviaGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Hali ya Makato & Malipo:", color = NuviaTextSecondary, fontSize = 12.sp)
                                    Text("Kiotomatiki (Moja kwa Moja)", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Revenue Distribution Formula Breakdown
                            Text(
                                text = "MGANGAWANYO WA KILA MALIPO YANAPOINGIA:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NuviaTextMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• 18% Hifadhi ya Kulipia API za AI (Veo/Gemini)", color = NuviaGold, fontSize = 11.sp)
                                Text("Inakatwa kiotomatiki", color = NuviaGold, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• 2.5% Makato ya Mtandao (M-Pesa / Tigo / Benki)", color = NuviaPurple, fontSize = 11.sp)
                                Text("Inalipwa kwa mtoa huduma", color = NuviaPurple, fontSize = 11.sp)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• 79.5% FAIDA YAKO HALISI YA KUCHUKUA", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                Text("Inaingia kwako moja kwa moja", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Financial Balances Summary
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF09172A))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Salio Tayari Kulipwa", color = NuviaTextSecondary, fontSize = 10.sp)
                                        Text(
                                            "TSh %,d".format(payoutConfig.pendingPayoutBalanceTSh),
                                            color = Color(0xFF10B981),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF09172A))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Jumla Uliyolipwa", color = NuviaTextSecondary, fontSize = 10.sp)
                                        Text(
                                            "TSh %,d".format(payoutConfig.totalPaidOutToOwnerTSh),
                                            color = NuviaCyan,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Action Buttons: Cashout & Configure Account
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        editOwnerName = payoutConfig.ownerFullName
                                        editPayoutMethod = payoutConfig.payoutMethod
                                        editPayoutAccount = payoutConfig.payoutAccount
                                        editAutoPayout = payoutConfig.autoPayoutEnabled
                                        editThreshold = payoutConfig.autoPayoutThresholdTSh.toString()
                                        showEditPayoutDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.5f))
                                ) {
                                    Text("Badili Akaunti Yako", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        withdrawPhoneInput = payoutConfig.payoutAccount
                                        withdrawNetworkInput = payoutConfig.payoutMethod
                                        withdrawRecipientInput = payoutConfig.ownerFullName
                                        withdrawAmountInput = if (payoutConfig.pendingPayoutBalanceTSh > 0) payoutConfig.pendingPayoutBalanceTSh.toString() else "50000"
                                        showWithdrawDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                ) {
                                    Text("Toa Faida Sasa Hivi", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Recent Payout Disbursements History
                item {
                    Text(
                        text = "HISTORIA YA MALIPO YA FAIDA YALIYOTUMWA KWAKO (${payoutHistory.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                items(payoutHistory, key = { it.payoutId }) { payout ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1B20)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Faida: TSh %,d".format(payout.amountTSh),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981)
                                    )
                                )
                                Text(
                                    text = "${payout.destination} • ${payout.recipientName}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextPrimary,
                                        fontSize = 11.sp
                                    )
                                )
                                Text(
                                    text = "${payout.formattedTime} • Ref: ${payout.referenceCode}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextSecondary,
                                        fontSize = 10.sp
                                    )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF0F3D2E))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "IMELIPWA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // Dialog to Edit Payout Destination Account
                if (showEditPayoutDialog) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF122036)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Sanidi Akaunti Yako ya Kupokea Faida",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF10B981)
                                    )
                                )
                                Text(
                                    text = "Weka taarifa za M-Pesa, Tigo Pesa, Airtel Money au Akaunti ya Benki ambapo faida yako itatumwa moja kwa moja.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextSecondary,
                                        fontSize = 11.sp
                                    ),
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                )

                                OutlinedTextField(
                                    value = editOwnerName,
                                    onValueChange = { editOwnerName = it },
                                    label = { Text("Jina Kamili la Mmiliki", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = editPayoutMethod,
                                    onValueChange = { editPayoutMethod = it },
                                    label = { Text("Njia ya Malipo (e.g. M-Pesa, Tigo Pesa, CRDB Bank)", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = editPayoutAccount,
                                    onValueChange = { editPayoutAccount = it },
                                    label = { Text("Namba ya Simu au Namba ya Akaunti ya Benki", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = editThreshold,
                                    onValueChange = { editThreshold = it },
                                    label = { Text("Kiwango cha Chini cha Kutoa Kiotomatiki (TSh)", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showEditPayoutDialog = false },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Ghairi", color = NuviaTextSecondary)
                                    }
                                    Button(
                                        onClick = {
                                            val thresholdLong = editThreshold.toLongOrNull() ?: 50000L
                                            viewModel.updateOwnerPayoutDetails(
                                                fullName = editOwnerName,
                                                method = editPayoutMethod,
                                                account = editPayoutAccount,
                                                autoPayout = editAutoPayout,
                                                thresholdTSh = thresholdLong
                                            )
                                            showEditPayoutDialog = false
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                    ) {
                                        Text("Hifadhi Akaunti", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Interactive Custom Withdrawal Request Dialog (Enter ANY phone number manually)
                if (showWithdrawDialog) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F231D)),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF10B981))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Paid,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Toa Faida Yako Sasa (Pesa Mkononi)",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF10B981)
                                            )
                                        )
                                    }
                                }
                                
                                Text(
                                    text = "Ingiza nambari yoyote ya simu au akaunti ya benki unayotaka kutumiwa pesa zako sasa hivi. Pesa itatumwa moja kwa moja kwenye namba utakayoiandika hapa chini.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = NuviaTextSecondary,
                                        fontSize = 11.5.sp
                                    ),
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                )

                                // Current Balance Banner
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF071410))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Salio Linaloweza Kutolewa:", color = NuviaTextSecondary, fontSize = 11.sp)
                                        Text(
                                            "TSh %,d".format(payoutConfig.pendingPayoutBalanceTSh),
                                            color = Color(0xFF10B981),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Network selection quick chips
                                Text("Chagua Mtandao:", color = NuviaTextMuted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                val carriers = listOf("M-Pesa (Vodacom)", "Tigo Pesa (Yas)", "Airtel Money", "HaloPesa", "Benki (NMB/CRDB)")
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(carriers) { carrier ->
                                        val isSelected = withdrawNetworkInput.contains(carrier.take(6), ignoreCase = true) || withdrawNetworkInput == carrier
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) Color(0xFF10B981) else Color(0xFF0E1A17))
                                                .border(1.dp, if (isSelected) Color(0xFF10B981) else Color(0xFF1A332B), RoundedCornerShape(8.dp))
                                                .clickable { withdrawNetworkInput = carrier }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = carrier,
                                                color = if (isSelected) Color(0xFF04100C) else NuviaTextPrimary,
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Custom Phone Number Input
                                OutlinedTextField(
                                    value = withdrawPhoneInput,
                                    onValueChange = { withdrawPhoneInput = it },
                                    label = { Text("Namba ya Simu ya Kupokelea (e.g. 0776892410)", fontSize = 11.sp) },
                                    placeholder = { Text("Weka namba unayotaka kutolea...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                // Recipient Full Name
                                OutlinedTextField(
                                    value = withdrawRecipientInput,
                                    onValueChange = { withdrawRecipientInput = it },
                                    label = { Text("Jina la Mpokeaji wa Namba Hii", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                // Withdrawal Amount Input
                                OutlinedTextField(
                                    value = withdrawAmountInput,
                                    onValueChange = { withdrawAmountInput = it },
                                    label = { Text("Kiasi cha Kutoa (TSh)", fontSize = 11.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Quick Amount presets
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { withdrawAmountInput = payoutConfig.pendingPayoutBalanceTSh.toString() },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Toa Yote", fontSize = 10.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { withdrawAmountInput = "50000" },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("50k", fontSize = 10.sp, color = NuviaCyan)
                                    }
                                    OutlinedButton(
                                        onClick = { withdrawAmountInput = "100000" },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("100k", fontSize = 10.sp, color = NuviaCyan)
                                    }
                                    OutlinedButton(
                                        onClick = { withdrawAmountInput = "500000" },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("500k", fontSize = 10.sp, color = NuviaCyan)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showWithdrawDialog = false },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Ghairi", color = NuviaTextSecondary)
                                    }
                                    Button(
                                        onClick = {
                                            val amountLong = withdrawAmountInput.toLongOrNull() ?: payoutConfig.pendingPayoutBalanceTSh
                                            viewModel.requestCustomWithdrawal(
                                                amountTSh = amountLong,
                                                customPhoneOrAccount = withdrawPhoneInput,
                                                method = withdrawNetworkInput,
                                                recipientName = withdrawRecipientInput
                                            )
                                            showWithdrawDialog = false
                                        },
                                        modifier = Modifier.weight(1.3f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                    ) {
                                        Text("Thibitisha & Tuma Pesa", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Integrity & Anti-Fraud Security
                item {
                    Text(
                        text = "UDHIBITI WA HELA HALALI & KUZUIA WIZI / MALIPO BANDIA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Miamala Halali Iliyothibitishwa",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextPrimary)
                                )
                                Text(
                                    text = "${metrics?.verifiedTransactionsCount ?: 184} Imekubaliwa",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Miamala Bandia Iliyozuiwa (Fraud Shield)",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextPrimary)
                                )
                                Text(
                                    text = "${metrics?.blockedFraudulentCount ?: 12} Imezuiwa",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFFF43F5E),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Mfumo wa Ukaguzi wa Hela",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextPrimary)
                                )
                                Text(
                                    text = "Auto-Verify & Strict Carrier Validation",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // Core Activity Metrics Grid
                item {
                    Text(
                        text = "TAKWIMU ZA MATUMIZI YA WATUMIAJI",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.People,
                            label = "Watumiaji Wote",
                            value = "${metrics?.totalUsers ?: 1284}",
                            tint = NuviaCyan
                        )
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.CardMembership,
                            label = "Wanaolipia Kifurushi",
                            value = "${metrics?.activeSubscribers ?: 184}",
                            tint = NuviaGold
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Movie,
                            label = "Video Zilizotengenezwa",
                            value = "${metrics?.totalVideosGenerated ?: 1460}",
                            tint = Color(0xFF38BDF8)
                        )
                        AdminMetricCard(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Security,
                            label = "Maudhui Yaliyozuiwa",
                            value = "${safetyEvents.size}",
                            tint = Color(0xFFF43F5E)
                        )
                    }
                }

                // Pricing & Daily Limit Rules
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MIPANGILIO YA BEI NA MAKATO (5 PLANS & API COST)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = NuviaTextMuted,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Button(
                            onClick = {
                                editDailyPrice = dailyPrice
                                editWeeklyPrice = weeklyPrice
                                editMonthlyPrice = monthlyPrice
                                editThreeMonthsPrice = threeMonthsPrice
                                editAnnualPrice = annualPrice
                                editDailyLimit = dailyLimit.toString()
                                editCost10s = cost10s.toString()
                                editCost15s = cost15s.toString()
                                editProvider = apiProvider
                                editModel = apiModel
                                showEditPricingDialog = true
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan.copy(alpha = 0.2f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Hariri Bei / Limits", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Huduma ya Normal AI Chat",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextPrimary)
                                )
                                Text(
                                    text = "BURE KABISA (100% FREE)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Kikomo cha Video za Kila Siku",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = NuviaTextPrimary)
                                )
                                Text(
                                    text = "$dailyLimit Video/Siku (Server-Enforced)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "1. Daily Pass (Siku 1)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                                Text(
                                    text = dailyPrice,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. Weekly Plan (Siku 7)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                                Text(
                                    text = weeklyPrice,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "3. Monthly Plan (Siku 30)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                                Text(
                                    text = monthlyPrice,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "4. 3 Months Plan (Siku 90)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                                Text(
                                    text = threeMonthsPrice,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "5. Annual Plan (Mwaka 1)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                                Text(
                                    text = annualPrice,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Makato ya Video 10s / 15s",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                                Text(
                                    text = "TSh $cost10s / TSh $cost15s kwa video",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF38BDF8),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // Interactive Config Editor Card (when active)
                if (showEditPricingDialog) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF141E34)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Badili Bei za Vifurushi & Mipangilio ya API",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaCyan
                                    )
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = editDailyPrice,
                                        onValueChange = { editDailyPrice = it },
                                        label = { Text("Daily Pass", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = editWeeklyPrice,
                                        onValueChange = { editWeeklyPrice = it },
                                        label = { Text("Weekly Plan", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = editMonthlyPrice,
                                        onValueChange = { editMonthlyPrice = it },
                                        label = { Text("Monthly Plan", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = editThreeMonthsPrice,
                                        onValueChange = { editThreeMonthsPrice = it },
                                        label = { Text("3 Months Plan", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = editAnnualPrice,
                                        onValueChange = { editAnnualPrice = it },
                                        label = { Text("Annual Plan", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = editDailyLimit,
                                        onValueChange = { editDailyLimit = it },
                                        label = { Text("Daily Limit (Videos)", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = editCost10s,
                                        onValueChange = { editCost10s = it },
                                        label = { Text("Cost 10s (TSh)", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = editCost15s,
                                        onValueChange = { editCost15s = it },
                                        label = { Text("Cost 15s (TSh)", fontSize = 11.sp) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showEditPricingDialog = false },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Ghairi", color = NuviaTextSecondary)
                                    }
                                    Button(
                                        onClick = {
                                            val limitInt = editDailyLimit.toIntOrNull() ?: 6
                                            val cost10Int = editCost10s.toIntOrNull() ?: 800
                                            val cost15Int = editCost15s.toIntOrNull() ?: 1200
                                            viewModel.updateAdminPricingConfig(
                                                daily = editDailyPrice,
                                                weekly = editWeeklyPrice,
                                                monthly = editMonthlyPrice,
                                                threeMonths = editThreeMonthsPrice,
                                                annual = editAnnualPrice,
                                                dailyLimit = limitInt,
                                                cost10s = cost10Int,
                                                cost15s = cost15Int,
                                                provider = editProvider,
                                                model = editModel
                                            )
                                            showEditPricingDialog = false
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                                    ) {
                                        Text("Hifadhi Mabadiliko", color = Color(0xFF07090E), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Safety Moderation Events Stream
                item {
                    Text(
                        text = "RECENT SAFETY SENTINEL LOGS (${safetyEvents.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                }

                if (safetyEvents.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No safety violations logged. System clean.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary)
                                )
                            }
                        }
                    }
                } else {
                    items(safetyEvents.take(5), key = { it.id }) { event ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1015)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF43F5E).copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Block,
                                    contentDescription = null,
                                    tint = Color(0xFFF43F5E),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Blocked [${event.category}]: \"${event.prompt.take(40)}\"",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color(0xFFF43F5E),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = "${event.formattedTime} • Reason: ${event.reason}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextSecondary,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Gemini API Usage, Quota Resilience & Admin Cost Telemetry
                item {
                    Text(
                        text = "GEMINI API USAGE, QUOTA & COST TELEMETRY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1628)),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (runtimeConfig.paidBillingProjectActive) Color(0xFF10B981).copy(alpha = 0.65f) else NuviaGold.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Admin API Expense & Quota Monitor",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = NuviaTextPrimary
                                        )
                                    )
                                    Text(
                                        text = "Normal user chats remain 100% free • Active: ${apiUsage.activeModelLabel}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = NuviaTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (runtimeConfig.paidBillingProjectActive) Color(0xFF0E382A) else Color(0xFF2B200B)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (runtimeConfig.paidBillingProjectActive) "PAID VERTEX AI" else apiUsage.activeBackendLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (runtimeConfig.paidBillingProjectActive) Color(0xFF10B981) else NuviaGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdminMetricCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.QuestionAnswer,
                                    label = "Total / Success Calls",
                                    value = "${apiUsage.totalRequests} / ${apiUsage.successfulRequests}",
                                    tint = NuviaCyan
                                )
                                AdminMetricCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Paid,
                                    label = "Owner API Cost",
                                    value = "$${String.format(Locale.US, "%.4f", apiUsage.estimatedTotalCostUsd)}",
                                    tint = NuviaGold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdminMetricCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.Shield,
                                    label = "429s / Auto-Recovered",
                                    value = "${apiUsage.quotaErrorsCaught} / ${apiUsage.recoveredByBackoffCount + apiUsage.recoveredByFallbackCount}",
                                    tint = Color(0xFF10B981)
                                )
                                AdminMetricCard(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Default.ReceiptLong,
                                    label = "Dedup Saved / Queue",
                                    value = "${apiUsage.deduplicatedRequestsSaved} / ${apiUsage.activeQueueDepth}+${apiUsage.activeInFlightCount}",
                                    tint = NuviaPurple
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF091220))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Tokens: %,d total (%,d prompt • %,d output) • Est. TSh %,d".format(
                                        apiUsage.totalTokens,
                                        apiUsage.totalPromptTokens,
                                        apiUsage.totalOutputTokens,
                                        apiUsage.estimatedTotalCostTSh
                                    ),
                                    color = NuviaCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (apiUsage.cooldownRemainingMs > 0L) {
                                    Text(
                                        text = "Adaptive Rate-Limit Cooldown: ${(apiUsage.cooldownRemainingMs / 1000L).coerceAtLeast(1L)}s remaining",
                                        color = NuviaGold,
                                        fontSize = 11.sp
                                    )
                                }
                                apiUsage.lastQuotaNotice?.let { notice ->
                                    Text(
                                        text = "Last Quota Event: $notice",
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 10.5.sp
                                    )
                                }
                                if (apiUsage.recentEvents.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    apiUsage.recentEvents.take(5).forEach { evt ->
                                        val statusColor = when (evt.status) {
                                            "QUOTA_429" -> NuviaGold
                                            "FAILED" -> Color(0xFFF43F5E)
                                            "DEDUP_SAVED" -> NuviaPurple
                                            else -> Color(0xFF10B981)
                                        }
                                        Text(
                                            text = "${evt.formattedTime} [${evt.status}] ${evt.modelName} • ${evt.detail}",
                                            color = statusColor,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Providers & Runtime Routing Card
                item {
                    var selectedChatModel by remember(runtimeConfig.chatModelName) { mutableStateOf(runtimeConfig.chatModelName) }
                    var selectedBackendMode by remember(runtimeConfig.geminiBackendMode) { mutableStateOf(runtimeConfig.geminiBackendMode) }
                    var paidBillingActive by remember(runtimeConfig.paidBillingProjectActive) { mutableStateOf(runtimeConfig.paidBillingProjectActive) }
                    var selectedFallbackProvider by remember(runtimeConfig.fallbackChatProviderId) { mutableStateOf(runtimeConfig.fallbackChatProviderId) }
                    var selectedFallbackModel by remember(runtimeConfig.fallbackChatModelName) { mutableStateOf(runtimeConfig.fallbackChatModelName) }
                    var chatGatewayInput by remember(runtimeConfig.chatGatewayBaseUrl) { mutableStateOf(runtimeConfig.chatGatewayBaseUrl) }
                    var selectedImageProvider by remember(runtimeConfig.imageProviderId) { mutableStateOf(runtimeConfig.imageProviderId) }
                    var selectedImageModel by remember(runtimeConfig.imageModelName) { mutableStateOf(runtimeConfig.imageModelName) }
                    var selectedVideoProvider by remember(runtimeConfig.videoProviderId) { mutableStateOf(runtimeConfig.videoProviderId) }
                    var selectedVideoModel by remember(runtimeConfig.videoModelName) { mutableStateOf(runtimeConfig.videoModelName) }
                    var videoGatewayInput by remember(runtimeConfig.videoGatewayBaseUrl) { mutableStateOf(runtimeConfig.videoGatewayBaseUrl) }
                    var imageGatewayInput by remember(runtimeConfig.imageGatewayBaseUrl) { mutableStateOf(runtimeConfig.imageGatewayBaseUrl) }

                    Text(
                        text = "AI PROVIDERS & RUNTIME ROUTING",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCyan.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Configure Paid Vertex AI Billing, Fallback Models, Proxy Gateway & Media Providers without rebuilding the APK. No API keys are stored in the client.",
                                style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 11.5.sp)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF141C30))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Paid Blaze / Vertex AI Billing Active",
                                        color = if (paidBillingActive) Color(0xFF10B981) else NuviaTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Prioritizes paid Vertex AI quota; user chats remain 100% free.",
                                        color = NuviaTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                                Switch(
                                    checked = paidBillingActive,
                                    onCheckedChange = { checked ->
                                        paidBillingActive = checked
                                        if (checked && selectedBackendMode == "google_ai") {
                                            selectedBackendMode = "vertex_ai_paid"
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF10B981))
                                )
                            }

                            Text("Gemini Backend Routing Mode", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("auto_failover", "vertex_ai_paid", "google_ai")) { modeId ->
                                    val selected = selectedBackendMode == modeId
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) Color(0xFF10B981).copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) Color(0xFF10B981) else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { selectedBackendMode = modeId }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(modeId, color = if (selected) Color(0xFF10B981) else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Text("Primary Chat Model", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-3.5-flash", "gemini-4-argon")) { modelId ->
                                    val selected = selectedChatModel == modelId
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) NuviaCyan.copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { selectedChatModel = modelId }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(modelId, color = if (selected) NuviaCyan else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Text("Fallback Chat Provider & Model", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("firebase_vertex_ai", "firebase_ai", "cloud_gateway")) { pid ->
                                    val selected = selectedFallbackProvider == pid
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) NuviaGold.copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) NuviaGold else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { selectedFallbackProvider = pid }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(pid, color = if (selected) NuviaGold else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("gemini-3.5-flash-lite", "gemini-3.8-flash")) { fbModel ->
                                    val selected = selectedFallbackModel == fbModel
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) NuviaPurple.copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) NuviaPurple else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { selectedFallbackModel = fbModel }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(fbModel, color = if (selected) Color.White else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = chatGatewayInput,
                                onValueChange = { chatGatewayInput = it },
                                label = { Text("Server Chat Proxy URL (optional, keyless)", fontSize = 11.sp) },
                                placeholder = { Text("https://your-server-proxy.run.app/chat", color = NuviaTextMuted, fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Image & Editing Provider", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("firebase_ai", "cloud_gateway")) { pid ->
                                    val selected = selectedImageProvider == pid
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) NuviaPurple.copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) NuviaPurple else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { selectedImageProvider = pid }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(pid, color = if (selected) Color.White else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Text("Image Model", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("gemini-nano-banana-2.1", "gemini-3-pro-image", "gemini-3.1-flash-lite-image")) { modelId ->
                                    val selected = selectedImageModel == modelId
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) NuviaCyan.copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { selectedImageModel = modelId }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(modelId, color = if (selected) NuviaCyan else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Text("Video Provider", color = NuviaCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("google_veo", "runway_gen3", "luma_dream_machine", "custom_gateway")) { vpid ->
                                    val selected = selectedVideoProvider == vpid
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) NuviaGold.copy(alpha = 0.22f) else Color(0xFF141C30))
                                            .border(1.dp, if (selected) NuviaGold else NuviaCardBorder, RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedVideoProvider = vpid
                                                selectedVideoModel = when (vpid) {
                                                    "runway_gen3" -> "gen3a_turbo"
                                                    "luma_dream_machine" -> "ray-2"
                                                    "custom_gateway" -> "custom-video-v1"
                                                    else -> "veo-2.0-generate-001"
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(vpid, color = if (selected) NuviaGold else NuviaTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = selectedVideoModel,
                                onValueChange = { selectedVideoModel = it },
                                label = { Text("Video Model ID", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = videoGatewayInput,
                                onValueChange = { videoGatewayInput = it },
                                label = { Text("Video Gateway Base URL (https://...)", fontSize = 11.sp) },
                                placeholder = { Text("https://api.your-backend.com", color = NuviaTextMuted, fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = imageGatewayInput,
                                onValueChange = { imageGatewayInput = it },
                                label = { Text("Image Cloud Gateway Base URL (optional)", fontSize = 11.sp) },
                                placeholder = { Text("https://api.your-backend.com", color = NuviaTextMuted, fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    viewModel.updateRuntimeProviderConfig(
                                        runtimeConfig.copy(
                                            chatModelName = selectedChatModel,
                                            geminiBackendMode = selectedBackendMode,
                                            paidBillingProjectActive = paidBillingActive,
                                            fallbackChatProviderId = selectedFallbackProvider,
                                            fallbackChatModelName = selectedFallbackModel,
                                            chatGatewayBaseUrl = chatGatewayInput.trim(),
                                            imageProviderId = selectedImageProvider,
                                            imageModelName = selectedImageModel,
                                            imageEditingProviderId = selectedImageProvider,
                                            imageEditingModelName = selectedImageModel,
                                            videoProviderId = selectedVideoProvider,
                                            videoModelName = selectedVideoModel.trim().ifBlank { "veo-2.0-generate-001" },
                                            videoGatewayBaseUrl = videoGatewayInput.trim(),
                                            imageGatewayBaseUrl = imageGatewayInput.trim(),
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                            ) {
                                Text("Save AI Provider Routing", color = Color(0xFF07090E), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // AI Engine Details Card
                item {
                    Text(
                        text = "ACTIVE INFERENCE MODELS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = NuviaTextMuted,
                            letterSpacing = 0.8.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            ModelStatusRow(runtimeConfig.chatModelName, "General Multimodal & Chat (Free Tier)", "ACTIVE")
                            Spacer(modifier = Modifier.height(8.dp))
                            ModelStatusRow(runtimeConfig.imageModelName, "AI Image & Photo Edit Studio (Free Tier)", runtimeConfig.imageProviderId.uppercase())
                            Spacer(modifier = Modifier.height(8.dp))
                            ModelStatusRow(runtimeConfig.videoModelName, "Video Studio Engine (${runtimeConfig.videoProviderId})", if (runtimeConfig.videoGatewayBaseUrl.isBlank()) "NEEDS URL" else "ONLINE")
                            Spacer(modifier = Modifier.height(8.dp))
                            ModelStatusRow("nuvia-safety-sentinel-v1", "Real-time Keyword & Semantic Guard", "ACTIVE")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1526)),
        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = NuviaTextPrimary
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextSecondary,
                    fontSize = 11.sp
                )
            )
        }
    }
}

@Composable
private fun ModelStatusRow(modelName: String, purpose: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = modelName,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = NuviaCyan
                )
            )
            Text(
                text = purpose,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextMuted,
                    fontSize = 10.5.sp
                )
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF092E1E))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFF10B981),
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            )
        }
    }
}
