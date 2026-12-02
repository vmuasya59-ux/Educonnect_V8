package com.educonnect.v8.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "school_notes")
data class SchoolNote(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val body: String, val createdAt: Long = System.currentTimeMillis(), val synced: Boolean = false)

@Entity(tableName = "learning_resources")
data class LearningResource(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val subject: String, val grade: Int, val kind: String, val description: String, val createdAt: Long = System.currentTimeMillis(), val synced: Boolean = false)

@Entity(tableName = "assignments")
data class Assignment(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val subject: String, val grade: Int, val instructions: String, val dueAt: Long, val teacher: String, val createdAt: Long = System.currentTimeMillis(), val synced: Boolean = false)

@Entity(tableName = "submissions")
data class Submission(@PrimaryKey(autoGenerate = true) val id: Long = 0, val assignmentId: Long, val learner: String, val answer: String, val score: Int? = null, val feedback: String = "", val submittedAt: Long = System.currentTimeMillis(), val synced: Boolean = false)

@Entity(tableName = "school_users")
data class SchoolUser(@PrimaryKey val userId: String, val fullName: String, val email: String, val role: String, val grade: Int? = null, val linkedLearnerId: String? = null, val active: Boolean = true)

@Entity(tableName = "meetings")
data class Meeting(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val roomCode: String, val host: String, val startsAt: Long, val video: Boolean = true, val synced: Boolean = false)

@Dao
interface SchoolNoteDao {
    @Query("SELECT * FROM school_notes ORDER BY createdAt DESC") suspend fun all(): List<SchoolNote>
    @Insert suspend fun insert(note: SchoolNote): Long
    @Query("SELECT * FROM school_notes WHERE synced = 0") suspend fun pendingSync(): List<SchoolNote>
    @Query("UPDATE school_notes SET synced = 1 WHERE id IN (:ids)") suspend fun markSynced(ids: List<Long>)
}

@Dao
interface EduDao {
    @Query("SELECT * FROM learning_resources ORDER BY grade, subject, title") suspend fun resources(): List<LearningResource>
    @Insert suspend fun addResource(item: LearningResource): Long
    @Query("SELECT * FROM assignments ORDER BY dueAt") suspend fun assignments(): List<Assignment>
    @Insert suspend fun addAssignment(item: Assignment): Long
    @Query("SELECT * FROM submissions ORDER BY submittedAt DESC") suspend fun submissions(): List<Submission>
    @Insert suspend fun addSubmission(item: Submission): Long
    @Query("UPDATE submissions SET score = :score, feedback = :feedback, synced = 0 WHERE id = :id") suspend fun markSubmission(id: Long, score: Int, feedback: String)
    @Query("SELECT * FROM school_users ORDER BY role, fullName") suspend fun users(): List<SchoolUser>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveUser(user: SchoolUser)
    @Query("SELECT * FROM meetings ORDER BY startsAt") suspend fun meetings(): List<Meeting>
    @Query("SELECT * FROM meetings WHERE synced = 0") suspend fun pendingMeetings(): List<Meeting>
    @Query("UPDATE meetings SET synced = 1 WHERE id IN (:ids)") suspend fun markMeetingsSynced(ids: List<Long>)
    @Insert suspend fun addMeeting(meeting: Meeting): Long
    @Query("UPDATE learning_resources SET synced = 1 WHERE id IN (:ids)") suspend fun markResourcesSynced(ids: List<Long>)
    @Query("UPDATE assignments SET synced = 1 WHERE id IN (:ids)") suspend fun markAssignmentsSynced(ids: List<Long>)
    @Query("UPDATE submissions SET synced = 1 WHERE id IN (:ids)") suspend fun markSubmissionsSynced(ids: List<Long>)
    @Query("SELECT * FROM learning_resources WHERE synced = 0") suspend fun pendingResources(): List<LearningResource>
    @Query("SELECT * FROM assignments WHERE synced = 0") suspend fun pendingAssignments(): List<Assignment>
    @Query("SELECT * FROM submissions WHERE synced = 0") suspend fun pendingSubmissions(): List<Submission>
}

@Database(entities = [SchoolNote::class, LearningResource::class, Assignment::class, Submission::class, SchoolUser::class, Meeting::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notes(): SchoolNoteDao
    abstract fun edu(): EduDao
    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS learning_resources (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, subject TEXT NOT NULL, grade INTEGER NOT NULL, kind TEXT NOT NULL, description TEXT NOT NULL, createdAt INTEGER NOT NULL, synced INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS assignments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, subject TEXT NOT NULL, grade INTEGER NOT NULL, instructions TEXT NOT NULL, dueAt INTEGER NOT NULL, teacher TEXT NOT NULL, createdAt INTEGER NOT NULL, synced INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS submissions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, assignmentId INTEGER NOT NULL, learner TEXT NOT NULL, answer TEXT NOT NULL, score INTEGER, feedback TEXT NOT NULL, submittedAt INTEGER NOT NULL, synced INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS school_users (userId TEXT NOT NULL PRIMARY KEY, fullName TEXT NOT NULL, email TEXT NOT NULL, role TEXT NOT NULL, grade INTEGER, linkedLearnerId TEXT, active INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS meetings (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, roomCode TEXT NOT NULL, host TEXT NOT NULL, startsAt INTEGER NOT NULL, video INTEGER NOT NULL, synced INTEGER NOT NULL)")
            }
        }
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "educonnect-v8.db")
                .addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
        }
    }
}
