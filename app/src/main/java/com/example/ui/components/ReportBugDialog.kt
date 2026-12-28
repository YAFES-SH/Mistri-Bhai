package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedbackType
import com.example.localization.AppLanguage
import com.example.localization.stringsFor

private const val MAX_FEEDBACK_LENGTH = 500
private const val MIN_FEEDBACK_LENGTH = 5

@Composable
fun ReportBugDialog(
    language: AppLanguage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (type: FeedbackType, message: String, deviceInfo: String) -> Unit
) {
    val s = stringsFor(language)
    var selectedType by remember { mutableStateOf(FeedbackType.BUG) }
    var message by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val deviceInfo = remember {
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MODEL}".take(120)
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = if (selectedType == FeedbackType.BUG) {
                    Icons.Rounded.BugReport
                } else {
                    Icons.Rounded.Lightbulb
                },
                contentDescription = null,
                tint = if (selectedType == FeedbackType.BUG) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.secondary
                },
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = s.reportBugDialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeedbackTypeChip(
                        label = s.feedbackTypeBug,
                        selected = selectedType == FeedbackType.BUG,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = { selectedType = FeedbackType.BUG },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feedback_type_bug_chip")
                    )
                    FeedbackTypeChip(
                        label = s.feedbackTypeFeature,
                        selected = selectedType == FeedbackType.FEATURE,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = { selectedType = FeedbackType.FEATURE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("feedback_type_feature_chip")
                    )
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        if (it.length <= MAX_FEEDBACK_LENGTH) {
                            message = it
                            errorText = null
                        }
                    },
                    placeholder = {
                        Text(
                            if (selectedType == FeedbackType.BUG) s.feedbackBugHint else s.feedbackFeatureHint
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    isError = errorText != null,
                    supportingText = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(errorText.orEmpty())
                            Text("${message.length}/$MAX_FEEDBACK_LENGTH")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_message_input")
                )

                Text(
                    text = s.feedbackDeviceNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = message.trim()
                    if (trimmed.length < MIN_FEEDBACK_LENGTH) {
                        errorText = s.feedbackValidationMin
                    } else {
                        onSubmit(selectedType, trimmed, deviceInfo)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("submit_feedback_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(s.submitBtn)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.height(48.dp)
            ) {
                Text(s.cancelBtn)
            }
        }
    )
}

@Composable
private fun FeedbackTypeChip(
    label: String,
    selected: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}
