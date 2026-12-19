package com.example.data

import kotlinx.coroutines.flow.Flow

class StudySiteRepository(private val dao: StudySiteDao) {
    val allSites: Flow<List<StudySiteEntity>> = dao.observeAll()

    suspend fun addSite(name: String, url: String, logoBase64: String?): Long {
        val now = System.currentTimeMillis()
        return dao.insert(
            StudySiteEntity(
                name = name.trim(),
                url = url.trim(),
                logoBase64 = logoBase64,
                isPinned = false,
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = 0L
            )
        )
    }

    suspend fun restoreSite(site: StudySiteEntity): Long {
        return dao.insert(site)
    }

    suspend fun updateSite(existing: StudySiteEntity, name: String, url: String, logoBase64: String?) {
        dao.update(
            existing.copy(
                name = name.trim(),
                url = url.trim(),
                logoBase64 = logoBase64,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSite(site: StudySiteEntity) {
        dao.delete(site)
    }

    suspend fun markOpened(siteId: Long) {
        dao.updateLastOpened(siteId, System.currentTimeMillis())
    }

    suspend fun setPinned(siteId: Long, pinned: Boolean) {
        dao.updatePinned(siteId, pinned, System.currentTimeMillis())
    }
}
