package com.nursingexam.mcq

import android.app.Application
import com.google.firebase.FirebaseApp
import com.nursingexam.mcq.security.AppCheckSetup

class NursingApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        // Play Integrity (release) / debug provider (debug): the paywall server refuses calls without it.
        AppCheckSetup.install()
    }
}