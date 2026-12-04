package com.example.snapharbor.network.mapper

import com.example.snapharbor.events.model.FileSentEvent
import com.example.snapharbor.sql.entities.UploadQueueEntity

class FileQueueMapper {

    fun map(file: FileSentEvent): UploadQueueEntity {

        return UploadQueueEntity(
            fileName = file.fileName,
            fileUri = file.fileUri,
            sha256 = file.sha256,
        )
    }
}