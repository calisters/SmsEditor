package com.inuka.smseditor

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inuka.smseditor.ui.theme.*

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmsEditorTheme {
                SmsEditorApp(viewModel = viewModel, activity = this)
            }
        }
    }
}

@Composable
fun SmsEditorApp(viewModel: MainViewModel, activity: ComponentActivity) {
    val state by viewModel.state.collectAsState()
    val scrollState = rememberScrollState()

    // File picker launcher
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.loadFile(activity, it) }
    }

    // Default SMS role launcher (Android 10+) or legacy intent
    val defaultSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // After user responds to default SMS dialog, attempt restore
        if (viewModel.isDefaultSmsApp(activity)) {
            viewModel.restore(activity)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            AppHeader()

            when (val s = state) {
                is AppState.Idle -> {
                    DropZoneCard { filePicker.launch("*/*") }
                }

                is AppState.Loading -> {
                    LoadingCard()
                }

                is AppState.Loaded -> {
                    MetaCard(s.record)
                    PreviewCard(s.record, s.editedBody)
                    BodyEditorCard(
                        body = s.editedBody,
                        onBodyChange = { viewModel.updateBody(it) }
                    )
                    TimestampCard()
                    ActionRow(
                        onRestore = {
                            if (viewModel.isDefaultSmsApp(activity)) {
                                viewModel.restore(activity)
                            } else {
                                requestDefaultSms(activity, defaultSmsLauncher)
                            }
                        },
                        onReset = { viewModel.reset() }
                    )
                }

                is AppState.Error -> {
                    ErrorCard(s.message) { viewModel.reset() }
                }

                is AppState.Restored -> {
                    SuccessCard(s.address) {
                        // Prompt user to revert default SMS app
                        revertDefaultSms(activity)
                        viewModel.reset()
                    }
                }
            }
        }
    }
}

fun requestDefaultSms(
    activity: ComponentActivity,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = activity.getSystemService(RoleManager::class.java)
        if (roleManager.isRoleAvailable(RoleManager.ROLE_SMS) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_SMS)
        ) {
            launcher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS))
        }
    } else {
        val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
        intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, activity.packageName)
        launcher.launch(intent)
    }
}

fun revertDefaultSms(activity: ComponentActivity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        // On Android 10+ the system handles role release automatically
        // but we can nudge the user back to their previous app
    } else {
        val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
        activity.startActivity(intent)
    }
}

// ─── UI Components ────────────────────────────────────────────────────────────

@Composable
fun AppHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(AccentDim)
                .border(0.5.dp, AccentBorder, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("✉", fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "SMS Editor",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "INUKA VENTURES",
            fontSize = 10.sp,
            letterSpacing = 0.1.sp,
            color = TextMuted,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun DarkCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Surface)
            .border(0.5.dp, Border, RoundedCornerShape(14.dp))
            .padding(20.dp),
        content = content
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 10.sp,
        letterSpacing = 0.1.sp,
        fontWeight = FontWeight.Medium,
        color = TextMuted,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun DropZoneCard(onClick: () -> Unit) {
    DarkCard {
        SectionLabel("Load backup file")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceDim)
                .border(1.dp, Border, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📂", fontSize = 32.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text("Tap to load XML backup", fontSize = 14.sp, color = TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("SMS Backup & Restore .xml format", fontSize = 12.sp, color = TextHint)
            }
        }
    }
}

@Composable
fun LoadingCard() {
    DarkCard {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Accent, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("Parsing file...", fontSize = 13.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
fun MetaCard(record: SmsRecord) {
    DarkCard {
        SectionLabel("File info")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetaTile("Messages", record.smsCount.toString(), Modifier.weight(1f))
            MetaTile("Type", if (record.type == 2) "Sent" else "Received", Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetaTile("Address", record.address, Modifier.weight(1f))
            MetaTile("Contact", record.contactName, Modifier.weight(1f))
        }
    }
}

@Composable
fun MetaTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceVariant)
            .border(0.5.dp, Border, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text(label, fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            value,
            fontSize = 13.sp,
            color = TextPrimary,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
fun PreviewCard(record: SmsRecord, body: String) {
    DarkCard {
        SectionLabel("Message preview")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceDim)
                .padding(14.dp)
        ) {
            // Sender row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(AccentDim)
                        .border(0.5.dp, AccentBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = record.contactName.take(2).uppercase(),
                        fontSize = 10.sp,
                        color = Accent,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(record.contactName, fontSize = 13.sp, color = TextSecondary)
                    Text(record.address, fontSize = 11.sp, color = TextHint)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            // SMS bubble
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 14.dp))
                    .background(SurfaceVariant)
                    .border(0.5.dp, Border, RoundedCornerShape(topStart = 3.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = body.ifEmpty { "(empty)" },
                    fontSize = 14.sp,
                    color = TextPrimary,
                    lineHeight = 22.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Will appear as: now",
                fontSize = 11.sp,
                color = TextHint
            )
        }
    }
}

@Composable
fun BodyEditorCard(body: String, onBodyChange: (String) -> Unit) {
    DarkCard {
        SectionLabel("Edit body")
        OutlinedTextField(
            value = body,
            onValueChange = onBodyChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 5,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent,
                unfocusedBorderColor = Border,
                focusedContainerColor = SurfaceDim,
                unfocusedContainerColor = SurfaceDim,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Accent
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, lineHeight = 22.sp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "${body.length} characters",
            fontSize = 11.sp,
            color = TextHint,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun TimestampCard() {
    DarkCard {
        SectionLabel("Timestamps on export")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .background(SurfaceDim)
                .border(
                    width = 0.5.dp,
                    color = Border,
                    shape = RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
                )
                // Left accent stripe via padding trick
                .padding(start = 0.dp)
        ) {
            Row {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(72.dp)
                        .background(Accent)
                )
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    TimestampRow("backup_date")
                    TimestampRow("date       ")
                    TimestampRow("date_sent  ")
                }
            }
        }
    }
}

@Composable
fun TimestampRow(key: String) {
    Row {
        Text(key, fontSize = 12.sp, color = TextMuted, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.width(8.dp))
        Text("← System.currentTimeMillis()", fontSize = 12.sp, color = Accent, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun ActionRow(onRestore: () -> Unit, onReset: () -> Unit) {
    DarkCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Restore button
            Button(
                onClick = onRestore,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Color.White
                )
            ) {
                Text("Restore to SMS", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            // Reset button
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
            ) {
                Text("↺", fontSize = 16.sp)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Tapping Restore will request default SMS permission.\nRevert to your original SMS app after restoring.",
            fontSize = 11.sp,
            color = TextHint,
            lineHeight = 17.sp
        )
    }
}

@Composable
fun ErrorCard(message: String, onDismiss: () -> Unit) {
    DarkCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1F0D0D))
                .border(0.5.dp, Color(0xFF3A1A1A), RoundedCornerShape(8.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⚠", fontSize = 18.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(message, fontSize = 13.sp, color = Error, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, Border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
        ) {
            Text("Try again", fontSize = 13.sp)
        }
    }
}

@Composable
fun SuccessCard(address: String, onDone: () -> Unit) {
    DarkCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SuccessDim)
                .border(0.5.dp, SuccessBorder, RoundedCornerShape(10.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("✓", fontSize = 28.sp, color = Success)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Message restored",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Success
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "From: $address · timestamped now",
                fontSize = 12.sp,
                color = Color(0xFF4CAF82).copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Please revert to your original SMS app.",
            fontSize = 12.sp,
            color = TextHint
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Accent)
        ) {
            Text("Done — revert default SMS", fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
