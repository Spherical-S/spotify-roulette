package com.mobiledev.spotifyroulette.activityPages

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.mobiledev.spotifyroulette.R

class GameInstructionsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_instructions)

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        }
    }
}