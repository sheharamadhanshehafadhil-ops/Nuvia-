package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary

enum class QuickToolType(val titleSw: String, val icon: ImageVector) {
    AD_POSTER_CREATOR("Matangazo & Picha za Biashara", Icons.Default.Campaign),
    LETTER_BUILDER("Barua Rasmi / CV", Icons.Default.Description),
    SUMMARIZER("Muhtasari wa Haraka", Icons.Default.Summarize),
    TRANSLATOR("Mtafsiri wa Lugha 50+", Icons.Default.Language),
    STORY_CREATOR("Mtunzi wa Simulizi", Icons.Default.Movie)
}

@Composable
fun QuickToolsDialog(
    initialTool: QuickToolType = QuickToolType.AD_POSTER_CREATOR,
    onDismiss: () -> Unit,
    onGeneratePrompt: (String) -> Unit
) {
    var selectedTool by remember { mutableStateOf(initialTool) }

    // State for Ad & Image Poster Creator
    var adBusinessName by remember { mutableStateOf("") }
    var adProductDescription by remember { mutableStateOf("") }
    var adTargetAudience by remember { mutableStateOf("") }
    var adPlatform by remember { mutableStateOf("WhatsApp & Instagram Posters") }
    var adVisualIdea by remember { mutableStateOf("") }

    // State for Letter Builder
    var letterRecipient by remember { mutableStateOf("") }
    var letterPurpose by remember { mutableStateOf("") }
    var letterSenderName by remember { mutableStateOf("") }
    var letterTone by remember { mutableStateOf("Kikazi & Rasmi (Professional)") }

    // State for Summarizer
    var summaryText by remember { mutableStateOf("") }
    var summaryLength by remember { mutableStateOf("Muhtasari wa Pointi Kuu (Bullet Points)") }

    // State for Translator
    var sourceText by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Kiswahili") }

    // State for Story
    var storyTopic by remember { mutableStateOf("") }
    var storyGenre by remember { mutableStateOf("Kusisimua (Suspense & Adventure)") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE605070D))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C101E)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    Brush.horizontalGradient(listOf(NuviaCyan.copy(alpha = 0.5f), NuviaPurple.copy(alpha = 0.5f)))
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(NuviaCyan, NuviaPurple))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Zana za Haraka",
                                    tint = Color(0xFF07090E),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Zana Mahususi za AI (Quick Tools)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaTextPrimary
                                    )
                                )
                                Text(
                                    text = "Uzalishaji wa Haraka wa Nyaraka na Maudhui",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = NuviaCyan,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF161E33))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = NuviaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tool Selector Tabs
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(QuickToolType.values()) { tool ->
                            val isSelected = selectedTool == tool
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected)
                                            Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                                        else
                                            Brush.horizontalGradient(listOf(Color(0xFF141C30), Color(0xFF141C30)))
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) Color.Transparent else NuviaCardBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedTool = tool }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color(0xFF07090E) else NuviaCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tool.titleSw,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color(0xFF07090E) else NuviaTextSecondary,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tool Input Forms
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            when (selectedTool) {
                                QuickToolType.AD_POSTER_CREATOR -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Tengeneza matangazo ya kibiashara, machapisho ya mitandao ya kijamii, na maelekezo ya picha za mabango ki-automatic:",
                                            style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 12.sp)
                                        )

                                        OutlinedTextField(
                                            value = adBusinessName,
                                            onValueChange = { adBusinessName = it },
                                            label = { Text("Jina la Biashara / Brand / Kampuni", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Star Fashion Boutique / Kibo Royal Hotel / Kilimanjaro Fresh", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        OutlinedTextField(
                                            value = adProductDescription,
                                            onValueChange = { adProductDescription = it },
                                            label = { Text("Bidhaa / Huduma / Ofa Maalum", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Punguzo la 30% la nguo mpya za sikukuu, delivery bure Dar nzima", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        OutlinedTextField(
                                            value = adVisualIdea,
                                            onValueChange = { adVisualIdea = it },
                                            label = { Text("Wazo la Picha ya Tangazo / Visual Style", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Picha ya kijana mtanashati akiwa amevaa suti ya kisasa na tabasamu, background ya duka la kisasa", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        Text(text = "Mtandao au Aina ya Tangazo:", style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold))
                                        val platforms = listOf("WhatsApp & Instagram", "Facebook Poster", "TikTok / Status", "Bango Kubwa la Biashara")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(platforms) { plat ->
                                                val isPlatSelected = adPlatform == plat
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isPlatSelected) NuviaCyan.copy(alpha = 0.2f) else Color(0xFF151C30))
                                                        .border(1.dp, if (isPlatSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                                        .clickable { adPlatform = plat }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(text = plat, style = MaterialTheme.typography.labelSmall.copy(color = if (isPlatSelected) NuviaCyan else NuviaTextSecondary, fontSize = 11.sp))
                                                }
                                            }
                                        }
                                    }
                                }

                                QuickToolType.LETTER_BUILDER -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Jaza taarifa fupi hapa chini ili NUVIA ikutengenezee barua rasmi au CV kamili:",
                                            style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 12.sp)
                                        )

                                        OutlinedTextField(
                                            value = letterPurpose,
                                            onValueChange = { letterPurpose = it },
                                            label = { Text("Lengo la Barua / Nafasi ya Kazi", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Maombi ya kazi ya Mhasibu / Ruhusa ya likizo / Barua ya biashara", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        OutlinedTextField(
                                            value = letterRecipient,
                                            onValueChange = { letterRecipient = it },
                                            label = { Text("Mpokeaji / Taasisi", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Mkurugenzi Mkuu, Benki ya CRDB / Mkuu wa Chuo", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        OutlinedTextField(
                                            value = letterSenderName,
                                            onValueChange = { letterSenderName = it },
                                            label = { Text("Jina la Mwandishi & Sifa Kuu", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Juma Ramadhani, Uzoefu miaka 3 katika Uhasibu na Fedha", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        // Tone Selector
                                        Text(text = "Mtindo wa Uandishi (Tone):", style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold))
                                        val tones = listOf("Rasmi & Kikazi", "Yakishawishi (Persuasive)", "Ya Kiungwana & Unyenyekevu")
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            tones.forEach { tone ->
                                                val isTSelected = letterTone == tone
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isTSelected) NuviaCyan.copy(alpha = 0.2f) else Color(0xFF151C30))
                                                        .border(1.dp, if (isTSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                                        .clickable { letterTone = tone }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                                ) {
                                                    Text(text = tone, style = MaterialTheme.typography.labelSmall.copy(color = if (isTSelected) NuviaCyan else NuviaTextSecondary, fontSize = 10.sp))
                                                }
                                            }
                                        }
                                    }
                                }

                                QuickToolType.SUMMARIZER -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Bandika maandishi, dokezo au makala yoyote ili upate muhtasari makini wa haraka:",
                                            style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 12.sp)
                                        )

                                        OutlinedTextField(
                                            value = summaryText,
                                            onValueChange = { summaryText = it },
                                            placeholder = { Text("Bandika makala, taarifa ya mkutano, au maandishi marefu hapa...", color = NuviaTextMuted, fontSize = 12.sp) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(130.dp),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            maxLines = 8
                                        )

                                        Text(text = "Aina ya Muhtasari:", style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold))
                                        val sumTypes = listOf("Pointi Kuu (Bullets)", "Muhtasari wa Aya 1", "Hatua za Kuchukua (Actions)")
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            sumTypes.forEach { st ->
                                                val isSSelected = summaryLength == st
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSSelected) NuviaCyan.copy(alpha = 0.2f) else Color(0xFF151C30))
                                                        .border(1.dp, if (isSSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                                        .clickable { summaryLength = st }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                                ) {
                                                    Text(text = st, style = MaterialTheme.typography.labelSmall.copy(color = if (isSSelected) NuviaCyan else NuviaTextSecondary, fontSize = 10.sp))
                                                }
                                            }
                                        }
                                    }
                                }

                                QuickToolType.TRANSLATOR -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Tafsiri maandishi yoyote kwa usahihi wa hali ya juu na muktadha unaoeleweka:",
                                            style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 12.sp)
                                        )

                                        OutlinedTextField(
                                            value = sourceText,
                                            onValueChange = { sourceText = it },
                                            placeholder = { Text("Andika au bandika sentensi ya kutafsiri hapa...", color = NuviaTextMuted, fontSize = 12.sp) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp),
                                            maxLines = 6
                                        )

                                        Text(text = "Tafsiri Kwenda Lugha ya:", style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold))
                                        val langs = listOf("Kiswahili", "English", "العربية (Arabic)", "Français (French)", "Español", "Deutsch")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(langs) { lg ->
                                                val isLSelected = targetLanguage == lg
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isLSelected) NuviaCyan.copy(alpha = 0.2f) else Color(0xFF151C30))
                                                        .border(1.dp, if (isLSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                                        .clickable { targetLanguage = lg }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(text = lg, style = MaterialTheme.typography.labelSmall.copy(color = if (isLSelected) NuviaCyan else NuviaTextSecondary, fontSize = 11.sp))
                                                }
                                            }
                                        }
                                    }
                                }

                                QuickToolType.STORY_CREATOR -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Tengeneza simulizi ya kipekee au script ya kuvutia sana kwa kueleza wazo lako:",
                                            style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextSecondary, fontSize = 12.sp)
                                        )

                                        OutlinedTextField(
                                            value = storyTopic,
                                            onValueChange = { storyTopic = it },
                                            label = { Text("Wazo Kuu la Hadithi / Wahusika", color = NuviaTextMuted, fontSize = 12.sp) },
                                            placeholder = { Text("Mfano: Kijana anayeishi kisiwa cha Pemba aliyegundua siri ya pango la kale", color = NuviaTextMuted.copy(alpha = 0.6f), fontSize = 11.5.sp) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = outlinedColors(),
                                            shape = RoundedCornerShape(12.dp)
                                        )

                                        Text(text = "Aina ya Simulizi (Genre):", style = MaterialTheme.typography.labelSmall.copy(color = NuviaCyan, fontWeight = FontWeight.Bold))
                                        val genres = listOf("Kusisimua (Suspense)", "Mapenzi & Mahusiano", "Vituko & Vichekesho", "Hekima & Maadili")
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(genres) { g ->
                                                val isGSelected = storyGenre == g
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isGSelected) NuviaCyan.copy(alpha = 0.2f) else Color(0xFF151C30))
                                                        .border(1.dp, if (isGSelected) NuviaCyan else NuviaCardBorder, RoundedCornerShape(8.dp))
                                                        .clickable { storyGenre = g }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(text = g, style = MaterialTheme.typography.labelSmall.copy(color = if (isGSelected) NuviaCyan else NuviaTextSecondary, fontSize = 11.sp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Generate Action Button
                    Button(
                        onClick = {
                            val prompt = when (selectedTool) {
                                QuickToolType.AD_POSTER_CREATOR -> {
                                    val bName = if (adBusinessName.isNotBlank()) adBusinessName else "Biashara Yetu"
                                    val bDesc = if (adProductDescription.isNotBlank()) adProductDescription else "Bidhaa na huduma bora zenye ubora wa juu na punguzo maalum"
                                    val vIdea = if (adVisualIdea.isNotBlank()) adVisualIdea else "Picha ya kuvutia sana ya bidhaa ikiwa na mwanga wa kisasa na muonekano wa kuvutia wateja"
                                    """
                                    Tafadhali nitengenezee Kampeni Kamili ya Tangazo na Maelekezo ya Picha/Bango (Commercial Ad & Visual Poster):
                                    - Jina la Biashara/Brand: $bName
                                    - Bidhaa / Ofa: $bDesc
                                    - Mtandao / Muundo: $adPlatform
                                    - Wazo la Picha: $vIdea

                                    Tafadhali jumuisha sehemu zifuatazo kwa mpangilio mzuri sana:
                                    1. 📢 KICHWA CHA HABARI CHA KUSISIMUA (Catchy Headline yenye mvuto wa haraka)
                                    2. 📝 MAANDISHI YA TANGAZO (Sales Copy yenye kushawishi na kueleza faida)
                                    3. 🎯 WITO WA KUCHUKUA HATUA (Clear Call to Action - Agiza sasa / Wasiliana nasi)
                                    4. #️⃣ HASHTAGS ZA KISASA ZA KUKUZA MAUZO (10+ High-engagement hashtags)
                                    5. 🖼️ MAELEKEZO YA PICHA YA AI (Detailed Image Generation Prompt & Poster Design for ChatGPT/DALL-E yenye maelezo ya 4K, lighting, text overlay, na cinematic colors).
                                    """.trimIndent()
                                }
                                QuickToolType.LETTER_BUILDER -> {
                                    "Niandikie barua rasmi ya kitaalamu kabisa. Lengo: ${if (letterPurpose.isNotBlank()) letterPurpose else "Maombi ya Kazi"}. Mpokeaji: ${if (letterRecipient.isNotBlank()) letterRecipient else "Mkurugenzi wa Kampuni"}. Jina/Uzoefu wa mwandishi: ${if (letterSenderName.isNotBlank()) letterSenderName else "Muombaji"}. Mtindo wa barua: $letterTone. Hakikisha ina muundo sahihi, utangulizi mzuri, maelezo ya kina, na hitimisho la heshima."
                                }
                                QuickToolType.SUMMARIZER -> {
                                    "Nifanyie muhtasari makini wa maandishi haya kwa mtindo wa $summaryLength. Eleza wazi mambo makuu yanayohitajika kueleweka:\n\n${if (summaryText.isNotBlank()) summaryText else "Tafadhali nisaidie jinsi ya kufanya muhtasari bora wa nyaraka."}"
                                }
                                QuickToolType.TRANSLATOR -> {
                                    "Tafsiri maandishi haya kwa usahihi mkubwa sana kwenda katika lugha ya $targetLanguage. Toa tafsiri ya asili inayoeleweka vizuri na eleza maneno muhimu yaliyotumika:\n\n${if (sourceText.isNotBlank()) sourceText else "Habari ya leo, natumai unaendelea vizuri."}"
                                }
                                QuickToolType.STORY_CREATOR -> {
                                    "Niandikie simulizi fupi ya kuvutia sana ya aina ya $storyGenre. Wazo kuu: ${if (storyTopic.isNotBlank()) storyTopic else "Kisa cha kijana mwenye ndoto kubwa anayekutana na changamoto lakini anashinda kwa ujasiri"}. Simulizi iwe na utangulizi mzuri, msisimko mkubwa, na fundisho bora."
                                }
                            }
                            onGeneratePrompt(prompt)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("quick_tool_generate_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NuviaCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF07090E),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tengeneza na NUVIA AI →",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF07090E)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun outlinedColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NuviaCyan.copy(alpha = 0.7f),
    unfocusedBorderColor = NuviaCardBorder,
    focusedContainerColor = Color(0xFF101526),
    unfocusedContainerColor = Color(0xFF101526),
    focusedTextColor = NuviaTextPrimary,
    unfocusedTextColor = NuviaTextPrimary
)
