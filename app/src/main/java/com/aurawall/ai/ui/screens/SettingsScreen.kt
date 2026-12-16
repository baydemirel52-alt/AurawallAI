package com.aurawall.ai.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurawall.ai.data.AppSettings
import com.aurawall.ai.data.AutoChangeMode
import com.aurawall.ai.data.CloudflarePresets
import com.aurawall.ai.data.ImageProvider
import com.aurawall.ai.data.WallpaperStyle
import com.aurawall.ai.data.WallpaperTarget
import com.aurawall.ai.ui.MainUiState
import com.aurawall.ai.ui.theme.AuraCyan
import com.aurawall.ai.ui.theme.AuraGreen
import com.aurawall.ai.ui.theme.AuraPurple
import com.aurawall.ai.ui.theme.SurfaceDark
import com.aurawall.ai.ui.theme.SurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onSaveSettings: (AppSettings) -> Unit,
    onTestGemini: (String, String) -> Unit,
    onTestCloudflare: (String, String) -> Unit,
    onFetchModels: (String) -> Unit
) {
    var imageProvider by remember(state.settings.imageProvider) { mutableStateOf(state.settings.imageProvider) }
    var apiKey by remember(state.settings.apiKey) { mutableStateOf(state.settings.apiKey) }
    var textModel by remember(state.settings.textModel) { mutableStateOf(state.settings.textModel) }
    var imageModel by remember(state.settings.imageModel) { mutableStateOf(state.settings.imageModel) }

    var cfAccountId by remember(state.settings.cloudflareAccountId) { mutableStateOf(state.settings.cloudflareAccountId) }
    var cfApiToken by remember(state.settings.cloudflareApiToken) { mutableStateOf(state.settings.cloudflareApiToken) }
    var cfModel by remember(state.settings.cloudflareModel) { mutableStateOf(state.settings.cloudflareModel) }
    var cfSteps by remember(state.settings.cloudflareSteps) { mutableIntStateOf(state.settings.cloudflareSteps) }

    var enhanceEnabled by remember(state.settings.enhancePromptEnabled) { mutableStateOf(state.settings.enhancePromptEnabled) }
    var exactFit by remember(state.settings.exactScreenFit) { mutableStateOf(state.settings.exactScreenFit) }
    var clockSafeDefault by remember(state.settings.clockSafeDefault) { mutableStateOf(state.settings.clockSafeDefault) }

    var autoEnabled by remember(state.settings.autoChangeEnabled) { mutableStateOf(state.settings.autoChangeEnabled) }
    var autoInterval by remember(state.settings.autoChangeIntervalHours) { mutableIntStateOf(state.settings.autoChangeIntervalHours) }
    var autoMode by remember(state.settings.autoChangeMode) { mutableStateOf(state.settings.autoChangeMode) }
    var autoTarget by remember(state.settings.autoChangeTarget) { mutableStateOf(state.settings.autoChangeTarget) }
    var autoStyle by remember(state.settings.autoChangeStyle) { mutableStateOf(state.settings.autoChangeStyle) }
    var autoHint by remember(state.settings.autoChangeThemeHint) { mutableStateOf(state.settings.autoChangeThemeHint) }
    var autoWifiOnly by remember(state.settings.autoChangeWifiOnly) { mutableStateOf(state.settings.autoChangeWifiOnly) }

    var showGeminiKey by remember { mutableStateOf(false) }
    var showCfToken by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Ayarlar & Motor Seçimi",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Section 1: Image Generation Engine Selector
        Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = AuraGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Görsel Çizim Motoru", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Text(
                    text = "Kart bağlamadan günlük ücretsiz kullanım için Cloudflare AI seçili kalsın. Fikir ve Türkçe prompt geliştirme yine ücretsiz Gemini ile çalışır.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ImageProvider.entries.forEach { provider ->
                        val selected = imageProvider == provider
                        FilterChip(
                            selected = selected,
                            onClick = { imageProvider = provider },
                            label = {
                                Text(
                                    text = provider.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (provider == ImageProvider.CLOUDFLARE_FREE) AuraGreen else AuraPurple,
                                selectedLabelColor = Color(0xFF091A14)
                            )
                        )
                    }
                }

                if (imageProvider == ImageProvider.CLOUDFLARE_FREE) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    Text(
                        text = "dash.cloudflare.com → AI → Workers AI → Use REST API ekranından Account ID ve API Token al (kredi kartı gerekmez).",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = cfAccountId,
                        onValueChange = { cfAccountId = it },
                        label = { Text("Cloudflare Account ID") },
                        placeholder = { Text("32 karakterlik hesap kimliği") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = cfApiToken,
                        onValueChange = { cfApiToken = it },
                        label = { Text("Cloudflare Workers AI API Token") },
                        singleLine = true,
                        visualTransformation = if (showCfToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCfToken = !showCfToken }) {
                                Icon(
                                    imageVector = if (showCfToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Göster/Gizle"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Text("Hazır Ücretsiz Modeller:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AuraGreen)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CloudflarePresets.list.forEach { preset ->
                            FilterChip(
                                selected = cfModel == preset.id,
                                onClick = { cfModel = preset.id },
                                label = { Text(preset.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    CloudflarePresets.list.find { it.id == cfModel }?.let { activePreset ->
                        Text(
                            text = activePreset.note,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = cfModel,
                        onValueChange = { cfModel = it },
                        label = { Text("Cloudflare Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (cfModel.contains("flux-1-schnell", ignoreCase = true)) {
                        Text("Flux Kalite Adımı (Steps):", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4 to "4 (Hızlı)", 6 to "6 (Dengeli)", 8 to "8 (En Keskin)").forEach { (step, lbl) ->
                                FilterChip(
                                    selected = cfSteps == step,
                                    onClick = { cfSteps = step },
                                    label = { Text(lbl, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { onTestCloudflare(cfAccountId, cfApiToken) },
                        enabled = !state.isCheckingApi && cfAccountId.isNotBlank() && cfApiToken.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.isCheckingApi) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AuraGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cloudflare Bağlantısını Test Et", fontSize = 13.sp, color = AuraGreen)
                        }
                    }
                }
            }
        }

        // Section 2: Gemini Brain & Prompt Configuration
        Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = AuraPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Gemini Beyin & Prompt Motoru", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Text(
                    text = "Türkçe tariflerini geliştirmek, 'Şaşırt Beni' fikirleri üretmek ve referans fotoğrafları analiz etmek için ücretsiz metin modelini kullanır.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Google AI Studio API Key") },
                    singleLine = true,
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Göster/Gizle"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = textModel,
                    onValueChange = { textModel = it },
                    label = { Text("Fikir & Prompt Modeli (Ücretsiz Metin)") },
                    supportingText = { Text("Örn: gemini-3.5-flash-lite") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (imageProvider == ImageProvider.GEMINI_PAID) {
                    OutlinedTextField(
                        value = imageModel,
                        onValueChange = { imageModel = it },
                        label = { Text("Gemini Görsel Üretim Modeli (Faturalı)") },
                        supportingText = {
                            Text("Örn: gemini-3.1-flash-image veya imagen-3.0-generate-002")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onTestGemini(apiKey, textModel) },
                        enabled = !state.isCheckingApi && apiKey.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.isCheckingApi) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gemini Test Et", fontSize = 12.sp)
                        }
                    }

                    OutlinedButton(
                        onClick = { onFetchModels(apiKey) },
                        enabled = !state.isCheckingApi && apiKey.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Modelleri Tara", fontSize = 12.sp, color = AuraCyan)
                    }
                }

                if (state.availableModels.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Text(
                        text = "Hesabında Açık Gemini Modelleri (Dokunup seç):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AuraCyan
                    )
                    val textCandidates = state.availableModels.filter {
                        it.id.contains("flash", true) && !it.id.contains("image", true)
                    }.take(8)

                    if (textCandidates.isNotEmpty()) {
                        Text("Metin / Fikir Modelleri:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            textCandidates.forEach { m ->
                                FilterChip(
                                    selected = textModel == m.id,
                                    onClick = { textModel = m.id },
                                    label = { Text(m.id, fontSize = 11.sp) }
                                )
                            }
                        }
                    }

                    if (imageProvider == ImageProvider.GEMINI_PAID) {
                        val imageCandidates = state.availableModels.filter {
                            it.id.contains("image", true) || it.id.contains("imagen", true)
                        }
                        if (imageCandidates.isNotEmpty()) {
                            Text("Görsel Modelleri:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                imageCandidates.forEach { m ->
                                    FilterChip(
                                        selected = imageModel == m.id,
                                        onClick = { imageModel = m.id },
                                        label = { Text(m.id, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Quality & Display Engine
        Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = AuraCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Görüntü & Ekran Motoru", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                SettingSwitchRow(
                    title = "Akıllı Prompt Geliştirici",
                    subtitle = "Kısa Türkçe tariflerini profesyonel sanat yönetmeni promptuna çevirir",
                    checked = enhanceEnabled,
                    onCheckedChange = { enhanceEnabled = it }
                )

                SettingSwitchRow(
                    title = "Birebir Ekran Sabitleme (${state.screenInfo.widthPx}×${state.screenInfo.heightPx})",
                    subtitle = "Launcher paralaks zoom kaymasını azaltır, görseli sündürmeden tam oturtur",
                    checked = exactFit,
                    onCheckedChange = { exactFit = it }
                )

                SettingSwitchRow(
                    title = "Varsayılan Saat Dostu Mod",
                    subtitle = "Yeni tasarımlarda üst kısım otomatik sade bırakılır",
                    checked = clockSafeDefault,
                    onCheckedChange = { clockSafeDefault = it }
                )
            }
        }

        // Section 4: Automated Background Wallpaper Changer
        Surface(color = SurfaceDark, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = AuraPurple)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Otomatik Duvar Kağıdı Değiştirici", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                SettingSwitchRow(
                    title = "Zamanlayıcıyı Etkinleştir",
                    subtitle = "Belirlediğin aralıklarla duvar kağıdını arka planda otomatik yeniler",
                    checked = autoEnabled,
                    onCheckedChange = { autoEnabled = it }
                )

                if (autoEnabled) {
                    Surface(color = SurfaceElevated, shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Mod", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AutoChangeMode.entries.forEach { m ->
                                    FilterChip(
                                        selected = autoMode == m,
                                        onClick = { autoMode = m },
                                        label = { Text(m.label, fontSize = 11.sp) }
                                    )
                                }
                            }

                            Text("Değişim Sıklığı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(6 to "6 Saat", 12 to "12 Saat", 24 to "Günlük", 72 to "3 Günde 1").forEach { (h, label) ->
                                    FilterChip(
                                        selected = autoInterval == h,
                                        onClick = { autoInterval = h },
                                        label = { Text(label, fontSize = 12.sp) }
                                    )
                                }
                            }

                            Text("Hangi Ekran?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WallpaperTarget.entries.forEach { t ->
                                    FilterChip(
                                        selected = autoTarget == t,
                                        onClick = { autoTarget = t },
                                        label = { Text(t.label, fontSize = 12.sp) }
                                    )
                                }
                            }

                            if (autoMode == AutoChangeMode.AI_GENERATE) {
                                Text("Otomatik Üretim Tarzı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WallpaperStyle.entries.forEach { st ->
                                        FilterChip(
                                            selected = autoStyle == st,
                                            onClick = { autoStyle = st },
                                            label = { Text(st.label, fontSize = 11.sp) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = autoHint,
                                    onValueChange = { autoHint = it },
                                    label = { Text("Tema İpucu (Opsiyonel)") },
                                    placeholder = { Text("Örn: karanlık doğa, minimalist uzay...") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                SettingSwitchRow(
                                    title = "Sadece Wi-Fi Bağlıyken Üret",
                                    subtitle = "Mobil veriyi korumak için önerilir",
                                    checked = autoWifiOnly,
                                    onCheckedChange = { autoWifiOnly = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Save All Settings Button
        Button(
            onClick = {
                onSaveSettings(
                    AppSettings(
                        imageProvider = imageProvider,
                        apiKey = apiKey,
                        textModel = textModel,
                        imageModel = imageModel,
                        cloudflareAccountId = cfAccountId,
                        cloudflareApiToken = cfApiToken,
                        cloudflareModel = cfModel,
                        cloudflareSteps = cfSteps,
                        clockSafeDefault = clockSafeDefault,
                        enhancePromptEnabled = enhanceEnabled,
                        exactScreenFit = exactFit,
                        autoChangeEnabled = autoEnabled,
                        autoChangeIntervalHours = autoInterval,
                        autoChangeMode = autoMode,
                        autoChangeTarget = autoTarget,
                        autoChangeStyle = autoStyle,
                        autoChangeThemeHint = autoHint,
                        autoChangeWifiOnly = autoWifiOnly
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AuraPurple,
                contentColor = Color(0xFF120B29)
            )
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tüm Ayarları Kaydet", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
