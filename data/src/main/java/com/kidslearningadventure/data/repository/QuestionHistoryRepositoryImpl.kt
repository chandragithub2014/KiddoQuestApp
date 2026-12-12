package com.kidslearningadventure.data.repository

import com.kidslearningadventure.core.common.IoDispatcher
import com.kidslearningadventure.core.database.dao.QuestionHistoryDao
import com.kidslearningadventure.core.database.entity.QuestionHistoryEntity
import com.kidslearningadventure.domain.education.QuestionResult
import com.kidslearningadventure.domain.repository.QuestionHistoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuestionHistoryRepositoryImpl @Inject constructor(
    private val questionHistoryDao: QuestionHistoryDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QuestionHistoryRepository {

    override suspend fun getRecentQuestionKeys(
        levelNumber: Int,
        limit: Int,
    ): List<String> = withContext(ioDispatcher) {
        questionHistoryDao.getRecentQuestionKeys(levelNumber = levelNumber, limit = limit)
    }

    override suspend fun recordAskedQuestions(
        levelNumber: Int,
        results: List<QuestionResult>,
        timestampEpochMillis: Long,
    ) = withContext(ioDispatcher) {
        if (results.isEmpty()) return@withContext
        val entities = results.mapIndexed { index, result ->
            QuestionHistoryEntity(
                levelNumber = levelNumber,
                questionKey = result.questionKey,
                answeredCorrectly = result.isCorrect,
                askedAtEpochMillis = timestampEpochMillis + index,
            )
        }
        questionHistoryDao.insertHistory(entities)
    }

    override suspend fun clearHistoryForLevel(levelNumber: Int) = withContext(ioDispatcher) {
        questionHistoryDao.clearForLevel(levelNumber)
    }
}
