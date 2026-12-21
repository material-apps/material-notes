@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialapps.notes.NotesFontFamily
import com.materialapps.notes.R
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val NOTES_REPO_URL = "https://github.com/material-apps/material-notes"
private const val ORG_SITE_URL = "https://material-apps.github.io"
private const val BMC_URL = "https://buymeacoffee.com/potatameister"
private const val SPONSORS_URL = "https://github.com/sponsors/potatameister"
// Per-app privacy policy URL; published at material-apps.github.io/privacy/material-notes/.
private const val PRIVACY_URL = "https://material-apps.github.io/privacy/material-notes"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    var subScreen by rememberSaveable { mutableStateOf<String?>(null) }
    when (subScreen) {
        null -> AboutContent(
            onBack = onBack,
            onOpenLicenses = { subScreen = "licenses" },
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
) {
    val context = LocalContext.current
    val version = remember(context) { appVersion(context) }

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
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_notes_logo),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                )
                Text(
                    text = stringResource(R.string.drawer_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (!version.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.version_label, version),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            AboutCard {
                Text(
                    text = stringResource(R.string.about_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            AboutCard {
                Text(
                    text = stringResource(R.string.privacy_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.about_data_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                AboutLinkRow(
                    leading = { RowIcon(R.drawable.ic_lock) },
                    title = stringResource(R.string.privacy_policy),
                    supporting = stringResource(R.string.privacy_policy_desc),
                    external = true,
                    onClick = { openLink(context, PRIVACY_URL) },
                )
                AboutLinkRow(
                    leading = { RowIcon(R.drawable.ic_code) },
                    title = stringResource(R.string.source_code),
                    supporting = stringResource(R.string.source_code_desc),
                    external = true,
                    onClick = { openLink(context, NOTES_REPO_URL) },
                )
                AboutLinkRow(
                    leading = { RowIcon(R.drawable.ic_menu_book) },
                    title = stringResource(R.string.libraries_licenses),
                    supporting = stringResource(R.string.libraries_licenses_desc),
                    external = false,
                    chevron = true,
                    onClick = onOpenLicenses,
                )
            }

            AboutCard {
                Text(
                    text = stringResource(R.string.support_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.support_donate_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                AboutLinkRow(
                    leading = { RowIcon(R.drawable.ic_bmc) },
                    title = stringResource(R.string.support_coffee),
                    supporting = stringResource(R.string.support_coffee_desc),
                    external = true,
                    onClick = { openLink(context, BMC_URL) },
                )
                AboutLinkRow(
                    leading = { RowIcon(R.drawable.ic_github) },
                    title = stringResource(R.string.support_sponsor),
                    supporting = stringResource(R.string.support_sponsor_desc),
                    external = true,
                    onClick = { openLink(context, SPONSORS_URL) },
                )
                AboutLinkRow(
                    leading = { RowIcon(R.drawable.ic_star) },
                    title = stringResource(R.string.support_more_ways),
                    supporting = stringResource(R.string.support_more_ways_desc),
                    external = true,
                    onClick = { openLink(context, NOTES_REPO_URL) },
                )
            }

            val moreShape = MaterialTheme.shapes.extraLarge
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(moreShape)
                    .clickable(role = Role.Button) { openLink(context, ORG_SITE_URL) },
                shape = moreShape,
                color = notesCardColor(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.more_apps_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_material_apps),
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.more_apps_org),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.more_apps_row_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_open_in_new),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AboutCard {
                Text(
                    text = stringResource(R.string.contact_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ContactItem(
                        iconRes = R.drawable.ic_github,
                        label = stringResource(R.string.contact_github),
                        onClick = { openLink(context, NOTES_REPO_URL) },
                    )
                    ContactItem(
                        iconRes = R.drawable.ic_x,
                        label = stringResource(R.string.contact_x),
                        onClick = { openLink(context, "https://x.com/potatameister") },
                    )
                    ContactItem(
                        iconRes = R.drawable.ic_discord,
                        label = stringResource(R.string.contact_discord),
                        onClick = { openLink(context, "https://discord.gg/dSPXHWtHAX") },
                    )
                    ContactItem(
                        iconRes = R.drawable.ic_mail,
                        label = stringResource(R.string.contact_mail),
                        onClick = { openLink(context, "mailto:potata@tuta.io") },
                    )
                }
            }

            Text(
                text = stringResource(R.string.license_copyright),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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
    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
            LicenseTopBar(
                stringResource(R.string.licenses_title),
                onBack,
                readabilityTitle = true,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.licenses_app),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.license_gpl),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.license_copyright),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_full),
                        supporting = stringResource(R.string.license_gpl),
                        onClick = { onOpenLicense("license:gpl") },
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesCardColor(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.licenses_third_party),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_androidx),
                        supporting = stringResource(R.string.license_apache),
                        onClick = { onOpenLicense("license:apache") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_kotlin),
                        supporting = stringResource(R.string.license_apache),
                        onClick = { onOpenLicense("license:apache") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_materialkolor),
                        supporting = stringResource(R.string.license_mit_copyright),
                        onClick = { onOpenLicense("license:mit") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_mcu),
                        supporting = stringResource(R.string.license_apache),
                        onClick = { onOpenLicense("license:apache") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_poko),
                        supporting = stringResource(R.string.license_apache),
                        onClick = { onOpenLicense("license:apache") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_unbounded),
                        supporting = stringResource(R.string.license_ofl_copyright),
                        onClick = { onOpenLicense("license:ofl") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_inter),
                        supporting = stringResource(R.string.license_ofl_copyright),
                        onClick = { onOpenLicense("license:ofl") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_symbols),
                        supporting = stringResource(R.string.license_apache),
                        onClick = { onOpenLicense("license:apache") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_component_brand),
                        supporting = stringResource(R.string.license_view),
                        onClick = onOpenNotices,
                    )
                    LicenseRow(
                        title = stringResource(R.string.license_ccby),
                        supporting = stringResource(R.string.license_view),
                        onClick = { onOpenLicense("license:ccby") },
                    )
                    LicenseRow(
                        title = stringResource(R.string.licenses_notices),
                        supporting = stringResource(R.string.license_view),
                        onClick = onOpenNotices,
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
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp,
                                letterSpacing = 0.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseTopBar(
    title: String,
    onBack: () -> Unit,
    readabilityTitle: Boolean = false,
) {
    TopAppBar(
        title = {
            if (readabilityTitle) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = NotesFontFamily),
                )
            } else {
                Text(title)
            }
        },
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
    "license:ccby" -> LicenseAsset(R.string.license_ccby, "licenses/CC-BY-4.0.txt")
    else -> null
}

@Composable
private fun AboutCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = notesCardColor(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}

@Composable
private fun AboutLinkRow(
    leading: @Composable () -> Unit,
    title: String,
    supporting: String,
    external: Boolean,
    chevron: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            leading()
        }
        Column(
            modifier = Modifier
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
        if (chevron) {
            Icon(
                painter = painterResource(R.drawable.ic_keyboard_arrow_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        } else if (external) {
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
private fun LicenseRow(
    title: String,
    supporting: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
        Icon(
            painter = painterResource(R.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun RowIcon(@DrawableRes iconRes: Int) {
    Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(24.dp),
    )
}

@Composable
private fun RowScope.ContactItem(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 6.dp)
                .clearAndSetSemantics {},
        )
    }
}

private fun openLink(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

@Suppress("DEPRECATION")
private fun appVersion(context: Context): String? = runCatching {
    context.packageManager
        .getPackageInfo(context.packageName, 0)
        .versionName
}.getOrNull()
