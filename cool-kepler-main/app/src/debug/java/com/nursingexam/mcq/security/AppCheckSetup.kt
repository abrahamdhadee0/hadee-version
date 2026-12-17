package com.nursingexam.mcq.security

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds use the debug provider. On first run it prints a debug token to Logcat
 * (tag DebugAppCheckProvider); add that token in Firebase Console > App Check > Apps > Manage debug tokens.
 */
object AppCheckSetup {
    fun install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}