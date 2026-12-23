package com.skinlog.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class, ProductEntity::class, RoutineStepEntity::class, UsageEntity::class,
        JournalEntity::class, PhotoEntity::class, IngredientEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SkinDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao
    abstract fun products(): ProductDao
    abstract fun routines(): RoutineDao
    abstract fun usage(): UsageDao
    abstract fun journal(): JournalDao
    abstract fun photos(): PhotoDao
    abstract fun ingredients(): IngredientDao

    companion object {
        /** Add explicit Migration objects here when the version changes; user data must not be dropped. */
        fun create(context: Context): SkinDatabase =
            Room.databaseBuilder(context, SkinDatabase::class.java, "skinlog.db").build()
    }
}
