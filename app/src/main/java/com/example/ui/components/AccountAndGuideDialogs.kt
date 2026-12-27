package com.example.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.StudioTab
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

private data class VisualGuideStep(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @StringRes val tipRes: Int,
    val icon: ImageVector,
    val badgeLabel: String,
)

private data class VisualWorkflow(
    val tab: StudioTab,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val steps: List<VisualGuideStep>,
)

@Composable
fun PracticalGuideDialog(
    initialTab: StudioTab = StudioTab.STORY,
    onNavigateToStudio: ((StudioTab) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val workflows = remember {
        listOf(
            VisualWorkflow(
                tab = StudioTab.STORY,
                titleRes = R.string.guide_wf_boutique_title,
                icon = Icons.Rounded.AutoStories,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_boutique_s1_title,
                        bodyRes = R.string.guide_wf_boutique_s1_body,
                        tipRes = R.string.guide_wf_boutique_s1_tip,
                        icon = Icons.Rounded.AddPhotoAlternate,
                        badgeLabel = "عکس محصول",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_boutique_s2_title,
                        bodyRes = R.string.guide_wf_boutique_s2_body,
                        tipRes = R.string.guide_wf_boutique_s2_tip,
                        icon = Icons.Rounded.AutoAwesome,
                        badgeLabel = "قالب مزون",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_boutique_s3_title,
                        bodyRes = R.string.guide_wf_boutique_s3_body,
                        tipRes = R.string.guide_wf_boutique_s3_tip,
                        icon = Icons.Rounded.Tune,
                        badgeLabel = "قیمت و آیدی",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_boutique_s4_title,
                        bodyRes = R.string.guide_wf_boutique_s4_body,
                        tipRes = R.string.guide_wf_boutique_s4_tip,
                        icon = Icons.Rounded.Share,
                        badgeLabel = "استوری اینستاگرام",
                    ),
                ),
            ),
            VisualWorkflow(
                tab = StudioTab.PHOTO,
                titleRes = R.string.guide_wf_salon_title,
                icon = Icons.Rounded.FaceRetouchingNatural,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_salon_s1_title,
                        bodyRes = R.string.guide_wf_salon_s1_body,
                        tipRes = R.string.guide_wf_salon_s1_tip,
                        icon = Icons.Rounded.AddPhotoAlternate,
                        badgeLabel = "عکس نمونه‌کار",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_salon_s2_title,
                        bodyRes = R.string.guide_wf_salon_s2_body,
                        tipRes = R.string.guide_wf_salon_s2_tip,
                        icon = Icons.Rounded.VisibilityOff,
                        badgeLabel = "بلر یا گل رز",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_salon_s3_title,
                        bodyRes = R.string.guide_wf_salon_s3_body,
                        tipRes = R.string.guide_wf_salon_s3_tip,
                        icon = Icons.Rounded.AutoAwesome,
                        badgeLabel = "روتوش پوست",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_salon_s4_title,
                        bodyRes = R.string.guide_wf_salon_s4_body,
                        tipRes = R.string.guide_wf_salon_s4_tip,
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        badgeLabel = "قبل و بعد",
                    ),
                ),
            ),
            VisualWorkflow(
                tab = StudioTab.WEDDING,
                titleRes = R.string.guide_wf_wedding_title,
                icon = Icons.Rounded.Favorite,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_wedding_s1_title,
                        bodyRes = R.string.guide_wf_wedding_s1_body,
                        tipRes = R.string.guide_wf_wedding_s1_tip,
                        icon = Icons.Rounded.AddPhotoAlternate,
                        badgeLabel = "عکس عروس و داماد",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_wedding_s2_title,
                        bodyRes = R.string.guide_wf_wedding_s2_body,
                        tipRes = R.string.guide_wf_wedding_s2_tip,
                        icon = Icons.Rounded.Storefront,
                        badgeLabel = "صحنه تالار و ماشین",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_wedding_s3_title,
                        bodyRes = R.string.guide_wf_wedding_s3_body,
                        tipRes = R.string.guide_wf_wedding_s3_tip,
                        icon = Icons.Rounded.AutoAwesome,
                        badgeLabel = "مونتاژ سینمایی",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_wedding_s4_title,
                        bodyRes = R.string.guide_wf_wedding_s4_body,
                        tipRes = R.string.guide_wf_wedding_s4_tip,
                        icon = Icons.Rounded.Share,
                        badgeLabel = "ارسال به استوری",
                    ),
                ),
            ),
            VisualWorkflow(
                tab = StudioTab.AVATAR,
                titleRes = R.string.guide_wf_avatar_title,
                icon = Icons.Rounded.Checkroom,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_avatar_s1_title,
                        bodyRes = R.string.guide_wf_avatar_s1_body,
                        tipRes = R.string.guide_wf_avatar_s1_tip,
                        icon = Icons.Rounded.Tune,
                        badgeLabel = "مانکن و نقاب خلیجی",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_avatar_s2_title,
                        bodyRes = R.string.guide_wf_avatar_s2_body,
                        tipRes = R.string.guide_wf_avatar_s2_tip,
                        icon = Icons.Rounded.AddPhotoAlternate,
                        badgeLabel = "عکس لباس",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_avatar_s3_title,
                        bodyRes = R.string.guide_wf_avatar_s3_body,
                        tipRes = R.string.guide_wf_avatar_s3_tip,
                        icon = Icons.Rounded.AutoAwesome,
                        badgeLabel = "تولید آواتار مد",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_avatar_s4_title,
                        bodyRes = R.string.guide_wf_avatar_s4_body,
                        tipRes = R.string.guide_wf_avatar_s4_tip,
                        icon = Icons.Rounded.Share,
                        badgeLabel = "پوستر فروشگاهی",
                    ),
                ),
            ),
            VisualWorkflow(
                tab = StudioTab.REEL,
                titleRes = R.string.guide_wf_reel_title,
                icon = Icons.Rounded.MovieFilter,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_reel_s1_title,
                        bodyRes = R.string.guide_wf_reel_s1_body,
                        tipRes = R.string.guide_wf_reel_s1_tip,
                        icon = Icons.Rounded.AddPhotoAlternate,
                        badgeLabel = "اسلایدهای عکس",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_reel_s2_title,
                        bodyRes = R.string.guide_wf_reel_s2_body,
                        tipRes = R.string.guide_wf_reel_s2_tip,
                        icon = Icons.Rounded.Subtitles,
                        badgeLabel = "تیتر و زیرنویس",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_reel_s3_title,
                        bodyRes = R.string.guide_wf_reel_s3_body,
                        tipRes = R.string.guide_wf_reel_s3_tip,
                        icon = Icons.Rounded.Mic,
                        badgeLabel = "موزیک و گویندگی",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_reel_s4_title,
                        bodyRes = R.string.guide_wf_reel_s4_body,
                        tipRes = R.string.guide_wf_reel_s4_tip,
                        icon = Icons.Rounded.Download,
                        badgeLabel = "خروجی MP4",
                    ),
                ),
            ),
            VisualWorkflow(
                tab = StudioTab.VIDEO,
                titleRes = R.string.guide_wf_video_title,
                icon = Icons.Rounded.Videocam,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_video_s1_title,
                        bodyRes = R.string.guide_wf_video_s1_body,
                        tipRes = R.string.guide_wf_video_s1_tip,
                        icon = Icons.Rounded.Videocam,
                        badgeLabel = "ویدیو آفلاین",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_video_s2_title,
                        bodyRes = R.string.guide_wf_video_s2_body,
                        tipRes = R.string.guide_wf_video_s2_tip,
                        icon = Icons.Rounded.VisibilityOff,
                        badgeLabel = "ماسک چهره",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_video_s3_title,
                        bodyRes = R.string.guide_wf_video_s3_body,
                        tipRes = R.string.guide_wf_video_s3_tip,
                        icon = Icons.Rounded.Mic,
                        badgeLabel = "تغییر صدا",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_video_s4_title,
                        bodyRes = R.string.guide_wf_video_s4_body,
                        tipRes = R.string.guide_wf_video_s4_tip,
                        icon = Icons.Rounded.Download,
                        badgeLabel = "MP4 محلی",
                    ),
                ),
            ),
            VisualWorkflow(
                tab = StudioTab.DIRECTOR,
                titleRes = R.string.guide_wf_director_title,
                icon = Icons.Rounded.AutoAwesome,
                steps = listOf(
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_director_s1_title,
                        bodyRes = R.string.guide_wf_director_s1_body,
                        tipRes = R.string.guide_wf_director_s1_tip,
                        icon = Icons.Rounded.Shield,
                        badgeLabel = "حالت دوگانه",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_director_s2_title,
                        bodyRes = R.string.guide_wf_director_s2_body,
                        tipRes = R.string.guide_wf_director_s2_tip,
                        icon = Icons.Rounded.AddPhotoAlternate,
                        badgeLabel = "عکس/کلیدویدیو",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_director_s3_title,
                        bodyRes = R.string.guide_wf_director_s3_body,
                        tipRes = R.string.guide_wf_director_s3_tip,
                        icon = Icons.Rounded.AutoAwesome,
                        badgeLabel = "آفلاین/آنلاین",
                    ),
                    VisualGuideStep(
                        titleRes = R.string.guide_wf_director_s4_title,
                        bodyRes = R.string.guide_wf_director_s4_body,
                        tipRes = R.string.guide_wf_director_s4_tip,
                        icon = Icons.Rounded.Share,
                        badgeLabel = "اتوماسیون",
                    ),
                ),
            ),
        )
    }

    var showOnlineAssistant by remember { mutableStateOf(false) }
    var selectedTabIndex by remember {
        val initialIndex = workflows.indexOfFirst { it.tab == initialTab }
        mutableStateOf(if (initialIndex >= 0) initialIndex else 0)
    }
    val completedSteps = remember { mutableStateMapOf<String, Boolean>() }
    val currentWf = workflows[selectedTabIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("practical_guide_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ChampagneGoldDim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = ChampagneGoldBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.visual_guide_dialog_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGoldBright,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.visual_guide_dialog_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = StoneMuted,
                                maxLines = 1,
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

                // Mode Switcher: Offline Practical Guide vs Online Gemini AI Assistant
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = !showOnlineAssistant,
                        onClick = { showOnlineAssistant = false },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.guide_mode_offline_tab),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrivacyMint.copy(alpha = 0.22f),
                            selectedLabelColor = PrivacyMint,
                            selectedLeadingIconColor = PrivacyMint,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guide_mode_offline_chip"),
                    )
                    FilterChip(
                        selected = showOnlineAssistant,
                        onClick = { showOnlineAssistant = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.guide_mode_online_ai_tab),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampagneGoldDim,
                            selectedLabelColor = ChampagneGoldBright,
                            selectedLeadingIconColor = ChampagneGoldBright,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guide_mode_online_chip"),
                    )
                }

                if (showOnlineAssistant) {
                    GuideAssistantTab(
                        onSwitchToOfflineGuide = { showOnlineAssistant = false },
                        onLaunchStudio = if (onNavigateToStudio != null) {
                            { targetTab ->
                                onNavigateToStudio(targetTab)
                                onDismiss()
                            }
                        } else {
                            null
                        },
                    )
                } else {
                    // Workflow category selector tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("guide_workflow_tabs"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        workflows.forEachIndexed { index, wf ->
                            val isSelected = index == selectedTabIndex
                            Surface(
                                onClick = { selectedTabIndex = index },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) ChampagneGoldDim else ObsidianCanvas,
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                    color = if (isSelected) ChampagneGoldBright else HairlineBorder,
                                ),
                                modifier = Modifier.testTag("guide_tab_${wf.tab.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = wf.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) ChampagneGoldBright else StoneMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(wf.titleRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) ChampagneGoldBright else IvoryText,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }

                    // Practical step completion progress bar
                    val doneCount = currentWf.steps.indices.count { completedSteps["${currentWf.tab.name}_$it"] == true }
                    val totalCount = currentWf.steps.size.coerceAtLeast(1)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.guide_progress_label, doneCount, totalCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (doneCount == totalCount) PrivacyMint else StoneMuted,
                        )
                        LinearProgressIndicator(
                            progress = { doneCount.toFloat() / totalCount.toFloat() },
                            color = PrivacyMint,
                            trackColor = ObsidianCanvas,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                    }

                    // Step-by-Step Interactive Checklist Cards
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        currentWf.steps.forEachIndexed { stepIndex, step ->
                            val stepKey = "${currentWf.tab.name}_$stepIndex"
                            val isChecked = completedSteps[stepKey] == true
                            Surface(
                                onClick = { completedSteps[stepKey] = !isChecked },
                                color = ObsidianCanvas,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isChecked) 1.dp else 0.8.dp,
                                    color = if (isChecked) PrivacyMint.copy(alpha = 0.7f) else HairlineBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("guide_step_${currentWf.tab.name.lowercase()}_$stepIndex"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { completedSteps[stepKey] = it },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = PrivacyMint,
                                                    checkmarkColor = Color(0xFF0A0A0D),
                                                    uncheckedColor = StoneMuted,
                                                ),
                                                modifier = Modifier.size(28.dp),
                                            )
                                            Surface(
                                                color = if (isChecked) PrivacyMint.copy(alpha = 0.2f) else ChampagneGoldDim,
                                                shape = CircleShape,
                                                border = BorderStroke(0.8.dp, if (isChecked) PrivacyMint else ChampagneGold),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.visual_guide_step_prefix, stepIndex + 1),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isChecked) PrivacyMint else ChampagneGoldBright,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                            Text(
                                                text = stringResource(step.titleRes),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = IvoryText,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF1E1D24),
                                            border = BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.4f)),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = step.icon,
                                                    contentDescription = null,
                                                    tint = ChampagneGoldBright,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                                Text(
                                                    text = step.badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ChampagneGoldBright,
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = stringResource(step.bodyRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText.copy(alpha = 0.9f),
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF121B17),
                                        border = BorderStroke(0.6.dp, PrivacyMint.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lightbulb,
                                                contentDescription = null,
                                                tint = PrivacyMint,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = stringResource(step.tipRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PrivacyMint,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Accompany to Result Button (Launches Studio directly)
                    if (onNavigateToStudio != null) {
                        Button(
                            onClick = {
                                onNavigateToStudio(currentWf.tab)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = Color(0xFF0A0A0D),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guide_launch_studio_btn"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = currentWf.icon,
                                    contentDescription = null,
                                    tint = Color(0xFF0A0A0D),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(
                                        R.string.visual_guide_launch_studio_btn,
                                        stringResource(currentWf.tab.labelRes),
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = Color(0xFF0A0A0D),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_close),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
