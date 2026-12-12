package com.kidslearningadventure.domain.education

import javax.inject.Inject
import kotlin.random.Random

/**
 * Selects a randomized, duplicate-free batch of questions from a candidate pool while
 * avoiding recently asked questions until the unseen pool is exhausted.
 */
class QuestionPoolSelector @Inject constructor() {

    fun <Q : EducationalQuestion> selectQuestions(
        candidatePool: List<Q>,
        count: Int,
        recentQuestionKeys: List<String>,
        random: Random = Random.Default,
    ): List<Q> {
        if (count <= 0 || candidatePool.isEmpty()) return emptyList()

        // Deduplicate candidate pool by stable questionKey first
        val uniqueCandidates = candidatePool.distinctBy { it.questionKey }
        val targetCount = minOf(count, uniqueCandidates.size)
        val recentSet = recentQuestionKeys.toSet()

        val unseen = uniqueCandidates.filter { it.questionKey !in recentSet }.shuffled(random)
        if (unseen.size >= targetCount) {
            return unseen.take(targetCount)
        }

        // Pool exhausted: use all remaining unseen items first, then fill with oldest-used items
        val recentIndexMap = recentQuestionKeys
            .withIndex()
            .associate { (index, key) -> key to index }

        val previouslyUsed = uniqueCandidates
            .filter { it.questionKey in recentSet }
            // Larger index in recentQuestionKeys (ordered newest-first) means older / safer to reuse first
            .sortedByDescending { recentIndexMap[it.questionKey] ?: Int.MAX_VALUE }
            .let { ordered ->
                val needed = targetCount - unseen.size
                // Shuffle slightly within the oldest window so retries remain fresh
                val windowSize = minOf(ordered.size, maxOf(needed * 2, needed))
                ordered.take(windowSize).shuffled(random)
            }

        return (unseen + previouslyUsed).distinctBy { it.questionKey }.take(targetCount)
    }
}
