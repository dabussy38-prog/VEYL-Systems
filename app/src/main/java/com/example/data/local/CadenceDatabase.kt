package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.model.PresetColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        RoutineActivityEntity::class,
        CompletionRecordEntity::class,
        TaskItemEntity::class,
        SubtaskEntity::class,
        CategoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun routineDao(): RoutineDao
    abstract fun completionDao(): CompletionDao
    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceDatabase? = null

        fun getInstance(context: Context): CadenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): CadenceDatabase {
            return Room.databaseBuilder(
                appContext,
                CadenceDatabase::class.java,
                "cadence_routine.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultCategories(getInstance(appContext).categoryDao())
                        }
                    }
                })
                .build()
        }

        suspend fun seedDefaultCategories(categoryDao: CategoryDao) {
            if (categoryDao.getCategoriesOnce().isEmpty()) {
                categoryDao.insertCategories(
                    PresetColors.defaultCategories.map { it.toEntity() }
                )
            }
        }
    }
}
