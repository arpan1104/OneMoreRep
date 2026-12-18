package com.jimmyjim.ironsync.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jimmyjim.ironsync.data.local.dao.BodyMeasurementDao
import com.jimmyjim.ironsync.data.local.dao.BodyWeightDao
import com.jimmyjim.ironsync.data.local.dao.CrewFriendDao
import com.jimmyjim.ironsync.data.local.dao.ExerciseDao
import com.jimmyjim.ironsync.data.local.dao.PendingDeleteDao
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordDao
import com.jimmyjim.ironsync.data.local.dao.ProfileDao
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.CrewFriendEntity
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.local.entity.ExerciseFtsEntity
import com.jimmyjim.ironsync.data.local.entity.PendingDeleteEntity
import com.jimmyjim.ironsync.data.local.entity.PersonalRecordEntity
import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity

@Database(
    entities = [
        ProfileEntity::class,
        ExerciseEntity::class,
        ExerciseFtsEntity::class,
        PrEntryEntity::class,
        PersonalRecordEntity::class,
        BodyWeightEntity::class,
        BodyMeasurementEntity::class,
        CrewFriendEntity::class,
        PendingDeleteEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class IronSyncDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun personalRecordDao(): PersonalRecordDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun bodyMeasurementDao(): BodyMeasurementDao
    abstract fun crewFriendDao(): CrewFriendDao
    abstract fun pendingDeleteDao(): PendingDeleteDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN popularity INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exercises_popularity ON exercises(popularity)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN key_lifts_json TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE profiles ADD COLUMN workout_split_json TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN email TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS crew_friends (
                        user_id TEXT NOT NULL,
                        friend_id TEXT NOT NULL,
                        created_at INTEGER NOT NULL,
                        PRIMARY KEY(user_id, friend_id)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_deletes (
                        id TEXT NOT NULL PRIMARY KEY,
                        table_name TEXT NOT NULL,
                        user_id TEXT NOT NULL,
                        target_id TEXT NOT NULL,
                        created_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS body_measurements (
                        id TEXT NOT NULL PRIMARY KEY,
                        user_id TEXT NOT NULL,
                        site_id TEXT NOT NULL,
                        value_cm REAL NOT NULL,
                        note TEXT NOT NULL,
                        measured_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL,
                        sync_status TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_body_measurements_user_id_site_id_measured_at ON body_measurements(user_id, site_id, measured_at)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_body_measurements_sync_status ON body_measurements(sync_status)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN avatar_photo TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): IronSyncDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                IronSyncDatabase::class.java,
                "ironsync.db"
            )
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .build()
        }
    }
}
