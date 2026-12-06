package com.example.snapharbor.network.mapper

import com.example.snapharbor.fileSentEvent
import com.example.snapharbor.sql.entities.UploadStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class FileQueueMapperTest {

    @Test
    fun mapsFileEventToQueueEntity() {
        val event = fileSentEvent(fileName = "q.png", sha256 = "hash")

        val entity = FileQueueMapper().map(event)

        assertEquals("q.png", entity.fileName)
        assertEquals(event.fileUri, entity.fileUri)
        assertEquals("hash", entity.sha256)
        assertEquals(UploadStatus.PENDING, entity.status)
        assertEquals(0, entity.attempts)
    }
}
