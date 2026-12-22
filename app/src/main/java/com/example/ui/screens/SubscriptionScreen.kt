package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeviceIdHelper
import com.example.data.local.PaymentEntity
import com.example.data.model.AccessStatus
import com.example.ui.components.swipeLeftToGoBack
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PaymentMethodOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
fun SubscriptionScreen(
    accessStatus: AccessStatus,
    hasPaidPro: Boolean,
    trialDaysRemaining: Int,
    deviceIdHash: String,
    supportUpiId: String,
    freeCount: Int,
    proCount: Int,
    payments: List<PaymentEntity>,
    paymentBusy: Boolean,
    strings: AppStrings,
    onProcessPayment: (planType: String, paymentMethod: String, amountInr: Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var annualSelected by remember { mutableStateOf(true) }
    var selectedMethod by remember { mutableStateOf("upi") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val selectedPlanType = if (annualSelected) "annual" else "monthly"
    val selectedAmount = if (annualSelected) 999 else 149
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val paymentMethods = remember(strings, supportUpiId) {
        listOf(
            PaymentMethodOption("upi", strings.payUpiLabel, "UPI: $supportUpiId", Icons.Rounded.AccountBalanceWallet),
            PaymentMethodOption("card", strings.payCardLabel, "Visa • Mastercard • RuPay", Icons.Rounded.CreditCard),
            PaymentMethodOption("netbanking", strings.payNetBankingLabel, "SBI • HDFC • ICICI • Axis", Icons.Rounded.AccountBalance),
            PaymentMethodOption("play_billing_demo", strings.payPlayBillingLabel, "Demo in-app checkout", Icons.Rounded.Shop)
        )
    }

    if (showConfirmDialog) {
        val methodLabel = paymentMethods.firstOrNull { it.id == selectedMethod }?.label ?: selectedMethod.uppercase()
        AlertDialog(
            onDismissRequest = { if (!paymentBusy) showConfirmDialog = false },
            title = { Text(strings.confirmDemoPaymentTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.confirmDemoPaymentDesc, style = MaterialTheme.typography.bodySmall)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${if (annualSelected) strings.annualLabel else strings.monthlyLabel} — ₹$selectedAmount",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = methodLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onProcessPayment(selectedPlanType, selectedMethod, selectedAmount)
                    },
                    modifier = Modifier.testTag("confirm_demo_pay_button")
                ) {
                    Text(strings.payNowDemo)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .swipeLeftToGoBack { onBack() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("subscription_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
            }
            Text(text = strings.upgradeToPro, style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_pro_emblem),
                contentDescription = "TestPulse Pro Emblem",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(22.dp)),
                contentScale = ContentScale.Crop
            )

            // Access / Trial status banner
            val (bannerBg, bannerFg, bannerIcon, bannerTitle, bannerSub) = when {
                hasPaidPro -> BannerStyle(
                    EmeraldSuccess.copy(alpha = 0.14f),
                    EmeraldSuccess,
                    Icons.Rounded.CheckCircle,
                    strings.proPlanActive,
                    "Verified in Firebase & Room DB"
                )
                accessStatus == AccessStatus.TRIAL_FULL_ACCESS -> BannerStyle(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    Icons.Rounded.Schedule,
                    "${strings.trialActiveBanner}: ${String.format(strings.trialDaysLeftFormat, trialDaysRemaining)}",
                    "pro_questions.db ($proCount ${strings.questionsShort})"
                )
                else -> BannerStyle(
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    MaterialTheme.colorScheme.onErrorContainer,
                    Icons.Rounded.Schedule,
                    strings.trialExpiredTitle,
                    strings.trialExpiredSubtitle
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bannerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(bannerIcon, contentDescription = null, tint = bannerFg, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bannerTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = bannerFg)
                        Text(bannerSub, style = MaterialTheme.typography.bodySmall, color = bannerFg.copy(alpha = 0.85f))
                    }
                }
            }

            // Comparison of separate databases
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.separateDbsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    BenefitRow("Free DB (free_questions.db): $freeCount ${strings.questionsShort}")
                    BenefitRow("Pro DB (pro_questions.db): $proCount ${strings.questionsShort}")
                    BenefitRow(strings.proBankDesc)
                    BenefitRow(strings.bannerHighlights)
                }
            }

            // Device registration card
            if (deviceIdHash.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${strings.deviceRegisteredLabel}: ${DeviceIdHelper.shortDisplayId(deviceIdHash)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.devicePrivacyNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!hasPaidPro) {
                // Plan cards
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlanCard(
                        title = strings.monthlyLabel,
                        price = "₹149",
                        subtitle = "/ mo",
                        selected = !annualSelected,
                        onClick = { annualSelected = false },
                        tag = "plan_monthly",
                        modifier = Modifier.weight(1f)
                    )
                    PlanCard(
                        title = strings.annualLabel,
                        price = "₹999",
                        subtitle = "-44%",
                        selected = annualSelected,
                        onClick = { annualSelected = true },
                        tag = "plan_annual",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Payment Methods selector
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.paymentOptionsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        paymentMethods.forEach { option ->
                            val isSelected = selectedMethod == option.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedMethod = option.id }
                                    .testTag("pay_method_${option.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        option.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedMethod = option.id }
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { showConfirmDialog = true },
                    enabled = !paymentBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberAccent, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("activate_pro_button")
                ) {
                    if (paymentBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(strings.processingPayment, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${strings.proceedToPay} • ₹$selectedAmount",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Payment History (synced between Room DB & Firestore)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.paymentHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (payments.isEmpty()) {
                        Text(
                            text = strings.noPaymentsYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        payments.forEach { pay ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${pay.planType.replaceFirstChar { it.uppercase() }} • ${pay.paymentMethod.uppercase()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${pay.paymentId} • ${dateFmt.format(Date(pay.timestampMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(contentAlignment = Alignment.CenterEnd) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "₹${pay.amountInr}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldSuccess
                                            )
                                            Text(
                                                text = pay.status.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess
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

private data class BannerStyle(
    val bg: Color,
    val fg: Color,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

@Composable
private fun BenefitRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(price, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
