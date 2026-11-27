package com.example.emergency_flashlight.cloud

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

object FirebaseProvider {

    val database: DatabaseReference =
        FirebaseDatabase
            .getInstance(
                "https://emergency-flashlight-6829d-default-rtdb.firebaseio.com"
            )
            .reference
}