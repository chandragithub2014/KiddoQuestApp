package com.kidslearningadventure.data.repository

import com.kidslearningadventure.core.common.IoDispatcher
import com.kidslearningadventure.core.database.dao.ColoringArtworkDao
import com.kidslearningadventure.core.database.entity.ColoringArtworkEntity
import com.kidslearningadventure.domain.model.SavedColoringArtwork
import com.kidslearningadventure.domain.repository.ColoringRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ColoringRepositoryImpl @Inject constructor(
    private val coloringArtworkDao: ColoringArtworkDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ColoringRepository {

    override fun observeAllArtworks(): Flow<List<SavedColoringArtwork>> =
        coloringArtworkDao.observeAllArtworks().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getArtwork(sceneId: String): SavedColoringArtwork? =
        withContext(ioDispatcher) {
            coloringArtworkDao.getArtwork(sceneId)?.toDomain()
        }

    override suspend fun saveArtwork(artwork: SavedColoringArtwork) =
        withContext(ioDispatcher) {
            coloringArtworkDao.upsert(
                ColoringArtworkEntity(
                    sceneId = artwork.sceneId,
                    sceneTitle = artwork.sceneTitle,
                    isCompleted = artwork.isCompleted,
                    serializedState = artwork.serializedState,
                    savedImagePath = artwork.savedImagePath,
                    completedAtEpochMillis = artwork.completedAtEpochMillis,
                    updatedAtEpochMillis = artwork.updatedAtEpochMillis,
                ),
            )
        }

    override suspend fun deleteArtwork(sceneId: String) =
        withContext(ioDispatcher) {
            coloringArtworkDao.deleteBySceneId(sceneId)
        }

    private fun ColoringArtworkEntity.toDomain() = SavedColoringArtwork(
        sceneId = sceneId,
        sceneTitle = sceneTitle,
        isCompleted = isCompleted,
        serializedState = serializedState,
        savedImagePath = savedImagePath,
        completedAtEpochMillis = completedAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
}
