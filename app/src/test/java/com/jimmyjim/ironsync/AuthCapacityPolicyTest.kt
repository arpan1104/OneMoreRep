package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.domain.AuthCapacityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthCapacityPolicyTest {

    @Test
    fun `enforces 30-user ceiling and recognizes trigger errors`() {
        assertEquals(30, AuthCapacityPolicy.MAX_REGISTERED_USERS)
        assertTrue(AuthCapacityPolicy.isCapacityReachedError("USER_LIMIT_REACHED: Maximum limit of 30 users reached"))
        assertTrue(AuthCapacityPolicy.mayTriggerServerUserCap("Database error saving new user"))
        assertFalse(AuthCapacityPolicy.mayTriggerServerUserCap("Invalid login credentials"))
    }

    @Test
    fun `maps server trigger failures to clear message only when full`() {
        assertEquals(
            AuthCapacityPolicy.USER_LIMIT_REACHED_MESSAGE,
            AuthCapacityPolicy.resolveUserFacingAuthError("Database error saving new user", isCapacityFull = true)
        )
        assertEquals(
            "Database error saving new user",
            AuthCapacityPolicy.resolveUserFacingAuthError("Database error saving new user", isCapacityFull = false)
        )
        assertEquals(
            AuthCapacityPolicy.USER_LIMIT_REACHED_MESSAGE,
            AuthCapacityPolicy.resolveUserFacingAuthError("USER_LIMIT_REACHED", isCapacityFull = false)
        )
    }

    @Test
    fun `extracts decoded error_description from query and fragment OAuth callbacks`() {
        val queryUri = "ironsync://login-callback?error=server_error&error_description=Database+error+saving+new+user"
        assertEquals("Database error saving new user", AuthCapacityPolicy.extractOAuthCallbackError(queryUri))

        val fragmentUri = "ironsync://login-callback#error=access_denied&error_description=USER_LIMIT_REACHED%3A%20Maximum%20limit%20of%2030%20users%20reached"
        assertEquals("USER_LIMIT_REACHED: Maximum limit of 30 users reached", AuthCapacityPolicy.extractOAuthCallbackError(fragmentUri))

        val successUri = "ironsync://login-callback#access_token=abc&refresh_token=def"
        assertNull(AuthCapacityPolicy.extractOAuthCallbackError(successUri))
    }
}
