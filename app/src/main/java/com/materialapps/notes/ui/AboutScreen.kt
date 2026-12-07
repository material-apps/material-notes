@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val NOTES_REPO_URL = "https://github.com/material-apps/material-notes"
private const val NOTES_ISSUES_URL = "$NOTES_REPO_URL/issues"
private const val ORG_SITE_URL = "https://material-apps.github.io"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    var subScreen by rememberSaveable { mutableStateOf<String?>(null) }
    when (subScreen) {
        null -> AboutContent(
            onBack = onBack,
            onOpenLicenses = { subScreen = "licenses" },
            onOpenLicense = { subScreen = "license:gpl" },
        )

        "licenses" -> {
            BackHandler { subScreen = null }
            LicensesScreen(
                onBack = { subScreen = null },
                onOpenLicense = { key -> subScreen = key },
                onOpenNotices = { subScreen = "notices" },
            )
        }

        "notices" -> {
            BackHandler { subScreen = "licenses" }
            LicenseTextScreen(
                title = stringResource(R.string.licenses_notices),
                assetPath = "licenses/THIRD-PARTY-NOTICES.txt",
                onBack = { subScreen = "licenses" },
            )
        }

        else -> {
            val license = licenseAsset(subScreen.orEmpty())
            if (license != null) {
                BackHandler { subScreen = "licenses" }
                LicenseTextScreen(
                    title = stringResource(license.titleRes),
                    assetPath = license.assetPath,
                    onBack = { subScreen = "licenses" },
                )
            }
        }
    }
}

@Composable
private fun AboutContent(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenLicense: () -> Unit,
) {
    val context = LocalContext.current
    val version = remember(context) { appVersion(context) }
    val shareText = stringResource(R.string.support_share_text)

    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = notesBarColor(),
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_notes_logo),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.about_tagline),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                if (!version.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.version_label, version),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.support_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.support_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AboutLinkRow(
                            iconRes = R.drawable.ic_star,
                            title = stringResource(R.string.support_star),
                            supporting = stringResource(R.string.support_star_desc),
                            external = true,
                            onClick = { openLink(context, NOTES_REPO_URL) },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_bug_report,
                            title = stringResource(R.string.support_bug),
                            supporting = stringResource(R.string.support_bug_desc),
                            external = true,
                            onClick = { openLink(context, NOTES_ISSUES_URL) },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_bulb,
                            title = stringResource(R.string.support_feature),
                            supporting = stringResource(R.string.support_feature_desc),
                            external = true,
                            onClick = { openLink(context, NOTES_ISSUES_URL) },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_code,
                            title = stringResource(R.string.support_contribute),
                            supporting = stringResource(R.string.support_contribute_desc),
                            external = true,
                            onClick = { openLink(context, NOTES_REPO_URL) },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_share,
                            title = stringResource(R.string.support_share),
                            supporting = stringResource(R.string.support_share_desc),
                            external = false,
                            onClick = { shareApp(context, shareText) },
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.more_apps_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.more_apps_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )

                    Row(
                        modifier = Modifier.padding(top = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_material_apps),
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.more_apps_org),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.more_apps_org_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_notes),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.drawer_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.more_apps_notes_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.more_apps_this_app),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { openLink(context, ORG_SITE_URL) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_menu_book),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.more_apps_reader),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.more_apps_reader_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.more_apps_reader_status),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        AboutLinkRow(
                            iconRes = R.drawable.ic_open_in_new,
                            title = stringResource(R.string.more_apps_website),
                            supporting = stringResource(R.string.more_apps_website_desc),
                            external = false,
                            onClick = { openLink(context, ORG_SITE_URL) },
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.privacy_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    PrivacyPoint(stringResource(R.string.privacy_no_permissions))
                    PrivacyPoint(stringResource(R.string.privacy_local))
                    PrivacyPoint(stringResource(R.string.privacy_no_tracking))
                    PrivacyPoint(stringResource(R.string.privacy_backup))
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.license_section),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.license_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.license_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.license_copyright),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AboutLinkRow(
                            iconRes = R.drawable.ic_code,
                            title = stringResource(R.string.license_source),
                            supporting = stringResource(R.string.support_contribute_desc),
                            external = true,
                            onClick = { openLink(context, NOTES_REPO_URL) },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_full),
                            supporting = stringResource(R.string.license_gpl),
                            external = false,
                            onClick = onOpenLicense,
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_menu_book,
                            title = stringResource(R.string.license_open_source),
                            supporting = stringResource(R.string.licenses_third_party),
                            external = false,
                            onClick = onOpenLicenses,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.copyright),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp).padding(top = 4.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun LicensesScreen(
    onBack: () -> Unit,
    onOpenLicense: (String) -> Unit,
    onOpenNotices: () -> Unit,
) {
    val context = LocalContext.current
    Scaffold(
        containerColor = notesPageColor(),
        topBar = { LicenseTopBar(stringResource(R.string.licenses_title), onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.licenses_app),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.license_gpl),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.license_copyright),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_full),
                            supporting = stringResource(R.string.license_gpl),
                            external = false,
                            onClick = { onOpenLicense("license:gpl") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_code,
                            title = stringResource(R.string.license_source),
                            supporting = stringResource(R.string.support_contribute_desc),
                            external = true,
                            onClick = { openLink(context, NOTES_REPO_URL) },
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.licenses_third_party),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_component_androidx),
                            supporting = stringResource(R.string.license_apache),
                            external = false,
                            onClick = { onOpenLicense("license:apache") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_component_kotlin),
                            supporting = stringResource(R.string.license_apache),
                            external = false,
                            onClick = { onOpenLicense("license:apache") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_component_materialkolor),
                            supporting = stringResource(R.string.license_mit_copyright),
                            external = false,
                            onClick = { onOpenLicense("license:mit") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_component_poko),
                            supporting = stringResource(R.string.license_apache),
                            external = false,
                            onClick = { onOpenLicense("license:apache") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_component_robotoflex),
                            supporting = stringResource(R.string.license_ofl_copyright),
                            external = false,
                            onClick = { onOpenLicense("license:ofl") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_info,
                            title = stringResource(R.string.license_component_symbols),
                            supporting = stringResource(R.string.license_apache),
                            external = false,
                            onClick = { onOpenLicense("license:apache") },
                        )
                        AboutLinkRow(
                            iconRes = R.drawable.ic_menu_book,
                            title = stringResource(R.string.licenses_notices),
                            supporting = stringResource(R.string.license_view),
                            external = false,
                            onClick = onOpenNotices,
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.licenses_permissions),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.licenses_permissions_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LicenseTextScreen(
    title: String,
    assetPath: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val content by produceState<Pair<Boolean, String?>>(
        initialValue = false to null,
        assetPath,
    ) {
        value = withContext(Dispatchers.IO) {
            true to runCatching {
                context.assets.open(assetPath).bufferedReader().use { it.readText() }
            }.getOrNull()
        }
    }
    Scaffold(
        containerColor = notesPageColor(),
        topBar = { LicenseTopBar(title, onBack) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val (loaded, text) = content
            when {
                !loaded -> Unit
                text == null -> Text(
                    text = stringResource(R.string.license_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                ) {
                    SelectionContainer {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = notesBarColor(),
        ),
    )
}

private data class LicenseAsset(@StringRes val titleRes: Int, val assetPath: String)

private fun licenseAsset(route: String): LicenseAsset? = when (route) {
    "license:gpl" -> LicenseAsset(R.string.license_gpl, "licenses/GPL-3.0.txt")
    "license:apache" -> LicenseAsset(R.string.license_apache, "licenses/Apache-2.0.txt")
    "license:mit" -> LicenseAsset(R.string.license_mit, "licenses/MIT.txt")
    "license:ofl" -> LicenseAsset(R.string.license_ofl, "licenses/OFL-1.1.txt")
    else -> null
}

@Composable
private fun AboutLinkRow(
    @DrawableRes iconRes: Int,
    title: String,
    supporting: String,
    external: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (external) {
            Icon(
                painter = painterResource(R.drawable.ic_open_in_new),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PrivacyPoint(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        )
    }
}

private fun openLink(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun shareApp(context: Context, text: String) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, null))
    }
}

@Suppress("DEPRECATION")
private fun appVersion(context: Context): String? = runCatching {
    context.packageManager
        .getPackageInfo(context.packageName, 0)
        .versionName
}.getOrNull()
