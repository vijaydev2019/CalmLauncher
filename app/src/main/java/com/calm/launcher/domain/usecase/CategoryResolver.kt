package com.calm.launcher.domain.usecase

object CategoryResolver {
    /**
     * @param auto id chosen by [AppCategorizer]
     * @param override user's explicit choice: null = automatic, empty = none
     * @param validIds ids of categories that currently exist (not deleted)
     */
    fun resolve(auto: String, override: Set<String>?, validIds: Set<String>): Set<String> =
        if (override != null) override.filter { it in validIds }.toSet()
        else setOfNotNull(auto.takeIf { it in validIds })
}
