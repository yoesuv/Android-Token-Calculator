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
