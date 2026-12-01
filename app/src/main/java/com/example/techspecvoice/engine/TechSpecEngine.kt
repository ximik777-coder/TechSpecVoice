package com.example.techspecvoice.engine

object TechSpecEngine {

    fun generate(rawInput: String): GeneratedSpec {
        val normalized = normalize(rawInput)
        val category = detectCategory(normalized)
        val title = buildTitle(rawInput, category)
        val text = render(title, category, normalized)
        return GeneratedSpec(
            title = title,
            categoryId = category.id,
            categoryName = category.displayName,
            recognizedInput = rawInput.trim(),
            text = text
        )
    }

    fun normalize(text: String): String {
        val lowered = text.lowercase().replace('ё', 'е')
        return lowered.map { ch ->
            if (ch.isLetterOrDigit() || ch == '-' || ch.isWhitespace()) ch else ' '
        }.joinToString("").replace(Regex("\\s+"), " ").trim()
    }

    private fun detectCategory(normalized: String): CategorySpec {
        var best: CategorySpec = CategoryDictionary.universal
        var bestScore = 0
        for (category in CategoryDictionary.categories) {
            var score = 0
            for (keyword in category.keywords) {
                if (normalized.contains(keyword)) score += keyword.length
            }
            if (score > bestScore) {
                bestScore = score
                best = category
            }
        }
        return best
    }

    private fun buildTitle(rawInput: String, category: CategorySpec): String {
        val cleaned = rawInput.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return "Техническое задание: ${category.displayName}"
        val stopWords = setOf(
            "надо", "нужно", "создать", "сделать", "разработать", "подбери", "подобрать",
            "языки", "модули", "хочу", "написать", "спроектировать", "запланировать",
            "и", "в", "на", "с", "для", "под", "какой", "какие", "пожалуйста"
        )
        val words = cleaned.split(" ")
            .map { it.trim(' ', ',', '.', '!', '?', ';', ':', '"', '\'') }
            .filter { it.length > 2 && it.lowercase() !in stopWords }
        val core = words.take(5).joinToString(" ")
        return if (core.isBlank()) {
            "Техническое задание: ${category.displayName}"
        } else {
            core.replaceFirstChar { it.uppercase() }
        }
    }

    private fun render(title: String, category: CategorySpec, normalized: String): String {
        val sb = StringBuilder()
        val isUniversal = category.id == CategoryDictionary.universal.id
        sb.append("ТЕХНИЧЕСКОЕ ЗАДАНИЕ\n")
        sb.append("===================\n\n")
        sb.append("1. НАЗВАНИЕ ПРОЕКТА\n")
        sb.append(title).append("\n\n")
        sb.append("2. СУТЬ ПРОЕКТА\n")
        sb.append("Определённая категория: ").append(category.displayName).append("\n")
        sb.append(category.essence).append("\n")
        if (isUniversal) {
            sb.append("\nВНИМАНИЕ: категория из описания не распознана, применён универсальный шаблон. ")
            sb.append("Приведённые ниже решения — ДОПУЩЕНИЯ и подлежат уточнению.\n")
        } else {
            sb.append("Ключевые слова, по которым определена категория: ")
            sb.append(category.keywords.joinToString(", ")).append("\n")
        }
        if (normalized.isNotEmpty()) {
            sb.append("Исходное описание (нормализованное): ").append(normalized).append("\n")
        }
        sb.append("\n3. СТЕК ЯЗЫКОВ И ОБОСНОВАНИЕ\n")
        category.languages.forEachIndexed { index, language ->
            sb.append("${index + 1}. ${language.name} — ${language.reason}\n")
        }
        sb.append("\n4. СПИСОК МОДУЛЕЙ\n")
        category.modules.forEachIndexed { index, module ->
            sb.append("${index + 1}. ").append(module).append("\n")
        }
        sb.append("\n5. ФУНКЦИОНАЛЬНЫЕ ТРЕБОВАНИЯ\n")
        category.requirements.forEachIndexed { index, requirement ->
            sb.append("${index + 1}. ").append(requirement).append("\n")
        }
        sb.append("\n6. РИСКИ И СПОСОБЫ ИХ СНИЖЕНИЯ\n")
        category.risks.forEachIndexed { index, risk ->
            sb.append("${index + 1}. Риск: ").append(risk.risk).append("\n")
            sb.append("   Снижение: ").append(risk.mitigation).append("\n")
        }
        sb.append("\nДокумент сгенерирован локально офлайн-движком TechSpecEngine.\n")
        return sb.toString()
    }
}

data class GeneratedSpec(
    val title: String,
    val categoryId: String,
    val categoryName: String,
    val recognizedInput: String,
    val text: String
)
