package edu.sibau.lostandfound.data.repository

import edu.sibau.lostandfound.data.firebase.FirebaseService
import edu.sibau.lostandfound.data.model.ReportModel
import edu.sibau.lostandfound.utils.Constants
import edu.sibau.lostandfound.utils.Resource
import kotlinx.coroutines.tasks.await

class ReportRepository {
    suspend fun reportItem(
        itemId: String,
        reportedByUserId: String,
        reason: String
    ): Resource<ReportModel> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (itemId.isBlank()) return Resource.Error("Item id is missing")
        if (reportedByUserId.isBlank()) return Resource.Error("You must be logged in to report an item")
        if (reason.isBlank()) return Resource.Error("Please enter a report reason")

        return try {
            val document = FirebaseService.firestore.collection(Constants.REPORTS_COLLECTION).document()
            val report = ReportModel(
                reportId = document.id,
                itemId = itemId,
                reportedByUserId = reportedByUserId,
                reason = reason.trim()
            )
            document.set(report).await()
            Resource.Success(report)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not submit report")
        }
    }

    suspend fun getReports(): Resource<List<ReportModel>> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())

        return try {
            val snapshot = FirebaseService.firestore
                .collection(Constants.REPORTS_COLLECTION)
                .get()
                .await()
            val reports = snapshot.documents.mapNotNull { document ->
                document.toObject(ReportModel::class.java)?.let { report ->
                    if (report.reportId.isBlank()) report.copy(reportId = document.id) else report
                }
            }.sortedByDescending { it.createdAt }
            Resource.Success(reports)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not load reports")
        }
    }

    suspend fun deleteReport(reportId: String): Resource<Unit> {
        if (!FirebaseService.isConfigured()) return Resource.Error(FirebaseService.unavailableMessage())
        if (reportId.isBlank()) return Resource.Error("Report id is missing")

        return try {
            FirebaseService.firestore
                .collection(Constants.REPORTS_COLLECTION)
                .document(reportId)
                .delete()
                .await()
            Resource.Success(Unit)
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Could not delete report")
        }
    }
}
