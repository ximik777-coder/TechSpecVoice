package com.example.techspecvoice.engine

data class LanguageChoice(
    val name: String,
    val reason: String
)

data class RiskItem(
    val risk: String,
    val mitigation: String
)

data class CategorySpec(
    val id: String,
    val displayName: String,
    val keywords: List<String>,
    val essence: String,
    val languages: List<LanguageChoice>,
    val modules: List<String>,
    val requirements: List<String>,
    val risks: List<RiskItem>
)
