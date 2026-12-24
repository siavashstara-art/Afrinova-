package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.engine.AfrinovaAuthHelper
import com.example.engine.IranPhoneUtils
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PrivacyMint
import com.example.ui.theme.SlateCard
import com.example.ui.theme.StoneMuted
import com.example.ui.theme.StudioCoral
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider

@Composable
fun AccountAuthDialog(
    currentUser: FirebaseUser?,
    onAuthChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var sentPhoneE164 by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val msgSignedOut = stringResource(R.string.auth_msg_signed_out)
    val msgGoogleSuccess = stringResource(R.string.auth_msg_google_success)
    val msgCancelled = stringResource(R.string.auth_msg_cancelled)
    val msgInvalidPhone = stringResource(R.string.auth_msg_invalid_phone)
    val msgCodeSentTpl = stringResource(R.string.auth_msg_code_sent, "%s")
    val msgPhoneSuccess = stringResource(R.string.auth_msg_phone_success)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChampagneGold,
        unfocusedBorderColor = HairlineBorder,
        focusedTextColor = IvoryText,
        unfocusedTextColor = IvoryText,
        cursorColor = ChampagneGold,
        focusedContainerColor = SlateCard,
        unfocusedContainerColor = SlateCard,
        focusedPlaceholderColor = StoneMuted,
        unfocusedPlaceholderColor = StoneMuted,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ChampagneGoldDim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.auth_dialog_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldBright,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("auth_dialog_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = StoneMuted,
                        )
                    }
                }

                if (currentUser != null) {
                    Surface(
                        color = Color(0xFF101814),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.9.dp, PrivacyMint.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = PrivacyMint,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.auth_signed_in_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PrivacyMint,
                                )
                                Text(
                                    text = currentUser.email?.takeIf { it.isNotBlank() }
                                        ?: currentUser.phoneNumber?.takeIf { it.isNotBlank() }
                                        ?: currentUser.displayName
                                        ?: currentUser.uid.take(10),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryText,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            isLoading = true
                            AfrinovaAuthHelper.signOut(context, scope) {
                                isLoading = false
                                feedbackIsError = false
                                feedbackMessage = msgSignedOut
                                onAuthChanged()
                            }
                        },
                        enabled = !isLoading,
                        border = BorderStroke(1.dp, StudioCoral),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCoral),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.auth_sign_out))
                    }
                } else {
                    Text(
                        text = stringResource(R.string.auth_dialog_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = StoneMuted,
                    )

                    // 1. Primary: Google / Gmail Sign-In via Jetpack Credential Manager
                    Button(
                        onClick = {
                            isLoading = true
                            feedbackMessage = null
                            AfrinovaAuthHelper.launchGoogleSignIn(
                                context = context,
                                scope = scope,
                                onSuccess = {
                                    isLoading = false
                                    feedbackIsError = false
                                    feedbackMessage = msgGoogleSuccess
                                    onAuthChanged()
                                },
                                onCancelled = {
                                    isLoading = false
                                    feedbackIsError = false
                                    feedbackMessage = msgCancelled
                                },
                                onError = { msg ->
                                    isLoading = false
                                    feedbackIsError = true
                                    feedbackMessage = msg
                                },
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianCanvas,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("auth_google_button"),
                    ) {
                        if (isLoading && verificationId == null) {
                            CircularProgressIndicator(
                                color = ObsidianCanvas,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.auth_google_button),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = HairlineBorder)
                        Text(
                            text = stringResource(R.string.auth_or_divider),
                            style = MaterialTheme.typography.labelSmall,
                            color = StoneMuted,
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = HairlineBorder)
                    }

                    // 2. Iranian Mobile Phone (+98) OTP Auth via Firebase PhoneAuthProvider
                    if (verificationId == null) {
                        Text(
                            text = stringResource(R.string.auth_iran_phone_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it.take(18) },
                            placeholder = { Text(stringResource(R.string.auth_iran_phone_hint)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = ChampagneGold)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_iran_phone_input"),
                        )

                        OutlinedButton(
                            onClick = {
                                val normalized = IranPhoneUtils.normalizeToE164(phoneInput)
                                if (normalized == null) {
                                    feedbackIsError = true
                                    feedbackMessage = msgInvalidPhone
                                    return@OutlinedButton
                                }
                                isLoading = true
                                feedbackMessage = null
                                sentPhoneE164 = normalized
                                AfrinovaAuthHelper.startIranPhoneVerification(
                                    context = context,
                                    phoneE164 = normalized,
                                    resendToken = null,
                                    onCodeSent = { vId, token ->
                                        isLoading = false
                                        verificationId = vId
                                        resendToken = token
                                        feedbackIsError = false
                                        feedbackMessage = msgCodeSentTpl.replace("%s", normalized)
                                    },
                                    onAutoVerified = {
                                        isLoading = false
                                        feedbackIsError = false
                                        feedbackMessage = msgPhoneSuccess
                                        onAuthChanged()
                                    },
                                    onError = { msg, _ ->
                                        isLoading = false
                                        feedbackIsError = true
                                        feedbackMessage = msg
                                    },
                                )
                            },
                            enabled = !isLoading,
                            border = BorderStroke(1.dp, ChampagneGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneGoldBright),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_send_otp_button"),
                        ) {
                            Text(stringResource(R.string.auth_send_code))
                        }

                        Text(
                            text = stringResource(R.string.auth_phone_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = StoneMuted,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.auth_otp_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = IvoryText,
                        )
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = { otpInput = it.take(6) },
                            placeholder = { Text(stringResource(R.string.auth_otp_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_otp_input"),
                        )
                        Button(
                            onClick = {
                                val vId = verificationId ?: return@Button
                                isLoading = true
                                feedbackMessage = null
                                AfrinovaAuthHelper.verifySmsOtp(
                                    context = context,
                                    verificationId = vId,
                                    otpCode = otpInput,
                                    scope = scope,
                                    onSuccess = {
                                        isLoading = false
                                        feedbackIsError = false
                                        feedbackMessage = msgPhoneSuccess
                                        onAuthChanged()
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        feedbackIsError = true
                                        feedbackMessage = msg
                                    },
                                )
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = ObsidianCanvas,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_verify_otp_button"),
                        ) {
                            Text(stringResource(R.string.auth_verify_code))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = {
                                    verificationId = null
                                    otpInput = ""
                                    feedbackMessage = null
                                },
                            ) {
                                Text(stringResource(R.string.auth_change_number), color = StoneMuted)
                            }
                            TextButton(
                                onClick = {
                                    if (sentPhoneE164.isNotBlank()) {
                                        isLoading = true
                                        AfrinovaAuthHelper.startIranPhoneVerification(
                                            context = context,
                                            phoneE164 = sentPhoneE164,
                                            resendToken = resendToken,
                                            onCodeSent = { vId, token ->
                                                isLoading = false
                                                verificationId = vId
                                                resendToken = token
                                                feedbackIsError = false
                                                feedbackMessage = msgCodeSentTpl.replace("%s", sentPhoneE164)
                                            },
                                            onAutoVerified = {
                                                isLoading = false
                                                onAuthChanged()
                                            },
                                            onError = { msg, _ ->
                                                isLoading = false
                                                feedbackIsError = true
                                                feedbackMessage = msg
                                            },
                                        )
                                    }
                                },
                            ) {
                                Text(stringResource(R.string.auth_resend_code), color = ChampagneGold)
                            }
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Surface(
                        color = if (feedbackIsError) StudioCoral.copy(alpha = 0.14f) else PrivacyMint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (feedbackIsError) StudioCoral else PrivacyMint,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PracticalGuideDialog(
    onDismiss: () -> Unit,
) {
    val steps = listOf(
        R.string.guide_step1_title to R.string.guide_step1_body,
        R.string.guide_step2_title to R.string.guide_step2_body,
        R.string.guide_step3_title to R.string.guide_step3_body,
        R.string.guide_step4_title to R.string.guide_step4_body,
        R.string.guide_step5_title to R.string.guide_step5_body,
        R.string.guide_step6_title to R.string.guide_step6_body,
        R.string.guide_step7_title to R.string.guide_step7_body,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 660.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(ChampagneGoldDim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.guide_dialog_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.guide_dialog_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("guide_dialog_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = StoneMuted,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    steps.forEach { (titleRes, bodyRes) ->
                        Surface(
                            color = ObsidianCanvas,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(titleRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampagneGoldBright,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(bodyRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianCanvas,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    }
}
