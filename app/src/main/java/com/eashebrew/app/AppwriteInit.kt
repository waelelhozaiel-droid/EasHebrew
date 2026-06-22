package com.eashebrew.app

import android.content.Context
import io.appwrite.Client

/**
 * Kotlin factory that builds the Appwrite [Client].
 * Exists solely to resolve the Java-side ambiguity of SDK-generated bridge methods
 * (Kotlin resolves its own overloads correctly).
 * Called from [AppwriteClient] via the [@JvmStatic] annotation.
 */
internal object AppwriteInit {

    @JvmStatic
    fun buildClient(
        context: Context,
        endpoint: String,
        project: String,
        key: String
    ): Client = Client(context)
        .setEndpoint(endpoint)
        .setProject(project)
        .setDevKey(key)
}
