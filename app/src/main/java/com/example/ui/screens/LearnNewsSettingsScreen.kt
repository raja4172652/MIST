package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.education.EducationCatalog
import com.example.data.model.EducationProgress
import com.example.data.model.MarketNewsItem
import com.example.data.model.NewsFeedState
import com.example.data.model.RiskAppetite
import com.example.data.model.UserProfile
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.ApiKeyRequiredCard
import com.example.ui.components.RiskDisclosureFooter
import com.example.ui.components.StatusPill
import com.example.ui.theme.AiCyan
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.DataStreamState

@Composable
fun LearnNewsSettingsScreen(
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    userProfileState: DataStreamState<UserProfile?>,
    educationProgressState: DataStreamState<List<EducationProgress>>,
    newsState: NewsFeedState,
    newsAiSummary: String?,
    isSummarizingNews: Boolean,
    onCompleteLesson: (String, Int) -> Unit,
    onRefreshNews: () -> Unit,
    onSummarizeNews: (List<MarketNewsItem>) -> Unit,
    onSaveRiskSettings: (RiskAppetite, Double, Double) -> Unit,
    onSignOut: () -> Unit
) {
    val tabs = listOf("Academy", "News & Macro", "Settings")
    val progressList = (educationProgressState as? DataStreamState.Success)?.data.orEmpty()
    val profile = (userProfileState as? DataStreamState.Success)?.data

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size)
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        when (subTab) {
            0 -> AcademyTab(
                progressList = progressList,
                onCompleteLesson = onCompleteLesson
            )
            1 -> NewsMacroTab(
                newsState = newsState,
                newsAiSummary = newsAiSummary,
                isSummarizingNews = isSummarizingNews,
                onRefreshNews = onRefreshNews,
                onSummarizeNews = onSummarizeNews
            )
            else -> SettingsPlanTab(
                profile = profile,
                onSaveRiskSettings = onSaveRiskSettings,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun AcademyTab(
    progressList: List<EducationProgress>,
    onCompleteLesson: (String, Int) -> Unit
) {
    var expandedLessonId by remember { mutableStateOf<String?>(null) }
    var glossarySearch by remember { mutableStateOf("") }
    val completedMap = progressList.associateBy { it.lessonId }
    val completedCount = EducationCatalog.lessons.count { completedMap[it.id]?.completed == true }
    val ratio = completedCount.toFloat() / EducationCatalog.lessons.size.coerceAtLeast(1)

    val filteredGlossary = EducationCatalog.glossary.filter {
        glossarySearch.isBlank() ||
            it.term.contains(glossarySearch, ignoreCase = true) ||
            it.definition.contains(glossarySearch, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_learn_academy),
                        contentDescription = "ArthaAI Trading Education Academy",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("NSE/BSE Trading Academy", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("$completedCount / ${EducationCatalog.lessons.size} Done", style = MaterialTheme.typography.labelLarge, color = BullishEmerald)
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        color = BullishEmerald,
                        trackColor = ObsidianBg,
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                }
            }
        }

        items(EducationCatalog.lessons, key = { it.id }) { lesson ->
            val prog = completedMap[lesson.id]
            val isExpanded = expandedLessonId == lesson.id
            var selectedOption by remember(lesson.id) { mutableIntStateOf(-1) }
            var quizFeedback by remember(lesson.id) { mutableStateOf<String?>(null) }

            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, if (prog?.completed == true) BullishEmerald.copy(alpha = 0.5f) else HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedLessonId = if (isExpanded) null else lesson.id }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${lesson.category} • ${lesson.difficulty} • ${lesson.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = AiCyan)
                        }
                        if (prog?.completed == true) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = BullishEmerald, modifier = Modifier.size(20.dp))
                        }
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse lesson" else "Expand lesson",
                            tint = TextSecondary
                        )
                    }

                    if (isExpanded) {
                        Text(lesson.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("Key Takeaways:", style = MaterialTheme.typography.labelLarge, color = BullishEmerald)
                        lesson.keyTakeaways.forEach { point ->
                            Text("• $point", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        Surface(color = SlateContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Example: ${lesson.exampleScenario}", style = MaterialTheme.typography.bodySmall, color = AiCyan, modifier = Modifier.padding(10.dp))
                        }

                        val q = lesson.quiz.firstOrNull()
                        if (q != null) {
                            Text("Quick Quiz: ${q.prompt}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            q.options.forEachIndexed { idx, option ->
                                FilterChip(
                                    selected = selectedOption == idx,
                                    onClick = { selectedOption = idx },
                                    label = { Text(option, style = MaterialTheme.typography.bodySmall) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    if (selectedOption < 0) return@Button
                                    val isCorrect = selectedOption == q.correctIndex
                                    val score = if (isCorrect) 100 else 50
                                    quizFeedback = if (isCorrect) {
                                        "Correct! ${q.explanation}"
                                    } else {
                                        "Review: ${q.explanation}"
                                    }
                                    onCompleteLesson(lesson.id, score)
                                },
                                enabled = selectedOption >= 0,
                                colors = ButtonDefaults.buttonColors(containerColor = BullishEmerald, contentColor = ObsidianBg),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Submit Quiz & Save Progress", fontWeight = FontWeight.Bold)
                            }
                            if (quizFeedback != null) {
                                Text(quizFeedback!!, style = MaterialTheme.typography.bodySmall, color = AiCyan)
                            }
                        }
                    }
                }
            }
        }

        // Financial Glossary
        item {
            Text("Trading & Quant Glossary", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = glossarySearch,
                onValueChange = { glossarySearch = it },
                placeholder = { Text("Search term (RSI, VWAP, SEBI, Sharpe...)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search glossary") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filteredGlossary, key = { it.term }) { term ->
            Surface(
                color = SlateContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(term.term, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        StatusPill(term.category, AiCyan)
                    }
                    Text(term.definition, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("Example: ${term.example}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun NewsMacroTab(
    newsState: NewsFeedState,
    newsAiSummary: String?,
    isSummarizingNews: Boolean,
    onRefreshNews: () -> Unit,
    onSummarizeNews: (List<MarketNewsItem>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Indian Market News & Sentiment", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }

        when (newsState) {
            is NewsFeedState.MissingApiKey -> {
                item {
                    ApiKeyRequiredCard(
                        title = "Live Financial News Key Required",
                        reason = newsState.reason,
                        missingKeys = listOf("NEWS_API_KEY"),
                        onRetry = onRefreshNews
                    )
                }
            }
            NewsFeedState.Loading -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(color = AiCyan)
                    }
                }
            }
            is NewsFeedState.Error -> {
                item {
                    Text(newsState.message, color = BearishCrimson, style = MaterialTheme.typography.bodySmall)
                }
            }
            is NewsFeedState.Loaded -> {
                item {
                    Button(
                        onClick = { onSummarizeNews(newsState.articles) },
                        enabled = !isSummarizingNews,
                        colors = ButtonDefaults.buttonColors(containerColor = AiCyan, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("summarize_news_button")
                    ) {
                        if (isSummarizingNews) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = ObsidianBg)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Generate AI Market Sentiment Summary", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (newsAiSummary != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                            border = BorderStroke(1.dp, AiCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("AI Macro & Sector Impact Summary", style = MaterialTheme.typography.titleSmall, color = AiCyan)
                                Text(newsAiSummary, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
                items(newsState.articles) { article ->
                    val tint = when (article.sentimentTag) {
                        "POSITIVE" -> BullishEmerald
                        "NEGATIVE" -> BearishCrimson
                        else -> CautionAmber
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(article.sourceName, style = MaterialTheme.typography.labelSmall, color = AiCyan)
                                StatusPill(article.sentimentTag, tint)
                            }
                            Text(article.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            if (article.description.isNotBlank()) {
                                Text(article.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Text("Published: ${article.publishedAt}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }

        item {
            Text("NSE/BSE Economic & Earnings Calendar", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        items(EducationCatalog.economicCalendar) { ev ->
            val impactTint = if (ev.impact == "HIGH") BearishCrimson else CautionAmber
            Surface(
                color = SlateContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ev.dateLabel} • ${ev.category}", style = MaterialTheme.typography.labelSmall, color = AiCyan)
                        StatusPill("${ev.impact} IMPACT", impactTint)
                    }
                    Text(ev.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(ev.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
        item { RiskDisclosureFooter() }
    }
}

@Composable
private fun SettingsPlanTab(
    profile: UserProfile?,
    onSaveRiskSettings: (RiskAppetite, Double, Double) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedRisk by remember(profile?.riskAppetite) {
        mutableStateOf(safeEnumValueOf(profile?.riskAppetite, RiskAppetite.MODERATE))
    }
    var capitalText by remember(profile?.defaultCapitalInr) {
        mutableStateOf((profile?.defaultCapitalInr ?: 1_000_000.0).toLong().toString())
    }
    var maxLossText by remember(profile?.maxDailyLossPct) {
        mutableStateOf((profile?.maxDailyLossPct ?: 2.0).toString())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(profile?.displayName?.ifBlank { "Trader Profile" } ?: "Trader Profile", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StatusPill(profile?.subscriptionTier ?: "FREE", AiCyan)
                    }
                    Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Risk Guardrail Preferences", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RiskAppetite.entries.forEach { r ->
                            FilterChip(
                                selected = selectedRisk == r,
                                onClick = { selectedRisk = r },
                                label = { Text(r.name, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = capitalText,
                            onValueChange = { capitalText = it },
                            label = { Text("Default Capital ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxLossText,
                            onValueChange = { maxLossText = it },
                            label = { Text("Max Daily Loss %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onSaveRiskSettings(
                                selectedRisk,
                                capitalText.toDoubleOrNull() ?: 1_000_000.0,
                                maxLossText.toDoubleOrNull() ?: 2.0
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BullishEmerald, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_risk_settings_button")
                    ) {
                        Text("Save Risk Preferences", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateContainer),
                border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = CautionAmber)
                        Text("ArthaAI Membership Tiers", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Text("• FREE (Active): NSE/BSE charts, 13 indicators, Paper Trading, Risk Suite, Cloud Journal, 10-lesson Academy, Gemini AI Desk.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• PRO / QUANT (Planned): Multi-broker live sync & automated walk-forward backtests. Google Play Billing integration is not yet active—upgrades cannot be purchased in this build.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }

        item { RiskDisclosureFooter() }

        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BearishCrimson),
                border = BorderStroke(1.dp, BearishCrimson.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Sign Out", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
