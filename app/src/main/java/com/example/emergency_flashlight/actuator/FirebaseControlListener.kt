package com.example.emergency_flashlight.actuator

import android.util.Log
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.example.emergency_flashlight.cloud.FirebaseProvider

class FirebaseControlListener(
    private val onLedStatusChanged: (Boolean) -> Unit
) {

    private val databaseReference =
        FirebaseProvider
            .database
            .child("control")
            .child("led_status")

    private val listener =
        object : ValueEventListener {

            override fun onDataChange(snapshot: DataSnapshot) {

                // Читаємо true / false з Firebase.
                val status =
                    snapshot.getValue(Boolean::class.java)
                        ?: false

                // Передаємо новий стан назад у MainActivity.
                onLedStatusChanged(status)

                Log.d(
                    "FIREBASE_CONTROL",
                    "Remote LED status: $status"
                )
            }

            override fun onCancelled(error: DatabaseError) {

                Log.e(
                    "FIREBASE_CONTROL",
                    "Listener error: ${error.message}"
                )
            }
        }


    fun startListening() {

        databaseReference.addValueEventListener(
            listener
        )
    }

    fun stopListening() {

        databaseReference.removeEventListener(
            listener
        )
    }
}