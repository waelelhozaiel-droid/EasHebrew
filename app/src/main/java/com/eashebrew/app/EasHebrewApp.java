package com.eashebrew.app;

import android.app.Application;
import android.util.Log;

import kotlin.coroutines.EmptyCoroutineContext;
import kotlinx.coroutines.BuildersKt;

/**
 * كلاسة Application المُخصَّصة.
 *
 * <p>مسؤولياتها:</p>
 * <ol>
 *   <li>تهيئة {@link AppwriteClient} باستخدام applicationContext.</li>
 *   <li>إرسال Ping إلى Appwrite عند الإطلاق للتحقق من الاتصال —
 *       النتيجة تظهر في Logcat وعلى Appwrite Console.</li>
 * </ol>
 *
 * <p>مسجَّلة في AndroidManifest.xml بـ {@code android:name=".EasHebrewApp"}.</p>
 */
public class EasHebrewApp extends Application {

    private static final String TAG = "Appwrite";

    @Override
    public void onCreate() {
        super.onCreate();

        // 1. تهيئة الـ Client
        AppwriteClient.init(this);

        // 2. Ping في خلفية منفصلة (runBlocking يُشغَّل دائمًا خارج الـ Main Thread)
        new Thread(() -> {
            try {
                BuildersKt.runBlocking(
                        EmptyCoroutineContext.INSTANCE,
                        (scope, cont) -> AppwriteClient.getClient().ping(cont)
                );
                Log.d(TAG, "✓ Ping successful — connected to Appwrite");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.e(TAG, "✗ Ping interrupted: " + e.getMessage(), e);
            } catch (Exception e) {
                Log.e(TAG, "✗ Ping failed: " + e.getMessage(), e);
            }
        }, "appwrite-ping").start();
    }
}
