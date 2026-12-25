package casa.nuviofy.tv.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import casa.nuviofy.tv.data.InterfacePreference
import casa.nuviofy.tv.data.NUVIO_DEFAULT_SERVER_URL
import casa.nuviofy.tv.data.NUVIO_TV_LINK_WEB_URL
import casa.nuviofy.tv.data.NuvioAuthStatus
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.theme.ErrorCoral
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NuvioLoginScreen(
    state: NuviofyUiState,
    onBack: () -> Unit,
    onSignInEmail: (serverUrl: String, apiKey: String, email: String, password: String) -> Unit,
    onSignUpEmail: (serverUrl: String, apiKey: String, email: String, password: String, displayName: String) -> Unit,
    onSignInToken: (serverUrl: String, apiKey: String, token: String) -> Unit,
    onStartTvPairing: (serverUrl: String, apiKey: String) -> Unit,
    onCancelTvPairing: () -> Unit,
    onRefreshSession: () -> Unit,
    onSignOut: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val session = state.nuvioSession
    val authStatus = state.nuvioAuthStatus
    val isLoading = authStatus is NuvioAuthStatus.Loading
    val errorMsg = (authStatus as? NuvioAuthStatus.Error)?.message

    var isCreateAccount by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(session?.email.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }
    var serverUrl by remember(session?.serverUrl) {
        mutableStateOf(session?.serverUrl?.ifBlank { NUVIO_DEFAULT_SERVER_URL } ?: NUVIO_DEFAULT_SERVER_URL)
    }
    var apiKey by remember(session?.apiKey) {
        mutableStateOf(session?.apiKey.orEmpty())
    }
    var showServerConfig by remember { mutableStateOf(false) }

    LaunchedEffect(errorMsg) {
        if (errorMsg != null && (
                errorMsg.contains("api key", ignoreCase = true) ||
                    errorMsg.contains("apikey", ignoreCase = true) ||
                    errorMsg.contains("server url", ignoreCase = true) ||
                    errorMsg.contains("401") ||
                    errorMsg.contains("404")
                )
        ) {
            showServerConfig = true
        }
    }

    fun copyToClipboard(label: String, text: String, toastMessage: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun pasteFromClipboard(): String {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        return clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val defaultTab = remember(maxWidth >= 600.dp, state.settings.interfacePreference) {
            if (state.settings.interfacePreference == InterfacePreference.TV || maxWidth >= 600.dp) 1 else 0
        }
        var selectedTab by remember(defaultTab) { mutableIntStateOf(defaultTab) } // 0 = Email, 1 = TV Pair, 2 = Token

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 48.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("nuvio_login_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = str.back,
                                tint = TextPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (str.isGreek) "Σύνδεση Nuvio TV" else "Nuvio TV Login",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = str.nuvioAccountOptional,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            // Error Banner
            if (errorMsg != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ErrorCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorCoral,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearError) {
                                Text(if (str.isGreek) "Κλείσιμο" else "Dismiss", color = ErrorCoral)
                            }
                        }
                    }
                }
            }

            // Active Signed-In Session Card
            if (session != null && session.isSignedIn) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nuvio_signed_in_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(50.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = session.displayName.firstOrNull()?.uppercase() ?: "N",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = session.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = if (str.isGreek) "Συνδεδεμένο" else "Connected",
                                            tint = LiveEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (session.email.isNotBlank()) {
                                        Text(
                                            text = session.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${if (str.isGreek) "Διακομιστής" else "Server"}: ${session.serverUrl}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRefreshSession,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, IceSecondary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("nuvio_refresh_session_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = IceSecondary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = IceSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(str.refresh, color = TextPrimary)
                                }

                                OutlinedButton(
                                    onClick = onSignOut,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCoral),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("nuvio_sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(str.signOut)
                                }
                            }
                        }
                    }
                }
            } else {
                // Method Selector Chips
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            Triple(1, if (str.isGreek) "Σύζευξη TV" else "TV Pairing", Icons.Filled.Tv to "nuvio_mode_tv_link"),
                            Triple(0, "Email", Icons.Filled.Email to "nuvio_mode_email"),
                            Triple(2, "Token", Icons.Filled.Key to "nuvio_mode_token")
                        )
                        modes.forEach { (idx, label, iconAndTag) ->
                            val (icon, tag) = iconAndTag
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = {
                                    onClearError()
                                    selectedTab = idx
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = ObsidianBg,
                                    selectedLeadingIconColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(tag)
                            )
                        }
                    }
                }

                // Tab Content
                when (selectedTab) {
                    0 -> item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = ObsidianSurfaceVariant,
                            border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isCreateAccount) {
                                            if (str.isGreek) "Δημιουργία λογαριασμού" else "Create Nuvio Account"
                                        } else {
                                            if (str.isGreek) "Σύνδεση με λογαριασμό Nuvio" else "Sign in with Nuvio Account"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { isCreateAccount = !isCreateAccount },
                                        modifier = Modifier.testTag("nuvio_toggle_signup_button")
                                    ) {
                                        Text(
                                            if (isCreateAccount) {
                                                if (str.isGreek) "Έχω λογαριασμό" else "Have account?"
                                            } else {
                                                if (str.isGreek) "Εγγραφή" else "Create account"
                                            }
                                        )
                                    }
                                }

                                if (isCreateAccount) {
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it },
                                        label = { Text(if (str.isGreek) "Όνομα εμφάνισης" else "Display Name") },
                                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = nuvioTextFieldColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("nuvio_display_name_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text("Email") },
                                    placeholder = { Text("you@example.com", color = TextMuted) },
                                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = nuvioTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nuvio_email_input")
                                )

                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(if (str.isGreek) "Κωδικός πρόσβασης" else "Password") },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = if (showPassword) {
                                                    if (str.isGreek) "Απόκρυψη κωδικού" else "Hide password"
                                                } else {
                                                    if (str.isGreek) "Εμφάνιση κωδικού" else "Show password"
                                                }
                                            )
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (isCreateAccount) {
                                                onSignUpEmail(serverUrl, apiKey, email, password, displayName)
                                            } else {
                                                onSignInEmail(serverUrl, apiKey, email, password)
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = nuvioTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nuvio_password_input")
                                )

                                Button(
                                    onClick = {
                                        if (isCreateAccount) {
                                            onSignUpEmail(serverUrl, apiKey, email, password, displayName)
                                        } else {
                                            onSignInEmail(serverUrl, apiKey, email, password)
                                        }
                                    },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("nuvio_email_submit_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = ObsidianBg
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (str.isGreek) "Σύνδεση…" else "Connecting…",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Login,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isCreateAccount) {
                                                if (str.isGreek) "Δημιουργία λογαριασμού" else "Create Nuvio Account"
                                            } else {
                                                str.nuvioSignInButton
                                            },
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> item {
                        val pairing = state.tvPairingSession
                        var remainingSec by remember(pairing?.deviceCode, pairing?.expiresInSec) {
                            mutableIntStateOf(pairing?.expiresInSec ?: 0)
                        }
                        LaunchedEffect(pairing?.deviceCode, state.isPollingTvPairing) {
                            if (pairing != null && state.isPollingTvPairing) {
                                while (remainingSec > 0) {
                                    delay(1000L)
                                    remainingSec -= 1
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = ObsidianSurfaceVariant,
                            border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (str.isGreek) "Σύζευξη συσκευής via Nuvio TV Web" else "Pair Device via Nuvio TV Web",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (str.isGreek) {
                                        "1. Δημιουργήστε κωδικό σύζευξης TV.\n2. Ανοίξτε το nuvio.tv/tv-login σε κινητό ή υπολογιστή.\n3. Εγκρίνετε τον κωδικό για αυτόματη σύνδεση."
                                    } else {
                                        "1. Generate a one-time TV pairing code.\n2. Open nuvio.tv/tv-login on your phone or computer.\n3. Approve the code to sign in automatically."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                if (pairing != null) {
                                    val mins = remainingSec / 60
                                    val secs = remainingSec % 60
                                    val timerText = String.format(Locale.US, "%d:%02d", mins, secs)

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        color = ObsidianSurface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (str.isGreek) "ΚΩΔΙΚΟΣ ΣΥΖΕΥΞΗΣ" else "PAIRING CODE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = IceSecondary
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = ObsidianBg
                                                ) {
                                                    Text(
                                                        text = timerText,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = FontFamily.Monospace
                                                        ),
                                                        color = TextSecondary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = pairing.code,
                                                style = MaterialTheme.typography.displayMedium.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    letterSpacing = 4.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("nuvio_tv_pairing_code")
                                            )
                                            if (state.isPollingTvPairing) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = IceSecondary
                                                    )
                                                    Text(
                                                        text = if (str.isGreek) {
                                                            "Αναμονή επιβεβαίωσης…"
                                                        } else {
                                                            "Waiting for approval in browser…"
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        copyToClipboard(
                                                            label = "Nuvio TV Code",
                                                            text = pairing.code,
                                                            toastMessage = if (str.isGreek) "Ο κωδικός αντιγράφηκε" else "Pairing code copied"
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("nuvio_tv_copy_code_button")
                                                ) {
                                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (str.isGreek) "Αντιγραφή κωδικού" else "Copy Code")
                                                }
                                                TextButton(
                                                    onClick = {
                                                        copyToClipboard(
                                                            label = "Nuvio TV Link",
                                                            text = pairing.verifyUrl,
                                                            toastMessage = if (str.isGreek) "Ο σύνδεσμος αντιγράφηκε" else "Pairing link copied"
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("nuvio_tv_copy_link_button")
                                                ) {
                                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (str.isGreek) "Αντιγραφή συνδέσμου" else "Copy Link")
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { uriHandler.openUri(pairing.verifyUrl) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = ObsidianBg
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("nuvio_tv_open_pairing_url_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (str.isGreek) "Άνοιγμα" else "Open Link")
                                        }
                                        OutlinedButton(
                                            onClick = onCancelTvPairing,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("nuvio_tv_cancel_pairing_button")
                                        ) {
                                            Text(str.cancel, color = TextSecondary)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { onStartTvPairing(serverUrl, apiKey) },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = ObsidianBg
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("nuvio_tv_pair_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = ObsidianBg
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (str.isGreek) "Αίτημα κωδικού…" else "Requesting code…")
                                        } else {
                                            Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (str.isGreek) "Δημιουργία κωδικού TV" else "Generate TV Pairing Code")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { uriHandler.openUri(NUVIO_TV_LINK_WEB_URL) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("nuvio_tv_open_web_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = IceSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (str.isGreek) "Άνοιγμα nuvio.tv/tv-login" else "Open nuvio.tv/tv-login",
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = ObsidianSurfaceVariant,
                            border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (str.isGreek) "Σύνδεση με Session Token" else "Sign in with Session Token",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (str.isGreek) {
                                        "Επικολλήστε ένα JWT access token από τη συνεδρία Nuvio TV για επιβεβαίωση και σύνδεση."
                                    } else {
                                        "Paste a Nuvio JWT access token from your Nuvio TV web session to verify and attach your account locally."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                OutlinedTextField(
                                    value = tokenInput,
                                    onValueChange = { tokenInput = it },
                                    label = { Text(if (str.isGreek) "Token πρόσβασης Nuvio" else "Nuvio Access Token") },
                                    placeholder = { Text("eyJ…", color = TextMuted) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                val pasted = pasteFromClipboard()
                                                if (pasted.isNotBlank()) tokenInput = pasted
                                            },
                                            modifier = Modifier.testTag("nuvio_token_paste_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentPaste,
                                                contentDescription = if (str.isGreek) "Επικόλληση" else "Paste token"
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = nuvioTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nuvio_token_input")
                                )
                                Button(
                                    onClick = { onSignInToken(serverUrl, apiKey, tokenInput) },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = ObsidianBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("nuvio_token_submit_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = ObsidianBg
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (str.isGreek) "Επιβεβαίωση…" else "Verifying…")
                                    } else {
                                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (str.isGreek) "Επιβεβαίωση & Σύνδεση" else "Verify & Sign In")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible Server & Publishable Key Configuration
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showServerConfig = !showServerConfig }
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (str.isGreek) "Διακομιστής Nuvio & API Key" else "Nuvio Server & API Key",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = serverUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (showServerConfig) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (str.isGreek) "Ρυθμίσεις διακομιστή" else "Toggle server configuration",
                                tint = TextSecondary
                            )
                        }

                        AnimatedVisibility(visible = showServerConfig) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = serverUrl,
                                    onValueChange = { serverUrl = it },
                                    label = { Text(if (str.isGreek) "URL διακομιστή Nuvio API" else "Nuvio API Server URL") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = nuvioTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nuvio_server_url_input")
                                )
                                OutlinedTextField(
                                    value = apiKey,
                                    onValueChange = { apiKey = it },
                                    label = {
                                        Text(
                                            if (str.isGreek) "Δημόσιο API Key (αν απαιτείται)" else "Publishable / Anon API Key (if required)"
                                        )
                                    },
                                    placeholder = { Text("sb_publishable_…", color = TextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = nuvioTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nuvio_api_key_input")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun nuvioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = ObsidianOutlineSubtle,
    focusedContainerColor = ObsidianBg.copy(alpha = 0.5f),
    unfocusedContainerColor = ObsidianBg.copy(alpha = 0.5f)
)
