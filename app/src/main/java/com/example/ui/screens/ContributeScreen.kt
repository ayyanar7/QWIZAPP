package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ContributionEntity
import com.example.ui.components.swipeLeftToGoBack
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SapphireSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContributeScreen(
    supportUpiId: String,
    contributions: List<ContributionEntity>,
    busy: Boolean,
    strings: AppStrings,
    onSubmitContribution: (category: String, subject: String, message: String, amountInr: Int, paymentMethod: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("question") }
    var subjectText by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }

    var selectedAmount by remember { mutableIntStateOf(100) }
    var donationMethod by remember { mutableStateOf("upi") }
    var donationNote by remember { mutableStateOf("") }
    var showDonationConfirm by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    if (showDonationConfirm) {
        AlertDialog(
            onDismissRequest = { showDonationConfirm = false },
            title = { Text(strings.confirmDemoPaymentTitle) },
            text = {
                Text(
                    "${strings.supportUsDesc}\n\n₹$selectedAmount • ${donationMethod.uppercase()} ($supportUpiId)",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDonationConfirm = false
                        onSubmitContribution(
                            "donation",
                            "Support TestPulse (₹$selectedAmount)",
                            donationNote.ifBlank { "Voluntary demo support contribution." },
                            selectedAmount,
                            donationMethod
                        )
                        donationNote = ""
                    },
                    modifier = Modifier.testTag("confirm_demo_donation_button")
                ) {
                    Text(strings.payNowDemo)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDonationConfirm = false }) { Text(strings.cancel) }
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
            IconButton(onClick = onBack, modifier = Modifier.testTag("contribute_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
            }
            Column {
                Text(text = strings.contributeTitle, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = strings.contributeSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        PrimaryTabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(strings.contributeTabSubmit, maxLines = 1) },
                modifier = Modifier.testTag("contribute_tab_submit")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(strings.contributeTabSupport, maxLines = 1) },
                modifier = Modifier.testTag("contribute_tab_support")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activeTab == 0) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = category == "question",
                                onClick = { category = "question" },
                                leadingIcon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.categoryQuestion) },
                                modifier = Modifier.testTag("contrib_cat_question")
                            )
                            FilterChip(
                                selected = category == "feedback",
                                onClick = { category = "feedback" },
                                leadingIcon = { Icon(Icons.Rounded.Feedback, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.categoryFeedback) },
                                modifier = Modifier.testTag("contrib_cat_feedback")
                            )
                        }

                        OutlinedTextField(
                            value = subjectText,
                            onValueChange = { subjectText = it },
                            label = { Text(strings.titleLabel) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contrib_subject_input")
                        )

                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            label = { Text(strings.messageHint) },
                            minLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contrib_message_input")
                        )

                        Button(
                            onClick = {
                                onSubmitContribution(category, subjectText, messageText, 0, "")
                                subjectText = ""
                                messageText = ""
                            },
                            enabled = !busy && subjectText.isNotBlank() && messageText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("contrib_submit_button")
                        ) {
                            if (busy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.submitContribution)
                            }
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, tint = EmeraldSuccess)
                            Text(strings.supportUsHeading, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = strings.supportUsDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(50, 100, 250, 500).forEach { amt ->
                                FilterChip(
                                    selected = selectedAmount == amt,
                                    onClick = { selectedAmount = amt },
                                    label = { Text("₹$amt") },
                                    modifier = Modifier.testTag("contrib_amount_$amt")
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("upi" to "UPI", "card" to "Card", "netbanking" to "Net Banking").forEach { (id, lbl) ->
                                FilterChip(
                                    selected = donationMethod == id,
                                    onClick = { donationMethod = id },
                                    label = { Text(lbl) },
                                    modifier = Modifier.testTag("contrib_pay_$id")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = donationNote,
                            onValueChange = { donationNote = it },
                            label = { Text(strings.studyNoteHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = { showDonationConfirm = true },
                            enabled = !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("contrib_donate_button")
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${strings.sendDemoSupport} • ₹$selectedAmount")
                        }
                    }
                }
            }

            // Contributions History
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.yourContributionsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (contributions.isEmpty()) {
                        Text(
                            text = strings.noContributionsYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        contributions.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.subject,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        val badgeColor = if (item.category == "donation") EmeraldSuccess else SapphireSecondary
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = badgeColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = if (item.amountInr > 0) "₹${item.amountInr}" else item.category.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = dateFmt.format(Date(item.createdAtMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
