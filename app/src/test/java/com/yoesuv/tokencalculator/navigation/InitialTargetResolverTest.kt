package com.yoesuv.tokencalculator.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InitialTargetResolverTest {

    private fun target(value: String?) = InitialTargetResolver.resolve(value)

    @Test
    fun `no intent data opens the calculator`() {
        val t = target(null)
        assertEquals(AppDestination.Calculator.route, t.route)
        assertNull(t.detailsModelId)
    }

    @Test
    fun `calculator path opens the calculator`() {
        val t = target("token-calculator://calculator")
        assertEquals(AppDestination.Calculator.route, t.route)
        assertNull(t.detailsModelId)
    }

    @Test
    fun `models add path opens add models`() {
        val t = target("token-calculator://models/add")
        assertEquals(AppDestination.AddModels.route, t.route)
        assertNull(t.detailsModelId)
    }

    @Test
    fun `model deep link opens the calculator with the details sheet`() {
        val t = target("token-calculator://models/model-a")
        assertEquals(AppDestination.Calculator.route, t.route)
        assertEquals("model-a", t.detailsModelId)
    }

    @Test
    fun `model deep link with a valid dotted id works`() {
        val t = target("token-calculator://models/provider.model_v2-x")
        assertEquals(AppDestination.Calculator.route, t.route)
        assertEquals("provider.model_v2-x", t.detailsModelId)
    }

    @Test
    fun `invalid model ids fall back to not found`() {
        assertTrue(target("token-calculator://models/-bad").route == AppDestination.NotFound.route)
        assertTrue(target("token-calculator://models/").route == AppDestination.NotFound.route)
        assertTrue(
            target("token-calculator://models/" + "a".repeat(101)).route ==
                AppDestination.NotFound.route,
        )
    }

    @Test
    fun `unknown paths fall back to not found`() {
        assertTrue(target("token-calculator://settings").route == AppDestination.NotFound.route)
        assertTrue(target("token-calculator://models/add/extra").route == AppDestination.NotFound.route)
    }

    @Test
    fun `percent escapes are resolved by the URI parser, not form decoding`() {
        // `uri.path` already percent-decodes, so an escaped dot reaches the id
        // validator as a literal dot and a valid id still resolves.
        val encodedDot = target("token-calculator://models/pro%2Evider.model")
        assertEquals("pro.vider.model", encodedDot.detailsModelId)
        // `%2B` decodes to a literal `+` (a form decoder would have made it a
        // space); the id pattern rejects `+` either way, so the link is not
        // found rather than silently resolving to a different model.
        assertEquals(AppDestination.NotFound.route, target("token-calculator://models/a%2Bb").route)
        assertEquals(AppDestination.NotFound.route, target("token-calculator://models/a+b").route)
    }

    @Test
    fun `malformed escape sequences land on not found instead of throwing`() {
        // URI rejects a bad escape pair outright...
        assertTrue(target("token-calculator://models/bad%zz").route == AppDestination.NotFound.route)
        // ...and an escape that parses but is not valid UTF-8 decodes to U+FFFD,
        // which the id pattern rejects — no crash at the entry point.
        assertEquals(
            AppDestination.NotFound.route,
            target("token-calculator://models/bad%FF").route,
        )
    }

    @Test
    fun `foreign schemes and malformed values fall back to not found`() {
        assertTrue(target("https://example.com/calculator").route == AppDestination.NotFound.route)
        assertTrue(target("not a uri").route == AppDestination.NotFound.route)
    }

    @Test
    fun `model id validation rules`() {
        assertTrue(AppDestination.isValidModelId("a"))
        assertTrue(AppDestination.isValidModelId("Model-1_x.y"))
        assertFalse(AppDestination.isValidModelId(null))
        assertFalse(AppDestination.isValidModelId(""))
        assertFalse(AppDestination.isValidModelId("-a"))
        assertFalse(AppDestination.isValidModelId("a b"))
    }
}
