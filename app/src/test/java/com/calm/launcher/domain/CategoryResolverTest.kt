package com.calm.launcher.domain

import com.calm.launcher.domain.usecase.CategoryResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryResolverTest {
    private val valid = setOf("SOCIAL", "TOOLS", "custom_1")

    @Test fun automaticUsesAutoCategory() = assertEquals(setOf("SOCIAL"), CategoryResolver.resolve("SOCIAL", null, valid))
    @Test fun automaticIntoDeletedCategoryIsEmpty() = assertEquals(emptySet<String>(), CategoryResolver.resolve("GAMES", null, valid))
    @Test fun overrideSupportsSeveralCategories() = assertEquals(setOf("TOOLS", "custom_1"), CategoryResolver.resolve("SOCIAL", setOf("TOOLS", "custom_1"), valid))
    @Test fun emptyOverrideMeansExcluded() = assertEquals(emptySet<String>(), CategoryResolver.resolve("SOCIAL", emptySet(), valid))
    @Test fun overrideDropsDeletedCategories() = assertEquals(setOf("TOOLS"), CategoryResolver.resolve("SOCIAL", setOf("TOOLS", "gone"), valid))
}
