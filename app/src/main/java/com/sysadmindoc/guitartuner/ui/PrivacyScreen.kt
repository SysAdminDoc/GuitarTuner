package com.sysadmindoc.guitartuner.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.CrashLog
import com.sysadmindoc.guitartuner.R

@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenHeader(title = stringResource(R.string.privacy_title), onBack = onBack)
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.privacy_summary),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PanelShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        PrivacyPoint(
                            title = stringResource(R.string.privacy_point_local_title),
                            body = stringResource(R.string.privacy_point_local_body),
                        )
                        PrivacyPoint(
                            title = stringResource(R.string.privacy_point_recordings_title),
                            body = stringResource(R.string.privacy_point_recordings_body),
                        )
                        PrivacyPoint(
                            title = stringResource(R.string.privacy_point_permissions_title),
                            body = stringResource(R.string.privacy_point_permissions_body),
                        )
                        PrivacyPoint(
                            title = stringResource(R.string.privacy_point_preferences_title),
                            body = stringResource(R.string.privacy_point_preferences_body),
                        )
                    }
                }
                CrashReportsPanel()
                PrimaryButton(
                    text = stringResource(R.string.privacy_done),
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** The crash reports kept on the phone, with Share and Delete. Delete is immediate, with a toast. */
@Composable
private fun CrashReportsPanel() {
    val context = LocalContext.current
    val folder = remember { CrashLog.folder(context) }
    var count by remember { mutableIntStateOf(CrashLog.reports(folder).size) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PanelShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrivacyPoint(
                title = stringResource(R.string.privacy_crash_title),
                body = if (count == 0) {
                    stringResource(R.string.privacy_crash_none)
                } else {
                    stringResource(R.string.privacy_crash_kept, count)
                },
                icon = null,
            )
            if (count > 0) {
                val shareTitle = stringResource(R.string.crash_reports_share_title)
                val noApp = stringResource(R.string.crash_reports_no_app)
                val deleted = stringResource(R.string.crash_reports_deleted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SecondaryButton(
                        text = stringResource(R.string.action_share_crash_reports),
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, CrashLog.combinedText(folder))
                            try {
                                context.startActivity(Intent.createChooser(send, shareTitle))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        text = stringResource(R.string.action_delete_crash_reports),
                        onClick = {
                            CrashLog.deleteAll(folder)
                            count = CrashLog.reports(folder).size
                            Toast.makeText(context, deleted, Toast.LENGTH_SHORT).show()
                        },
                        destructive = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyPoint(
    title: String,
    body: String,
    icon: ImageVector? = TunerIcons.Check,
) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
