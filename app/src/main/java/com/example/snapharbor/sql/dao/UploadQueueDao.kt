package com.example.snapharbor.sql.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import com.example.snapharbor.sql.entities.UploadQueueEntity
import com.example.snapharbor.sql.entities.UploadStatus

@Dao
interface UploadQueueDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: UploadQueueEntity): Long

    @Query("SELECT * FROM upload_queue WHERE sha256 = :sha256 LIMIT 1")
    suspend fun getBySha256(sha256: String): UploadQueueEntity?

    @Query(
        """
        SELECT * FROM upload_queue
        WHERE status = :status
          AND next_attempt_at <= :now
        ORDER BY created_at ASC
        LIMIT 1
        """
    )
    suspend fun getNextPending(
        now: Long,
        status: UploadStatus
    ): UploadQueueEntity?

    @Query(
        """
        SELECT COUNT(*) FROM upload_queue
        WHERE status IN (:statuses)
        """
    )
    suspend fun countByStatuses(statuses: List<UploadStatus>): Int

    @Query(
        """
        SELECT * FROM upload_queue
        WHERE status != :completed
        ORDER BY created_at ASC
        """
    )
    suspend fun getVisible(completed: UploadStatus): List<UploadQueueEntity>

    @Update
    suspend fun update(item: UploadQueueEntity)

    @Query(
        """
        UPDATE upload_queue
        SET status = :pending, updated_at = :updatedAt
        WHERE status = :uploading
        """
    )
    suspend fun resetStuckUploading(
        pending: UploadStatus,
        uploading: UploadStatus,
        updatedAt: Long
    ): Int
}
