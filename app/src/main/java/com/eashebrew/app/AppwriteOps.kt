package com.eashebrew.app

import io.appwrite.ID
import io.appwrite.Permission
import io.appwrite.Query
import io.appwrite.Role
import io.appwrite.models.Document
import io.appwrite.models.DocumentList
import io.appwrite.models.User
import io.appwrite.services.Account
import io.appwrite.services.Databases
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Kotlin bridge — wraps all Appwrite SDK calls (Database + Account) so
 * Java code avoids bridge-method ambiguity errors.
 */
internal object AppwriteOps {

    private val scope = CoroutineScope(Dispatchers.IO)

    interface Cb<T> {
        fun onSuccess(result: T?)
        fun onFailure(message: String?)
    }

    // ── Database ──────────────────────────────────────────────────────

    @JvmStatic
    fun createDocument(
        databaseId: String, collectionId: String, documentId: String,
        data: Map<String, Any?>, cb: Cb<Document<Map<String, Any>>>?
    ) {
        scope.launch {
            try {
                val doc = AppwriteClient.getDatabases()
                    .createDocument(databaseId, collectionId, documentId, data)
                cb?.onSuccess(doc)
            } catch (e: Exception) { cb?.onFailure(e.message) }
        }
    }

    /**
     * Creates a document with read("any") permission — used for class_codes
     * so students (unauthenticated) can look up codes.
     */
    @JvmStatic
    fun createPublicDocument(
        databaseId: String, collectionId: String, documentId: String,
        data: Map<String, Any?>, cb: Cb<Document<Map<String, Any>>>?
    ) {
        scope.launch {
            try {
                val permissions = listOf(Permission.read(Role.any()))
                val doc = AppwriteClient.getDatabases()
                    .createDocument(databaseId, collectionId, documentId, data, permissions)
                cb?.onSuccess(doc)
            } catch (e: Exception) { cb?.onFailure(e.message) }
        }
    }

    @JvmStatic
    fun getDocument(
        databaseId: String, collectionId: String, documentId: String,
        cb: Cb<Document<Map<String, Any>>>
    ) {
        scope.launch {
            try {
                val doc = AppwriteClient.getDatabases()
                    .getDocument(databaseId, collectionId, documentId)
                cb.onSuccess(doc)
            } catch (e: Exception) { cb.onFailure(e.message) }
        }
    }

    @JvmStatic
    fun updateDocument(
        databaseId: String, collectionId: String, documentId: String,
        data: Map<String, Any?>, cb: Cb<Document<Map<String, Any>>>?
    ) {
        scope.launch {
            try {
                val doc = AppwriteClient.getDatabases()
                    .updateDocument(databaseId, collectionId, documentId, data)
                cb?.onSuccess(doc)
            } catch (e: Exception) { cb?.onFailure(e.message) }
        }
    }

    @JvmStatic
    fun listDocuments(
        databaseId: String, collectionId: String, queries: List<String>,
        cb: Cb<DocumentList<Map<String, Any>>>
    ) {
        scope.launch {
            try {
                val list = AppwriteClient.getDatabases()
                    .listDocuments(databaseId, collectionId, queries)
                cb.onSuccess(list)
            } catch (e: Exception) { cb.onFailure(e.message) }
        }
    }

    // ── Account / Auth ────────────────────────────────────────────────

    @JvmStatic
    fun createAccount(
        email: String, password: String, name: String,
        cb: Cb<User<Map<String, Any>>>
    ) {
        scope.launch {
            try {
                val user = AppwriteClient.getAccount()
                    .create(ID.unique(), email, password, name)
                cb.onSuccess(user)
            } catch (e: Exception) { cb.onFailure(e.message) }
        }
    }

    @JvmStatic
    fun createEmailSession(
        email: String, password: String,
        cb: Cb<Any>
    ) {
        scope.launch {
            try {
                val session = AppwriteClient.getAccount()
                    .createEmailPasswordSession(email, password)
                cb.onSuccess(session)
            } catch (e: Exception) { cb.onFailure(e.message) }
        }
    }

    @JvmStatic
    fun getAccount(cb: Cb<User<Map<String, Any>>>) {
        scope.launch {
            try {
                val user = AppwriteClient.getAccount().get()
                cb.onSuccess(user)
            } catch (e: Exception) { cb.onFailure(e.message) }
        }
    }

    @JvmStatic
    fun deleteSession(cb: Cb<Any>) {
        scope.launch {
            try {
                AppwriteClient.getAccount().deleteSession("current")
                cb.onSuccess(null)
            } catch (e: Exception) { cb.onFailure(e.message) }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────

    @JvmStatic fun uniqueId(): String = ID.unique()

    @JvmStatic fun queryEqual(attribute: String, value: String): String =
        Query.equal(attribute, value)

    @JvmStatic fun queryOrderDesc(attribute: String): String =
        Query.orderDesc(attribute)
}
