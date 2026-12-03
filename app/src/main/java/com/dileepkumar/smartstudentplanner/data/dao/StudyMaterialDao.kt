package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyMaterialDao {

    @Query("SELECT * FROM study_materials WHERE studentId = :studentId AND isDeleted = 0 ORDER BY lastOpenedTimestamp DESC")
    fun getMaterialsFlow(studentId: String): Flow<List<StudyMaterialEntity>>

    @Query("SELECT * FROM study_materials WHERE studentId = :studentId AND isDeleted = 0 ORDER BY lastOpenedTimestamp DESC")
    suspend fun getAllMaterials(studentId: String): List<StudyMaterialEntity>

    @Query("SELECT * FROM study_materials WHERE id = :id AND isDeleted = 0 LIMIT 1")
    suspend fun getMaterialById(id: String): StudyMaterialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterial(material: StudyMaterialEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(materials: List<StudyMaterialEntity>)

    @Update
    suspend fun updateMaterial(material: StudyMaterialEntity)

    @Delete
    suspend fun deleteMaterial(material: StudyMaterialEntity)

    @Query("DELETE FROM study_materials WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE study_materials SET lastReadPage = :lastReadPage, lastOpenedTimestamp = :timestamp WHERE id = :id")
    suspend fun updateProgress(id: String, lastReadPage: Int, timestamp: Long)

    @Query("UPDATE study_materials SET bookmarks = :bookmarks WHERE id = :id")
    suspend fun updateBookmarks(id: String, bookmarks: String)

    @Query("UPDATE study_materials SET title = :title, subjectName = :subjectName, subjectColor = :subjectColor WHERE id = :id")
    suspend fun updateTitleAndSubject(id: String, title: String, subjectName: String, subjectColor: String)

    @Query("SELECT * FROM study_materials WHERE studentId = :studentId AND isDeleted = 0 AND (title LIKE '%' || :query || '%' OR subjectName LIKE '%' || :query || '%') ORDER BY lastOpenedTimestamp DESC")
    fun searchMaterials(studentId: String, query: String): Flow<List<StudyMaterialEntity>>
}
