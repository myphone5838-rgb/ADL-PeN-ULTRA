package com.example.fpstool

import rikka.shizuku.Shizuku

fun sh(cmd: String): String {
    val m = Shizuku::class.java.getDeclaredMethod(
        "newProcess",
        Array<String>::class.java, Array<String>::class.java, String::class.java
    )
    m.isAccessible = true
    val p = m.invoke(null, arrayOf("sh", "-c", "$cmd 2>&1"), null, null) as Process
    return try {
        val out = p.inputStream.bufferedReader().use { it.readText().trim() }
        p.waitFor()
        out
    } finally {
        p.destroy()
    }
}
