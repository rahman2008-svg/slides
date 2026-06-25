package com.example.data

import kotlinx.coroutines.flow.Flow

class PresentationRepository(private val dao: PresentationDao) {
    val allPresentations: Flow<List<PresentationEntity>> = dao.getAllPresentations()

    suspend fun getPresentationById(id: Long): PresentationEntity? {
        return dao.getPresentationById(id)
    }

    suspend fun insert(presentation: PresentationEntity): Long {
        return dao.insertPresentation(presentation)
    }

    suspend fun update(presentation: PresentationEntity) {
        dao.updatePresentation(presentation)
    }

    suspend fun deleteById(id: Long) {
        dao.deletePresentationById(id)
    }
}
