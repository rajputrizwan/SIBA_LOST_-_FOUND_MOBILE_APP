package edu.sibau.lostandfound.data.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

object FirebaseService {
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        runCatching {
            FirebaseApp.initializeApp(context.applicationContext)
        }
    }

    fun isConfigured(): Boolean {
        val context = appContext ?: return false
        return runCatching {
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
    }

    fun unavailableMessage(): String {
        return "Firebase is not configured yet. Add your real app/google-services.json file, then rebuild the project."
    }

    val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    val storage: FirebaseStorage
        get() {
            val bucket = FirebaseApp.getInstance().options.storageBucket
            return if (bucket.isNullOrBlank()) {
                FirebaseStorage.getInstance()
            } else {
                FirebaseStorage.getInstance("gs://$bucket")
            }
        }
}
