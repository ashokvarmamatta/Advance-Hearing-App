package com.thivyanstudios.hark.di

import android.app.Application
import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * Koin resolves at runtime, so this test stands in for Hilt's compile-time graph check
 * (roles/4-architect/10: a Koin project without it BLOCKS). It fails if any constructor-injected
 * class asks for a type no module provides.
 */
@OptIn(KoinExperimentalAPI::class)
class KoinModulesTest {
    @Test
    fun `every definition can be built`() {
        module { includes(appModules) }.verify(
            extraTypes = listOf(Context::class, Application::class) // supplied by androidContext()
        )
    }
}
