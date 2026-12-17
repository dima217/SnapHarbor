package com.example.snapharbor

class NativeBridge {

    companion object {
        init {
            System.loadLibrary("snapharbor_native")
        }
    }

    external fun nativeVersion(): String
}