package com.example.snapharbor.activities

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class SmbFoldersActivity : Activity() {

    private lateinit var output: TextView

    private var currentPath = "/"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        output = TextView(this).apply {
            textSize = 16f
            setPadding(32, 48, 32, 32)
        }

        setContentView(output)

        //loadFolder(currentPath)
    }
}