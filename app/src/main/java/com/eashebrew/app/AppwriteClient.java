package com.eashebrew.app;

import android.content.Context;

import androidx.annotation.NonNull;

import io.appwrite.Client;
import io.appwrite.services.Account;
import io.appwrite.services.Databases;

/**
 * Singleton يحتضن كائن {@link Client} المُهيَّأ لمشروع Appwrite.
 *
 * <p>استخدام:</p>
 * <pre>
 *   // في Application.onCreate():
 *   AppwriteClient.init(this);
 *
 *   // في أي مكان آخر:
 *   Account account = AppwriteClient.getAccount();
 * </pre>
 */
public final class AppwriteClient {

    private static final String ENDPOINT   = "https://fra.cloud.appwrite.io/v1";
    private static final String PROJECT_ID = "690734a20027ecaee086";
    private static final String API_KEY    =
            "standard_6e4e94b4cb3488035429f00567138933fe1bde7644dfa236c6231091561a0e68" +
            "74659753cd6f6c75ec302a9a36d24f0cf0579f0d043b117fb2cdadb0fb10e53457e56d001" +
            "6ca01063fa1ec6894f4d61385a0042c8d51ebf4ad813b4d8fd49ddd446334a611ba3e0f10" +
            "f6fc5f7fb62ee454d6277020968bb850a2d7b763d605b2";

    private static Client client;

    /** لا يُنشأ كائن من هذه الكلاسة — singleton بالكامل */
    private AppwriteClient() {}

    /**
     * تهيئة الـ Client بـ context التطبيق.
     * يجب استدعاؤه مرة واحدة فقط من {@link EasHebrewApp#onCreate()}.
     */
    public static void init(@NonNull Context context) {
        client = AppwriteInit.buildClient(
                context.getApplicationContext(),
                ENDPOINT,
                PROJECT_ID,
                API_KEY
        );
    }

    /** يعيد كائن {@link Client} المُهيَّأ */
    @NonNull
    public static Client getClient() {
        if (client == null) {
            throw new IllegalStateException("AppwriteClient.init() لم يُستدعَ بعد");
        }
        return client;
    }

    /** يعيد كائن {@link Account} جاهز للاستخدام */
    @NonNull
    public static Account getAccount() {
        return new Account(getClient());
    }

    /** يعيد كائن {@link Databases} جاهز للاستخدام */
    @NonNull
    public static Databases getDatabases() {
        return new Databases(getClient());
    }
}
