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
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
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
import com.example.ui.theme.NuviaBackground
import com.example.ui.theme.NuviaCardBg
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaCyan
import com.example.ui.theme.NuviaGold
import com.example.ui.theme.NuviaPurple
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary

data class PromptTemplateItem(
    val id: String,
    val titleSw: String,
    val titleEn: String,
    val description: String,
    val promptText: String,
    val category: String,
    val icon: ImageVector,
    val badge: String = "Popular"
)

val NUVIA_PROMPT_TEMPLATES = listOf(
    // Business & Marketing
    PromptTemplateItem(
        id = "biz_ad_insta",
        titleSw = "Tangazo la Instagram / TikTok",
        titleEn = "Viral Social Media Ad Copy",
        description = "Andika tangazo la kuvutia sana la kuuza bidhaa au huduma mtandaoni lenye hashtag na wito wa kuchukua hatua (CTA).",
        promptText = "Niandikie tangazo lenye mvuto mkubwa la Instagram na TikTok kwa ajili ya kuuza [Weka jina la bidhaa/huduma]. Tangazo liwe na maneno ya kuvutia wateja mara moja, faida 3 kuu, bei na ofa, pamoja na Hashtags na Call to Action (CTA) ya kuwasiliana kupitia WhatsApp.",
        category = "Biashara",
        icon = Icons.Default.BusinessCenter,
        badge = "🔥 Moto"
    ),
    PromptTemplateItem(
        id = "biz_plan_mini",
        titleSw = "Mchanganuo wa Biashara (Mini Business Plan)",
        titleEn = "Executive Business Proposal",
        description = "Pata muhtasari kamili wa kuanzisha au kukuza biashara ikiwemo mtaji, wateja walengwa na mbinu za ushindani.",
        promptText = "Nifanyie mchanganuo wa haraka na wenye kina wa biashara ya [Andika aina ya biashara hapa]. Eleza: 1. Mtaji wa kuanzia na mgawanyo wake, 2. Wateja walengwa, 3. Mbinu za kimasoko na kuvutia wateja, 4. Changamoto na jinsi ya kuzikabili, 5. Makadirio ya faida kwa mwezi.",
        category = "Biashara",
        icon = Icons.Default.BusinessCenter,
        badge = "Ujasiriamali"
    ),
    PromptTemplateItem(
        id = "biz_letter_job",
        titleSw = "Barua Rasmi ya Maombi ya Kazi",
        titleEn = "Professional Job Application Letter",
        description = "Barua ya kikazi iliyopangika vizuri kwa muundo wa kitaalamu wa Kiswahili au Kiingereza.",
        promptText = "Niandikie barua rasmi ya kuomba kazi ya nafasi ya [Weka nafasi ya kazi] katika kampuni au taasisi ya [Weka jina la taasisi]. Nielezee uzoefu wangu katika [Weka ujuzi wako], nidhamu na nia yangu ya kuongeza thamani kwa kampuni yao.",
        category = "Barua & CV",
        icon = Icons.Default.Description,
        badge = "Kikazi"
    ),
    PromptTemplateItem(
        id = "biz_cv_summary",
        titleSw = "Wasifu Binafsi wa CV (CV Professional Summary)",
        titleEn = "Modern Resume Profile & Skills",
        description = "Muhtasari wa kuvutia wa wasifu wako wa kitaalamu kwa ajili ya CV au LinkedIn.",
        promptText = "Niandikie Professional Summary yenye mvuto mkubwa ya kuanzia kwenye CV yangu. Mimi ni mtaalamu wa [Weka fani yako] mwenye uzoefu wa miaka [Weka miaka], nikiwa na ujuzi wa [Weka ujuzi wako mkuu].",
        category = "Barua & CV",
        icon = Icons.Default.Description,
        badge = "CV"
    ),

    // Stories & Creativity
    PromptTemplateItem(
        id = "story_thriller",
        titleSw = "Simulizi Fupi ya Kusisimua",
        titleEn = "Engaging Suspense Story",
        description = "Hadithi fupi ya Kiswahili yenye visa vya kusisimua, mshangao na mafunzo.",
        promptText = "Niandikie simulizi fupi na ya kusisimua sana ya Kiswahili inayohusu [Weka mada mfano: 'Safari ya kijana aliyepokea ujumbe wa ajabu usiku']. Simulizi iwe na utangulizi wa kuvuta hisia, kisa chenye msisimko mkubwa, na mwisho wenye mafunzo mazuri.",
        category = "Simulizi",
        icon = Icons.Default.Movie,
        badge = "Ubunifu"
    ),
    PromptTemplateItem(
        id = "script_youtube",
        titleSw = "Script ya Video ya YouTube / TikTok",
        titleEn = "Engaging Video Content Script",
        description = "Muundo kamili wa script ya video: Hook ya sekunde 3, maudhui makuu, na wito wa kufuatilia (Subscribe/Like).",
        promptText = "Niandikie script kamili ya video fupi ya dakika 2 kwa ajili ya YouTube/TikTok kuhusu mada ya [Weka mada ya video]. Iwe na: 1. Hook ya sekunde 3 ya kuzuia mtu asisogeze (scroll), 2. Vipengele 3 vikuu vya kuvutia, 3. Call to Action ya ku-Like na Ku-Comment.",
        category = "Simulizi",
        icon = Icons.Default.Movie,
        badge = "Creator"
    ),
    PromptTemplateItem(
        id = "creative_poem",
        titleSw = "Shairi la Kiswahili lenye Vina na Mizani",
        titleEn = "Classic Swahili Poem",
        description = "Shairi lenye mpangilio makini wa vina vya kati na vya mwisho lenye maana nzito.",
        promptText = "Nitunge shairi zuri sana la Kiswahili lenye beti 4 kuhusu [Weka mada mfano: 'Uvumilivu, Elimu, Mapenzi, au Maisha']. Shairi liwe na vina vinavyolingana vizuri vya kati na vya mwisho, pamoja na kituo chenye hekima.",
        category = "Simulizi",
        icon = Icons.Default.Favorite,
        badge = "Sanaa"
    ),

    // Education & Tech
    PromptTemplateItem(
        id = "edu_explain_simple",
        titleSw = "Eleza Dhana Ngumu kwa Urahisi",
        titleEn = "Explain Like I'm 5 (ELI5)",
        description = "Elewa mada yoyote ngumu ya sayansi, teknolojia, au uchumi kwa mifano rahisi sana.",
        promptText = "Nielezee dhana ya [Weka mada ngumu mfano: 'Blockchain, Artificial Intelligence, Quantum Physics, au Inflation'] kwa lugha nyepesi sana ya Kiswahili kana kwamba unamfundisha mwanafunzi au mtu anayeanza kujifunza, ukitumia mifano hai ya kila siku.",
        category = "Elimu",
        icon = Icons.Default.School,
        badge = "Mafunzo"
    ),
    PromptTemplateItem(
        id = "edu_quiz_generator",
        titleSw = "Maswali ya Mazoezi ya Mtihani (Quiz)",
        titleEn = "Exam Practice Questions & Solutions",
        description = "Tengeneza maswali ya mtihani ya kuchagua na kueleza yenye majibu na ufafanuzi.",
        promptText = "Nitengenezee maswali 5 ya mtihani (Multiple Choice & Short Answer) kuhusu somo la [Weka somo au mada]. Mwishoni weka majibu sahihi pamoja na maelezo mafupi ya kwa nini jibu hilo ni sahihi.",
        category = "Elimu",
        icon = Icons.Default.School,
        badge = "Mazoezi"
    ),
    PromptTemplateItem(
        id = "tech_code_helper",
        titleSw = "Msaidizi wa Kuandika & Kurekebisha Code",
        titleEn = "Code Generator & Bug Fixer",
        description = "Andika code safi ya Kotlin, Python, JavaScript, HTML au suluhisha tatizo la kiprogramu.",
        promptText = "Niandikie code ya [Weka lugha mfano: Kotlin / Python / JavaScript] inayofanya kazi ya [Eleza kazi unayotaka code ifanye]. Hakikisha code imeelezewa vizuri kwa maelezo (comments) na inazingatia mbinu bora za uandishi (Clean Code).",
        category = "Teknolojia",
        icon = Icons.Default.Code,
        badge = "Developer"
    ),

    // Lifestyle & Wellness
    PromptTemplateItem(
        id = "life_workout_diet",
        titleSw = "Ratiba ya Mazoezi na Lishe Bora",
        titleEn = "Personal Fitness & Meal Plan",
        description = "Mpango wa mazoezi ya nyumbani au gym na vyakula vinavyopatikana kirahisi Afrika Mashariki.",
        promptText = "Nitengenezee ratiba ya mazoezi ya wiki 4 kwa ajili ya [Weka lengo mfano: Kupunguza uzito / Kujenga misuli / Kuongeza stamina] pamoja na mpango wa vyakula halisi vya asili vya Kitanzania vinavyosaidia kufikia lengo hili bila gharama kubwa.",
        category = "Ushauri",
        icon = Icons.Default.Psychology,
        badge = "Afya"
    ),
    PromptTemplateItem(
        id = "life_budget_planner",
        titleSw = "Mpango wa Bajeti ya Mwezi na Akiba",
        titleEn = "Monthly Financial & Savings Plan",
        description = "Mwongozo wa kusimamia mshahara au kipato chako kwa kutumia kanuni ya 50/30/20.",
        promptText = "Nisaidie kupanga bajeti ya mwezi ya mapato yangu ya [Weka kiasi cha fedha mfano: TSh 500,000]. Gawanya katika matumizi ya lazima (50%), matakwa binafsi (30%), na akiba/uwekezaji (20%) pamoja na vidokezo vya kuzuia matumizi yasiyo ya lazima.",
        category = "Ushauri",
        icon = Icons.Default.BusinessCenter,
        badge = "Fedha"
    )
)

@Composable
fun PromptTemplatesDialog(
    onDismiss: () -> Unit,
    onSelectPrompt: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Zote") }

    val categories = listOf("Zote", "Biashara", "Barua & CV", "Simulizi", "Elimu", "Teknolojia", "Ushauri")

    val filteredList = remember(searchQuery, selectedCategory) {
        NUVIA_PROMPT_TEMPLATES.filter { item ->
            val matchCategory = selectedCategory == "Zote" || item.category == selectedCategory
            val matchSearch = searchQuery.isBlank() ||
                    item.titleSw.contains(searchQuery, ignoreCase = true) ||
                    item.titleEn.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true)
            matchCategory && matchSearch
        }
    }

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
                                    contentDescription = "Templates",
                                    tint = Color(0xFF07090E),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Maktaba ya Miongozo ya AI",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = NuviaTextPrimary
                                    )
                                )
                                Text(
                                    text = "NUVIA Smart Prompt Library",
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

                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Tafuta muongozo (mfano: Barua, Tangazo, Code)...",
                                style = MaterialTheme.typography.bodySmall.copy(color = NuviaTextMuted),
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = NuviaCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_library_search"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NuviaCyan.copy(alpha = 0.7f),
                            unfocusedBorderColor = NuviaCardBorder,
                            focusedContainerColor = Color(0xFF101526),
                            unfocusedContainerColor = Color(0xFF101526),
                            focusedTextColor = NuviaTextPrimary,
                            unfocusedTextColor = NuviaTextPrimary
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Category Filter Tabs
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(categories) { cat ->
                            val isSelected = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (isSelected)
                                            Brush.horizontalGradient(listOf(NuviaCyan, NuviaPurple))
                                        else
                                            Brush.horizontalGradient(listOf(Color(0xFF141C30), Color(0xFF141C30)))
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) Color.Transparent else NuviaCardBorder,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFF07090E) else NuviaTextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Templates List
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(filteredList, key = { it.id }) { template ->
                            PromptTemplateCard(
                                template = template,
                                onUse = {
                                    onSelectPrompt(template.promptText)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptTemplateCard(
    template: PromptTemplateItem,
    onUse: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onUse),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF10162B)),
        border = androidx.compose.foundation.BorderStroke(1.dp, NuviaCardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NuviaCyan.copy(alpha = 0.15f))
                            .border(1.dp, NuviaCyan.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = template.icon,
                            contentDescription = template.titleSw,
                            tint = NuviaCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = template.titleSw,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = NuviaTextPrimary,
                                fontSize = 13.5.sp
                            )
                        )
                        Text(
                            text = template.titleEn,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NuviaTextMuted,
                                fontSize = 10.5.sp
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(NuviaPurple.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = template.badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = NuviaPurple
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = template.description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = NuviaTextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onUse,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NuviaCyan
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Tumia",
                        tint = Color(0xFF07090E),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Tumia Mfumo Huu →",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF07090E),
                            fontSize = 10.5.sp
                        )
                    )
                }
            }
        }
    }
}
