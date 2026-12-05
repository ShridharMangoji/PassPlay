package com.example.data.content

import android.content.Context
import com.example.data.db.CustomItemDao
import com.example.data.model.CustomItemType
import com.example.data.model.PackId
import com.example.data.model.SecretIdentityPair
import com.example.data.model.TruthOrDarePrompt
import com.example.data.model.VibeLevel
import com.example.data.model.WkwbQuestion
import com.example.data.model.WkwbQuestionKind
import com.example.data.model.WordCard
import com.example.data.model.WyrDilemma
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class PackPreviewSummary(
    val packId: PackId,
    val totalItemCount: Int,
    val sampleCards: List<String>
)

class ContentRepository(
    private val context: Context,
    private val customItemDao: CustomItemDao
) {
    private var wordsCache: List<WordCard>? = null
    private var truthsCache: List<TruthOrDarePrompt>? = null
    private var daresCache: List<TruthOrDarePrompt>? = null
    private var wkwbCache: List<WkwbQuestion>? = null
    private var identitiesCache: List<SecretIdentityPair>? = null
    private var wyrCache: List<WyrDilemma>? = null
    private val premiumPacksCache = mutableMapOf<String, JSONObject>()

    private val softBlockedWords = listOf(
        "fuck", "shit", "bitch", "bastard", "asshole", "slut", "dick", "cunt"
    )

    fun containsProfanity(text: String): Boolean {
        val lower = text.lowercase()
        return softBlockedWords.any { word ->
            Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(lower)
        }
    }

    fun sanitizeIfNeeded(text: String, filterEnabled: Boolean): String {
        if (!filterEnabled) return text
        var result = text
        for (bad in softBlockedWords) {
            result = Regex("(?i)\\b${Regex.escape(bad)}\\b").replace(result, "****")
        }
        return result
    }

    private fun readAssetJson(path: String): JSONObject? {
        return try {
            val text = context.assets.open(path).bufferedReader().use { it.readText() }
            JSONObject(text)
        } catch (_: Exception) {
            null
        }
    }

    private fun getPremiumPackJson(packId: String): JSONObject? {
        premiumPacksCache[packId]?.let { return it }
        val loaded = readAssetJson("packs/$packId.json") ?: return null
        premiumPacksCache[packId] = loaded
        return loaded
    }

    suspend fun getWordCategories(selectedPacks: Set<String>): List<String> = withContext(Dispatchers.IO) {
        val all = loadWords(selectedPacks, language = "en", includeLocalized = false, includeCustom = true, customOnly = false, profanityFilter = true)
        listOf("All") + all.map { it.category }.distinct().sorted()
    }

    suspend fun loadWords(
        selectedPacks: Set<String>,
        language: String,
        includeLocalized: Boolean,
        includeCustom: Boolean,
        customOnly: Boolean,
        profanityFilter: Boolean,
        categoryFilter: String = "All"
    ): List<WordCard> = withContext(Dispatchers.IO) {
        val result = mutableListOf<WordCard>()

        if (!customOnly) {
            if (wordsCache == null) {
                val list = mutableListOf<WordCard>()
                val root = readAssetJson("words.json")
                if (root != null) {
                    val cats = root.optJSONObject("categories")
                    cats?.keys()?.forEach { catName ->
                        val arr = cats.optJSONArray(catName) ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            list.add(WordCard(arr.getString(i), catName, PackId.CLASSIC.id, "en"))
                        }
                    }
                    val localized = root.optJSONObject("localized")
                    localized?.keys()?.forEach { langKey ->
                        val arr = localized.optJSONArray(langKey) ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            list.add(WordCard(arr.getString(i), "Localized ($langKey)", PackId.CLASSIC.id, langKey))
                        }
                    }
                }
                wordsCache = list
            }
            if (selectedPacks.contains(PackId.CLASSIC.id)) {
                val base = wordsCache.orEmpty().filter { card ->
                    card.language == "en" || (includeLocalized && card.language == language && language != "en")
                }
                result.addAll(base)
            }
            selectedPacks.filter { it != PackId.CLASSIC.id }.forEach { packId ->
                val json = getPremiumPackJson(packId)
                val arr = json?.optJSONArray("words")
                if (arr != null) {
                    val catName = PackId.fromId(packId).displayName
                    for (i in 0 until arr.length()) {
                        result.add(WordCard(arr.getString(i), catName, packId, "en"))
                    }
                }
            }
        }

        if (includeCustom || customOnly) {
            val custom = customItemDao.getEnabledByType(CustomItemType.WORD.id)
            custom.forEach { item ->
                result.add(
                    WordCard(
                        word = sanitizeIfNeeded(item.text, profanityFilter),
                        category = item.packName.ifBlank { "Custom" },
                        packId = "custom",
                        language = "en"
                    )
                )
            }
        }

        val filtered = if (categoryFilter == "All") result else result.filter { it.category == categoryFilter }
        filtered.ifEmpty { result }.shuffled()
    }

    suspend fun loadTruthsAndDares(
        selectedPacks: Set<String>,
        vibeLevel: VibeLevel,
        language: String,
        includeLocalized: Boolean,
        includeCustom: Boolean,
        customOnly: Boolean,
        profanityFilter: Boolean
    ): Pair<List<TruthOrDarePrompt>, List<TruthOrDarePrompt>> = withContext(Dispatchers.IO) {
        val truths = mutableListOf<TruthOrDarePrompt>()
        val dares = mutableListOf<TruthOrDarePrompt>()

        if (!customOnly) {
            if (truthsCache == null) {
                truthsCache = parseTodAsset("truths.json", isDare = false)
            }
            if (daresCache == null) {
                daresCache = parseTodAsset("dares.json", isDare = true)
            }
            val allowedLevels = when (vibeLevel) {
                VibeLevel.CHILL -> setOf(VibeLevel.CHILL)
                VibeLevel.FUN -> setOf(VibeLevel.CHILL, VibeLevel.FUN)
                VibeLevel.SPICY -> setOf(VibeLevel.CHILL, VibeLevel.FUN, VibeLevel.SPICY)
            }
            if (selectedPacks.contains(PackId.CLASSIC.id)) {
                truths.addAll(truthsCache.orEmpty().filter {
                    it.level in allowedLevels && (it.language == "en" || (includeLocalized && it.language == language))
                })
                dares.addAll(daresCache.orEmpty().filter {
                    it.level in allowedLevels && (it.language == "en" || (includeLocalized && it.language == language))
                })
            }
            selectedPacks.filter { it != PackId.CLASSIC.id }.forEach { packId ->
                val json = getPremiumPackJson(packId)
                val level = if (packId == PackId.SPICY.id) VibeLevel.SPICY else VibeLevel.FUN
                if (level in allowedLevels && json != null) {
                    val tArr = json.optJSONArray("truths") ?: JSONArray()
                    for (i in 0 until tArr.length()) {
                        truths.add(TruthOrDarePrompt(tArr.getString(i), isDare = false, level = level, packId = packId))
                    }
                    val dArr = json.optJSONArray("dares") ?: JSONArray()
                    for (i in 0 until dArr.length()) {
                        dares.add(TruthOrDarePrompt(dArr.getString(i), isDare = true, level = level, timerSeconds = 20, packId = packId))
                    }
                }
            }
        }

        if (includeCustom || customOnly) {
            customItemDao.getEnabledByType(CustomItemType.TRUTH.id).forEach { item ->
                truths.add(TruthOrDarePrompt(sanitizeIfNeeded(item.text, profanityFilter), isDare = false, level = VibeLevel.CHILL, packId = "custom"))
            }
            customItemDao.getEnabledByType(CustomItemType.DARE.id).forEach { item ->
                dares.add(TruthOrDarePrompt(sanitizeIfNeeded(item.text, profanityFilter), isDare = true, level = VibeLevel.CHILL, timerSeconds = 20, packId = "custom"))
            }
        }

        truths.shuffled() to dares.shuffled()
    }

    private fun parseTodAsset(path: String, isDare: Boolean): List<TruthOrDarePrompt> {
        val list = mutableListOf<TruthOrDarePrompt>()
        val root = readAssetJson(path) ?: return list
        val chill = root.optJSONArray("chill") ?: JSONArray()
        for (i in 0 until chill.length()) {
            list.add(TruthOrDarePrompt(chill.getString(i), isDare = isDare, level = VibeLevel.CHILL, timerSeconds = if (isDare) 15 else 0))
        }
        val funArr = root.optJSONArray("fun") ?: JSONArray()
        for (i in 0 until funArr.length()) {
            list.add(TruthOrDarePrompt(funArr.getString(i), isDare = isDare, level = VibeLevel.FUN, timerSeconds = if (isDare) 20 else 0))
        }
        val localized = root.optJSONObject("localized")
        localized?.keys()?.forEach { langKey ->
            val arr = localized.optJSONArray(langKey) ?: JSONArray()
            for (i in 0 until arr.length()) {
                list.add(TruthOrDarePrompt(arr.getString(i), isDare = isDare, level = VibeLevel.CHILL, timerSeconds = if (isDare) 15 else 0, language = langKey))
            }
        }
        return list
    }

    suspend fun loadWkwbQuestions(
        selectedPacks: Set<String>,
        includeCustom: Boolean,
        customOnly: Boolean,
        profanityFilter: Boolean
    ): List<WkwbQuestion> = withContext(Dispatchers.IO) {
        val result = mutableListOf<WkwbQuestion>()
        if (!customOnly) {
            if (wkwbCache == null) {
                val root = readAssetJson("wkwb.json")
                wkwbCache = parseWkwbArray(root?.optJSONArray("questions"), PackId.CLASSIC.id)
            }
            if (selectedPacks.contains(PackId.CLASSIC.id)) {
                result.addAll(wkwbCache.orEmpty())
            }
            selectedPacks.filter { it != PackId.CLASSIC.id }.forEach { packId ->
                val json = getPremiumPackJson(packId)
                result.addAll(parseWkwbArray(json?.optJSONArray("wkwb"), packId))
            }
        }

        if (includeCustom || customOnly) {
            customItemDao.getEnabledByType(CustomItemType.WKWB.id).forEach { item ->
                val opts = item.secondaryText.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                result.add(
                    WkwbQuestion(
                        prompt = sanitizeIfNeeded(item.text, profanityFilter),
                        kind = if (opts.size >= 2) WkwbQuestionKind.CHOICE else WkwbQuestionKind.YES_NO,
                        options = if (opts.size >= 2) opts else listOf("Yes", "No"),
                        packId = "custom"
                    )
                )
            }
        }
        result.shuffled()
    }

    private fun parseWkwbArray(arr: JSONArray?, packId: String): List<WkwbQuestion> {
        if (arr == null) return emptyList()
        val list = mutableListOf<WkwbQuestion>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val kind = when (obj.optString("kind", "choice")) {
                "slider" -> WkwbQuestionKind.SLIDER
                "yes_no" -> WkwbQuestionKind.YES_NO
                else -> WkwbQuestionKind.CHOICE
            }
            val optsArr = obj.optJSONArray("options")
            val opts = mutableListOf<String>()
            if (optsArr != null) {
                for (j in 0 until optsArr.length()) opts.add(optsArr.getString(j))
            } else if (kind == WkwbQuestionKind.YES_NO) {
                opts.addAll(listOf("Yes, totally!", "Nope, never"))
            }
            list.add(
                WkwbQuestion(
                    prompt = obj.getString("prompt"),
                    kind = kind,
                    options = opts,
                    sliderMin = obj.optInt("min", 1),
                    sliderMax = obj.optInt("max", 10),
                    packId = packId
                )
            )
        }
        return list
    }

    suspend fun loadSecretIdentities(selectedPacks: Set<String>): List<SecretIdentityPair> = withContext(Dispatchers.IO) {
        val result = mutableListOf<SecretIdentityPair>()
        if (identitiesCache == null) {
            val root = readAssetJson("identities.json")
            identitiesCache = parseIdentityArray(root?.optJSONArray("pairs"), PackId.CLASSIC.id)
        }
        if (selectedPacks.contains(PackId.CLASSIC.id)) {
            result.addAll(identitiesCache.orEmpty())
        }
        selectedPacks.filter { it != PackId.CLASSIC.id }.forEach { packId ->
            val json = getPremiumPackJson(packId)
            result.addAll(parseIdentityArray(json?.optJSONArray("identities"), packId))
        }
        result.shuffled()
    }

    private fun parseIdentityArray(arr: JSONArray?, packId: String): List<SecretIdentityPair> {
        if (arr == null) return emptyList()
        val list = mutableListOf<SecretIdentityPair>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                SecretIdentityPair(
                    secretWord = obj.getString("secret"),
                    decoyWord = obj.getString("decoy"),
                    category = obj.optString("category", "General"),
                    packId = packId
                )
            )
        }
        return list
    }

    suspend fun loadWyrDilemmas(
        selectedPacks: Set<String>,
        includeCustom: Boolean,
        customOnly: Boolean,
        profanityFilter: Boolean
    ): List<WyrDilemma> = withContext(Dispatchers.IO) {
        val result = mutableListOf<WyrDilemma>()
        if (!customOnly) {
            if (wyrCache == null) {
                val root = readAssetJson("wyr.json")
                wyrCache = parseWyrArray(root?.optJSONArray("dilemmas"), PackId.CLASSIC.id)
            }
            if (selectedPacks.contains(PackId.CLASSIC.id)) {
                result.addAll(wyrCache.orEmpty())
            }
            selectedPacks.filter { it != PackId.CLASSIC.id }.forEach { packId ->
                val json = getPremiumPackJson(packId)
                result.addAll(parseWyrArray(json?.optJSONArray("wyr"), packId))
            }
        }
        if (includeCustom || customOnly) {
            customItemDao.getEnabledByType(CustomItemType.WYR.id).forEach { item ->
                val b = item.secondaryText.ifBlank { "Never do it again" }
                result.add(
                    WyrDilemma(
                        optionA = sanitizeIfNeeded(item.text, profanityFilter),
                        optionB = sanitizeIfNeeded(b, profanityFilter),
                        category = item.packName.ifBlank { "Custom" },
                        packId = "custom"
                    )
                )
            }
        }
        result.shuffled()
    }

    private fun parseWyrArray(arr: JSONArray?, packId: String): List<WyrDilemma> {
        if (arr == null) return emptyList()
        val list = mutableListOf<WyrDilemma>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                WyrDilemma(
                    optionA = obj.getString("a"),
                    optionB = obj.getString("b"),
                    category = obj.optString("category", "Classic"),
                    packId = packId
                )
            )
        }
        return list
    }

    suspend fun getPackPreview(packId: PackId): PackPreviewSummary = withContext(Dispatchers.IO) {
        val json = getPremiumPackJson(packId.id)
        if (json == null) {
            return@withContext PackPreviewSummary(packId, 45, emptyList())
        }
        val words = json.optJSONArray("words")
        val truths = json.optJSONArray("truths")
        val dares = json.optJSONArray("dares")
        val wkwb = json.optJSONArray("wkwb")
        val identities = json.optJSONArray("identities")
        val wyr = json.optJSONArray("wyr")
        val total = (words?.length() ?: 0) + (truths?.length() ?: 0) + (dares?.length() ?: 0) +
            (wkwb?.length() ?: 0) + (identities?.length() ?: 0) + (wyr?.length() ?: 0)

        val samples = mutableListOf<String>()
        truths?.optString(0)?.takeIf { it.isNotBlank() }?.let { samples.add("Truth: $it") }
        dares?.optString(0)?.takeIf { it.isNotBlank() }?.let { samples.add("Dare: $it") }
        wyr?.optJSONObject(0)?.let { samples.add("Would You Rather: ${it.optString("a")} OR ${it.optString("b")}") }
        PackPreviewSummary(packId, total, samples)
    }
}
