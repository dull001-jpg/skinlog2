package com.skinlog.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.skinlog.app.domain.Period
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id") fun observe(): Flow<List<ProfileEntity>>
    @Query("SELECT * FROM profiles ORDER BY id") suspend fun all(): List<ProfileEntity>
    @Query("SELECT COUNT(*) FROM profiles") suspend fun count(): Int
    @Upsert suspend fun upsert(profile: ProfileEntity): Long
    @Delete suspend fun delete(profile: ProfileEntity)
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY archived, name COLLATE NOCASE") fun observe(): Flow<List<ProductEntity>>
    @Query("SELECT * FROM products") suspend fun all(): List<ProductEntity>
    @Upsert suspend fun upsert(product: ProductEntity): Long
    @Delete suspend fun delete(product: ProductEntity)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_steps WHERE profileId = :profileId ORDER BY period, position, id")
    fun observe(profileId: Long): Flow<List<RoutineStepEntity>>
    @Query("SELECT * FROM routine_steps") suspend fun all(): List<RoutineStepEntity>
    @Query("SELECT COALESCE(MAX(position), -1) FROM routine_steps WHERE profileId = :profileId AND period = :period")
    suspend fun maxPosition(profileId: Long, period: Period): Int
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(step: RoutineStepEntity)
    @Upsert suspend fun upsertAll(steps: List<RoutineStepEntity>)
    @Delete suspend fun delete(step: RoutineStepEntity)
    @Query("DELETE FROM routine_steps WHERE productId = :productId") suspend fun deleteForProduct(productId: Long)
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage WHERE profileId = :profileId ORDER BY date DESC, period")
    fun observe(profileId: Long): Flow<List<UsageEntity>>
    @Query("SELECT * FROM usage") suspend fun all(): List<UsageEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(usage: UsageEntity)
    @Query("DELETE FROM usage WHERE profileId = :profileId AND productId = :productId AND date = :date AND period = :period")
    suspend fun delete(profileId: Long, productId: Long, date: Long, period: Period)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal WHERE profileId = :profileId ORDER BY date DESC")
    fun observe(profileId: Long): Flow<List<JournalEntity>>
    @Query("SELECT * FROM journal") suspend fun all(): List<JournalEntity>
    @Query("SELECT * FROM journal WHERE profileId = :profileId AND date = :date LIMIT 1")
    suspend fun find(profileId: Long, date: Long): JournalEntity?
    @Upsert suspend fun upsert(entry: JournalEntity)
    @Delete suspend fun delete(entry: JournalEntity)
}

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos WHERE profileId = :profileId ORDER BY date DESC, id DESC")
    fun observe(profileId: Long): Flow<List<PhotoEntity>>
    @Query("SELECT * FROM photos") suspend fun all(): List<PhotoEntity>
    @Query("SELECT * FROM photos WHERE profileId = :profileId") suspend fun forProfile(profileId: Long): List<PhotoEntity>
    @Insert suspend fun insert(photo: PhotoEntity)
    @Delete suspend fun delete(photo: PhotoEntity)
}

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients ORDER BY name COLLATE NOCASE") fun observe(): Flow<List<IngredientEntity>>
    @Query("SELECT * FROM ingredients") suspend fun all(): List<IngredientEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<IngredientEntity>)
    @Upsert suspend fun upsert(item: IngredientEntity)
    @Delete suspend fun delete(item: IngredientEntity)
}
