buildscript {
    dependencies {
        val agpVersion by extra("8.4.0")
        classpath("com.android.tools.build:gradle:$agpVersion")
    }
}

plugins {
    id("com.android.application") version "8.4.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    id("org.jetbrains.kotlin.jvm") version "1.9.24" apply false
}