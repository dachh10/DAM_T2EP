package com.example.dam_t2ep.data.local.seed

import com.example.dam_t2ep.util.DemoCredentials
import com.example.dam_t2ep.util.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The demo account is only useful if the credentials printed on the login screen
 * are the ones the seeder actually stored. These tests pin that link: a future
 * edit to either constant that breaks the match fails here instead of leaving a
 * login screen that advertises a password nobody can use.
 */
class DemoOperatorSeedTest {

    @Test
    fun `the seeded demo operator authenticates with the published password`() {
        val demo = SeedData.demoOperator

        assertEquals(DemoCredentials.USERNAME, demo.username)
        assertTrue(
            PasswordHasher.verify(
                DemoCredentials.PASSWORD,
                demo.salt,
                demo.passwordHash
            )
        )
    }

    @Test
    fun `a wrong password never authenticates the demo operator`() {
        val demo = SeedData.demoOperator

        assertFalse(
            PasswordHasher.verify(
                "clave-incorrecta",
                demo.salt,
                demo.passwordHash
            )
        )
    }
}
