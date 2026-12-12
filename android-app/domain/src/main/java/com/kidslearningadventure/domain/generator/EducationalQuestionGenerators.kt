package com.kidslearningadventure.domain.generator

import com.kidslearningadventure.domain.education.EducationalQuestion
import javax.inject.Inject
import kotlin.random.Random

// -----------------------------------------------------------------------------
// LEVEL 2 – Find the Missing Number (1–100)
// -----------------------------------------------------------------------------

enum class MissingNumberPosition {
    BEFORE,
    BETWEEN,
    AFTER,
}

data class MissingNumberQuestion(
    override val questionKey: String,
    val sequence: List<Int?>,
    val missingIndex: Int,
    val missingValue: Int,
    val positionType: MissingNumberPosition,
    override val promptText: String,
    override val spokenPrompt: String,
) : EducationalQuestion {
    override val correctAnswerDisplay: String = missingValue.toString()
}

class MissingNumberGenerator @Inject constructor() {

    /**
     * Generates a rich pool of missing-number sequences across 1..100 covering BEFORE,
     * BETWEEN, and AFTER question types with stable unique question keys.
     */
    fun generateCandidatePool(random: Random = Random.Default): List<MissingNumberQuestion> {
        val pool = mutableListOf<MissingNumberQuestion>()

        // 1. Missing BEFORE: __, n+1, n+2, n+3 (missingValue in 1..97)
        for (start in 1..97) {
            pool.add(
                MissingNumberQuestion(
                    questionKey = "L2_BEFORE_$start",
                    sequence = listOf(null, start + 1, start + 2, start + 3),
                    missingIndex = 0,
                    missingValue = start,
                    positionType = MissingNumberPosition.BEFORE,
                    promptText = "What number comes before ${start + 1}?",
                    spokenPrompt = "Find the missing number before ${start + 1}, ${start + 2}, ${start + 3}.",
                ),
            )
        }

        // 2. Missing IN BETWEEN: start, start+1, __, start+3 (missingValue in 3..99)
        for (start in 1..97) {
            val missingIndex = if (start % 2 == 0) 1 else 2
            val missingVal = start + missingIndex
            val seq = (0..3).map { offset -> if (offset == missingIndex) null else start + offset }
            pool.add(
                MissingNumberQuestion(
                    questionKey = "L2_BETWEEN_${start}_$missingIndex",
                    sequence = seq,
                    missingIndex = missingIndex,
                    missingValue = missingVal,
                    positionType = MissingNumberPosition.BETWEEN,
                    promptText = "Find the missing number in between!",
                    spokenPrompt = "Find the missing number between ${missingVal - 1} and ${missingVal + 1}.",
                ),
            )
        }

        // 3. Missing AFTER: start, start+1, start+2, __ (missingValue in 4..100)
        for (start in 1..97) {
            val missingVal = start + 3
            pool.add(
                MissingNumberQuestion(
                    questionKey = "L2_AFTER_$missingVal",
                    sequence = listOf(start, start + 1, start + 2, null),
                    missingIndex = 3,
                    missingValue = missingVal,
                    positionType = MissingNumberPosition.AFTER,
                    promptText = "What number comes after ${missingVal - 1}?",
                    spokenPrompt = "Find the missing number after $start, ${start + 1}, ${start + 2}.",
                ),
            )
        }

        return pool.shuffled(random)
    }
}

// -----------------------------------------------------------------------------
// LEVEL 4 – Greater Than and Less Than (1–100)
// -----------------------------------------------------------------------------

enum class ComparisonType {
    GREATER,
    SMALLER,
}

data class NumberComparisonQuestion(
    override val questionKey: String,
    val leftNumber: Int,
    val rightNumber: Int,
    val comparisonType: ComparisonType,
    val expectedNumber: Int,
    override val promptText: String,
    override val spokenPrompt: String,
) : EducationalQuestion {
    override val correctAnswerDisplay: String = expectedNumber.toString()
}

class NumberComparisonGenerator @Inject constructor() {

    /**
     * Generates a varied pool of distinct 1..100 pairs balanced between GREATER and SMALLER.
     */
    fun generateCandidatePool(
        poolSize: Int = 140,
        random: Random = Random.Default,
    ): List<NumberComparisonQuestion> {
        val seenKeys = HashSet<String>()
        val result = mutableListOf<NumberComparisonQuestion>()

        var attempts = 0
        while (result.size < poolSize && attempts < poolSize * 8) {
            attempts++
            val a = random.nextInt(1, 101)
            val b = random.nextInt(1, 101)
            if (a == b) continue

            val type = if (result.size % 2 == 0) ComparisonType.GREATER else ComparisonType.SMALLER
            val minN = minOf(a, b)
            val maxN = maxOf(a, b)
            val key = "L4_${type.name}_${minN}_$maxN"
            if (!seenKeys.add(key)) continue

            val expected = if (type == ComparisonType.GREATER) maxN else minN
            val keyword = if (type == ComparisonType.GREATER) "greater" else "smaller"
            result.add(
                NumberComparisonQuestion(
                    questionKey = key,
                    leftNumber = a,
                    rightNumber = b,
                    comparisonType = type,
                    expectedNumber = expected,
                    promptText = "Which number is $keyword?",
                    spokenPrompt = "Which number is $keyword: $a or $b?",
                ),
            )
        }

        return result.shuffled(random)
    }
}

// -----------------------------------------------------------------------------
// LEVEL 6 – Count the Objects
// -----------------------------------------------------------------------------

enum class CountingObjectType(
    val singularName: String,
    val pluralName: String,
) {
    FLOWER("flower", "flowers"),
    DOG("dog", "dogs"),
    CAT("cat", "cats"),
    APPLE("apple", "apples"),
    BIRD("bird", "birds"),
    SUN("sun", "suns"),
    CAR("car", "cars"),
    STAR("star", "stars"),
}

data class CountingQuestion(
    override val questionKey: String,
    val objectType: CountingObjectType,
    val count: Int,
    override val promptText: String,
    override val spokenPrompt: String,
) : EducationalQuestion {
    override val correctAnswerDisplay: String = count.toString()
}

class CountingQuestionGenerator @Inject constructor() {

    /**
     * Generates all combinations of 8 familiar object types across countable quantities 1..12 (96 questions).
     */
    fun generateCandidatePool(random: Random = Random.Default): List<CountingQuestion> {
        val pool = mutableListOf<CountingQuestion>()
        for (objectType in CountingObjectType.entries) {
            for (count in 1..12) {
                val label = objectType.pluralName
                pool.add(
                    CountingQuestion(
                        questionKey = "L6_${objectType.name}_$count",
                        objectType = objectType,
                        count = count,
                        promptText = "How many $label do you see?",
                        spokenPrompt = "Count the $label! How many $label can you see?",
                    ),
                )
            }
        }
        return pool.shuffled(random)
    }
}

// -----------------------------------------------------------------------------
// LEVEL 8 – Image-Based Spelling
// -----------------------------------------------------------------------------

enum class SpellingArtworkKey {
    APPLE, CAT, DOG, SUN, BALL, FISH, BOOK,
    CAR, BUS, CUP, HAT, BED, BEE, BUG, OWL,
    PIG, COW, HEN, FOX, STAR, MOON, TREE, LEAF,
    BOAT, CAKE, KITE, DUCK, FROG, DRUM, BELL,
}

data class SpellingQuestion(
    override val questionKey: String,
    val word: String,
    val artworkKey: SpellingArtworkKey,
    val friendlyClue: String,
    override val promptText: String,
    override val spokenPrompt: String,
) : EducationalQuestion {
    override val correctAnswerDisplay: String = word
}

class SpellingQuestionGenerator @Inject constructor() {

    fun generateCandidatePool(random: Random = Random.Default): List<SpellingQuestion> {
        val catalog = listOf(
            Triple("APPLE", SpellingArtworkKey.APPLE, "A crunchy red fruit"),
            Triple("CAT", SpellingArtworkKey.CAT, "A furry pet that says meow"),
            Triple("DOG", SpellingArtworkKey.DOG, "A friendly pet that says woof"),
            Triple("SUN", SpellingArtworkKey.SUN, "Shines brightly in the daytime sky"),
            Triple("BALL", SpellingArtworkKey.BALL, "A round toy you can bounce"),
            Triple("FISH", SpellingArtworkKey.FISH, "Swims happily in water"),
            Triple("BOOK", SpellingArtworkKey.BOOK, "Full of fun stories to read"),
            Triple("CAR", SpellingArtworkKey.CAR, "Has four wheels and drives on roads"),
            Triple("BUS", SpellingArtworkKey.BUS, "A big vehicle that takes kids to school"),
            Triple("CUP", SpellingArtworkKey.CUP, "You drink milk or water from it"),
            Triple("HAT", SpellingArtworkKey.HAT, "You wear it on your head"),
            Triple("BED", SpellingArtworkKey.BED, "A cozy place to sleep at night"),
            Triple("BEE", SpellingArtworkKey.BEE, "A buzzing yellow insect that makes honey"),
            Triple("BUG", SpellingArtworkKey.BUG, "A tiny spotted beetle in the garden"),
            Triple("OWL", SpellingArtworkKey.OWL, "A wise bird with big eyes"),
            Triple("PIG", SpellingArtworkKey.PIG, "A pink farm animal that says oink"),
            Triple("COW", SpellingArtworkKey.COW, "A farm animal that gives milk"),
            Triple("HEN", SpellingArtworkKey.HEN, "A farm bird that lays eggs"),
            Triple("FOX", SpellingArtworkKey.FOX, "An orange animal with a bushy tail"),
            Triple("STAR", SpellingArtworkKey.STAR, "Twinkles high in the night sky"),
            Triple("MOON", SpellingArtworkKey.MOON, "Glows softly at night"),
            Triple("TREE", SpellingArtworkKey.TREE, "Tall green plant with a trunk"),
            Triple("LEAF", SpellingArtworkKey.LEAF, "Grows green on a tree branch"),
            Triple("BOAT", SpellingArtworkKey.BOAT, "Floats and sails on the water"),
            Triple("CAKE", SpellingArtworkKey.CAKE, "A yummy birthday treat with candles"),
            Triple("KITE", SpellingArtworkKey.KITE, "Flies high in the windy sky"),
            Triple("DUCK", SpellingArtworkKey.DUCK, "A yellow pond bird that says quack"),
            Triple("FROG", SpellingArtworkKey.FROG, "A green jumper that says ribbit"),
            Triple("DRUM", SpellingArtworkKey.DRUM, "Tap it to make a musical beat"),
            Triple("BELL", SpellingArtworkKey.BELL, "Rings with a bright ding-dong sound"),
        )

        return catalog.map { (word, artwork, clue) ->
            SpellingQuestion(
                questionKey = "L8_$word",
                word = word,
                artworkKey = artwork,
                friendlyClue = clue,
                promptText = "Spell the picture word!",
                spokenPrompt = "Look at the picture and spell the word $word. $clue.",
            )
        }.shuffled(random)
    }
}

// -----------------------------------------------------------------------------
// LEVEL 10 – Sight Word Recognition
// -----------------------------------------------------------------------------

data class SightWordQuestion(
    override val questionKey: String,
    val targetWord: String,
    val options: List<String>,
    override val promptText: String,
    override val spokenPrompt: String,
) : EducationalQuestion {
    override val correctAnswerDisplay: String = targetWord
}

class SightWordGenerator @Inject constructor() {

    private val sightWords = listOf(
        "THE", "AND", "YOU", "FOR", "ARE", "BUT", "NOT", "CAN", "SEE", "BIG",
        "RED", "RUN", "ONE", "TWO", "PLAY", "JUMP", "BLUE", "COME", "DOWN", "FIND",
        "GOOD", "HAVE", "HERE", "HELP", "LIKE", "LOOK", "MAKE", "SAID", "SOME", "THIS",
        "THAT", "THEY", "WITH", "WHAT", "WHEN", "YOUR", "FROM", "AWAY", "FUNNY", "WHERE",
        "THREE", "GREEN", "HAPPY", "LITTLE", "YELLOW",
    )

    fun generateCandidatePool(random: Random = Random.Default): List<SightWordQuestion> {
        return sightWords.map { target ->
            val distractors = sightWords
                .filter { it != target }
                .shuffled(random)
                .take(2)
            val options = (distractors + target).shuffled(random)
            SightWordQuestion(
                questionKey = "L10_$target",
                targetWord = target,
                options = options,
                promptText = "Tap the word: $target",
                spokenPrompt = "Listen carefully! Find and tap the word $target.",
            )
        }.shuffled(random)
    }
}
