package com.example.timerboxing.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exercise_catalog")
internal data class CachedExercise(
    @PrimaryKey val position: Int,
    val payload: String,
)

@Dao
internal abstract class ExerciseCatalogDao {
    @Query("SELECT * FROM exercise_catalog ORDER BY position")
    abstract fun observeCatalog(): Flow<List<CachedExercise>>

    @Query("DELETE FROM exercise_catalog")
    protected abstract suspend fun clear()

    @Insert
    protected abstract suspend fun insert(exercises: List<CachedExercise>)

    @Transaction
    open suspend fun replaceCatalog(exercises: List<CachedExercise>) {
        clear()
        insert(exercises)
    }
}

@Database(entities = [CachedExercise::class], version = 1)
internal abstract class BoxingDatabase : RoomDatabase() {
    abstract fun exerciseCatalog(): ExerciseCatalogDao
}
