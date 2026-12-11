package fr.leboncoin.data.repository

import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.data.network.model.AlbumDto

class FakeAlbumApiService : AlbumApiService {

    var albums: List<AlbumDto> = emptyList()
    var failure: Throwable? = null
    var callCount: Int = 0
        private set

    override suspend fun getAlbums(): List<AlbumDto> {
        callCount++
        failure?.let { throw it }
        return albums
    }
}
