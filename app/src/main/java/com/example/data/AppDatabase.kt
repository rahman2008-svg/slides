package com.example.data

import android.content.Context
import androidx.room.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class SlideTypeConverter {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val type = Types.newParameterizedType(List::class.java, Slide::class.java)
    private val adapter = moshi.adapter<List<Slide>>(type)

    @TypeConverter
    fun fromString(value: String?): List<Slide>? {
        if (value.isNullOrEmpty()) return emptyList()
        return try {
            adapter.fromJson(value)
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun toString(list: List<Slide>?): String? {
        if (list == null) return null
        return adapter.toJson(list)
    }
}

@Dao
interface PresentationDao {
    @Query("SELECT * FROM presentations ORDER BY updatedAt DESC")
    fun getAllPresentations(): Flow<List<PresentationEntity>>

    @Query("SELECT * FROM presentations WHERE id = :id LIMIT 1")
    suspend fun getPresentationById(id: Long): PresentationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPresentation(presentation: PresentationEntity): Long

    @Update
    suspend fun updatePresentation(presentation: PresentationEntity)

    @Delete
    suspend fun deletePresentation(presentation: PresentationEntity)

    @Query("DELETE FROM presentations WHERE id = :id")
    suspend fun deletePresentationById(id: Long)
}

@Database(entities = [PresentationEntity::class], version = 1, exportSchema = false)
@TypeConverters(SlideTypeConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun presentationDao(): PresentationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nexslides_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
