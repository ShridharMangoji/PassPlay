package com.example.data.model

enum class GameType(
    val id: String,
    val challengePrefix: String
) {
    GUESS_WORD("guess_word", "GUESS"),
    TRUTH_OR_DARE("truth_or_dare", "TOD"),
    WHO_KNOWS_BEST("who_knows_best", "WKWB"),
    SECRET_IDENTITY("secret_identity", "SECRET"),
    WOULD_YOU_RATHER("would_you_rather", "WYR"),
    CUSTOM_QUESTIONS("custom_questions", "CUSTOM");

    companion object {
        fun fromId(id: String): GameType = entries.firstOrNull { it.id == id } ?: GUESS_WORD
        fun fromPrefix(prefix: String): GameType? =
            entries.firstOrNull { it.challengePrefix.equals(prefix, ignoreCase = true) }
    }
}

enum class PackId(
    val id: String,
    val sku: String,
    val displayName: String,
    val subtitle: String,
    val defaultPriceInr: Int,
    val isSpicy: Boolean = false
) {
    CLASSIC("classic", "", "Classic Free", "Hundreds of party essentials included free", 0),
    COLLEGE("college", "pack_college", "College Chaos", "Hostel life, exam myths & campus laughs", 79),
    COUPLES("couples", "pack_couples", "Couples Night", "Date night secrets, sweet dares & quirks", 79),
    FAMILY("family", "pack_family", "Family Fun", "Wholesome laughs for all generations", 79),
    SPICY("spicy", "pack_spicy", "Spicy 18+", "Flirty, bold prompts strictly for adults 18+", 99, isSpicy = true);

    companion object {
        const val SKU_REMOVE_ADS = "remove_ads"
        const val SKU_ALL_ACCESS = "pack_all_access"
        val PREMIUM_PACKS = listOf(COLLEGE, COUPLES, FAMILY, SPICY)
        val ALL_SKUS = listOf(
            SKU_REMOVE_ADS,
            COLLEGE.sku,
            COUPLES.sku,
            FAMILY.sku,
            SPICY.sku,
            SKU_ALL_ACCESS
        )

        fun fromId(id: String): PackId = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class VibeLevel(val id: String, val label: String) {
    CHILL("chill", "Chill"),
    FUN("fun", "Fun"),
    SPICY("spicy", "Spicy 18+");

    companion object {
        fun fromId(id: String): VibeLevel = entries.firstOrNull { it.id == id } ?: CHILL
    }
}

enum class CustomItemType(val id: String, val label: String) {
    WORD("word", "Guess Word"),
    TRUTH("truth", "Truth"),
    DARE("dare", "Dare"),
    WKWB("wkwb", "Who Knows Best"),
    WYR("wyr", "Would You Rather");

    companion object {
        fun fromId(id: String): CustomItemType = entries.firstOrNull { it.id == id } ?: TRUTH
    }
}

data class Player(
    val id: Long = 0,
    val name: String,
    val avatarEmoji: String,
    val colorHex: Long
)

data class WordCard(
    val word: String,
    val category: String,
    val packId: String = PackId.CLASSIC.id,
    val language: String = "en"
)

data class TruthOrDarePrompt(
    val text: String,
    val isDare: Boolean,
    val level: VibeLevel = VibeLevel.CHILL,
    val timerSeconds: Int = 0,
    val packId: String = PackId.CLASSIC.id,
    val language: String = "en"
)

enum class WkwbQuestionKind { CHOICE, SLIDER, YES_NO }

data class WkwbQuestion(
    val prompt: String,
    val kind: WkwbQuestionKind = WkwbQuestionKind.CHOICE,
    val options: List<String> = emptyList(),
    val sliderMin: Int = 1,
    val sliderMax: Int = 10,
    val packId: String = PackId.CLASSIC.id
)

data class SecretIdentityPair(
    val secretWord: String,
    val decoyWord: String,
    val category: String,
    val packId: String = PackId.CLASSIC.id
)

data class WyrDilemma(
    val optionA: String,
    val optionB: String,
    val category: String = "Classic",
    val packId: String = PackId.CLASSIC.id
)

data class GameSessionConfig(
    val gameType: GameType = GameType.GUESS_WORD,
    val players: List<Player> = emptyList(),
    val rounds: Int = 3, // 0 = Endless
    val selectedPacks: Set<String> = setOf(PackId.CLASSIC.id),
    val vibeLevel: VibeLevel = VibeLevel.CHILL,
    val customOnly: Boolean = false,
    val includeCustomItems: Boolean = true,
    val guessTimerSeconds: Int = 60,
    val guessCategory: String = "All",
    val secretImposterCount: Int = 1,
    val secretDiscussionMinutes: Int = 2,
    val wyrGroupQuickMode: Boolean = false,
    val challengeTargetScore: Int? = null
)

data class ChallengeCode(
    val gameType: GameType,
    val targetScore: Int,
    val rawCode: String
) {
    companion object {
        fun generate(gameType: GameType, score: Int): String {
            return "PP-${gameType.challengePrefix}-${score.coerceAtLeast(1)}"
        }

        fun parse(input: String): ChallengeCode? {
            val cleaned = input.trim().uppercase()
            val parts = cleaned.split("-")
            if (parts.size != 3 || parts[0] != "PP") return null
            val game = GameType.fromPrefix(parts[1]) ?: return null
            val target = parts[2].toIntOrNull()?.takeIf { it in 1..999 } ?: return null
            return ChallengeCode(game, target, cleaned)
        }
    }
}

object PlayerPalette {
    val emojis = listOf(
        "🦊", "🐼", "🦁", "🐙", "🦄", "🐸",
        "🐯", "🐨", "🦖", "🐝", "🦉", "🐧",
        "🚀", "⚡", "🔥", "🌟"
    )
    val colors = listOf(
        0xFF8B5CF6L, 0xFFFF3D9AL, 0xFF22D3EEL, 0xFFA3E635L,
        0xFFFBBF24L, 0xFFFB7185L, 0xFF38BDF8L, 0xFFC084FCL,
        0xFF34D399L, 0xFFFB923CL, 0xFFF472B6L, 0xFF60A5FAL
    )

    fun makeUniqueName(raw: String, existing: List<String>): String {
        val base = raw.trim().ifEmpty { "Player" }.take(20)
        if (existing.none { it.equals(base, ignoreCase = true) }) return base
        var idx = 2
        while (existing.any { it.equals("$base $idx", ignoreCase = true) }) {
            idx++
        }
        return "$base $idx"
    }
}
