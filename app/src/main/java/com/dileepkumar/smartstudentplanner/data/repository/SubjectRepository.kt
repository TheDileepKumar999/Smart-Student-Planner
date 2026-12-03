package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.SubjectDao
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import kotlinx.coroutines.flow.Flow

class SubjectRepository(private val subjectDao: SubjectDao) {

    fun getSubjectsForStudent(studentId: String): Flow<List<SubjectEntity>> {
        return subjectDao.getSubjectsForStudent(studentId)
    }

    suspend fun getSubjectsList(studentId: String): List<SubjectEntity> {
        return subjectDao.getSubjectsListForStudent(studentId)
    }

    suspend fun getSubjectById(id: String): SubjectEntity? {
        return subjectDao.getSubjectById(id)
    }

    fun getSubjectByIdFlow(id: String): Flow<SubjectEntity?> {
        return subjectDao.getSubjectByIdFlow(id)
    }

    fun searchSubjects(studentId: String, query: String): Flow<List<SubjectEntity>> {
        return subjectDao.searchSubjects(studentId, query)
    }

    suspend fun saveSubject(subject: SubjectEntity) {
        subjectDao.insert(subject)
    }

    suspend fun updateSubject(subject: SubjectEntity) {
        subjectDao.update(subject)
    }

    suspend fun deleteSubject(id: String, studentId: String) {
        subjectDao.deleteById(id, studentId)
    }

    suspend fun getSubjectCount(studentId: String): Int {
        return subjectDao.getSubjectCount(studentId)
    }
}
