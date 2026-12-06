package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReviewDao {

    @Query("SELECT * FROM customer_reviews ORDER BY timestamp DESC")
    fun getAllReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM customer_reviews WHERE deviceModelId = :modelId ORDER BY timestamp DESC")
    fun getReviewsForModel(modelId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM customer_reviews WHERE serviceId = :serviceId ORDER BY timestamp DESC")
    fun getReviewsForService(serviceId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM customer_reviews WHERE deviceModelId = :modelId AND serviceId = :serviceId ORDER BY timestamp DESC")
    fun getReviewsForModelAndService(modelId: String, serviceId: String): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reviews: List<ReviewEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity)

    @Query("UPDATE customer_reviews SET helpfulCount = helpfulCount + 1 WHERE id = :reviewId")
    suspend fun incrementHelpful(reviewId: String)

    @Query("DELETE FROM customer_reviews WHERE id = :reviewId")
    suspend fun deleteReview(reviewId: String)

    @Query("SELECT COUNT(*) FROM customer_reviews")
    suspend fun getReviewCount(): Int
}
