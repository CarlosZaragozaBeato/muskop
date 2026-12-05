package com.muskop.session

data class StudyPathRequirement(
    val id: String,
    val label: String,
    val targetLocation: ConceptLocation,
    val preparationResourceIds: List<String>,
)

/** A direct study sequence from declared concepts, not an assessment or prerequisite graph. */
data class ResourceStudyPath(
    val target: SessionResource,
    val requirements: List<StudyPathRequirement>,
    val preparation: List<ResourceConnection>,
    val explanations: List<ResourceConnection>,
) {
    val withoutPreparation: List<StudyPathRequirement>
        get() = requirements.filter { it.preparationResourceIds.isEmpty() }
}

data class StudyPathRoutineSelection(
    val explanationResourceIds: Set<String> = emptySet(),
    val preparationResourceIds: Set<String> = emptySet(),
    val explanationMinutes: Int = 5,
    val preparationMinutes: Int = 5,
    val targetMinutes: Int = 10,
)

fun resourceStudyPath(target: SessionResource, library: List<SessionResource>): ResourceStudyPath {
    val concepts = target.musicalMetadata()?.concepts.orEmpty().filter { it.relation == "uses" }
    val ids = concepts.map { it.id }.toSet()
    val connections = resourceConnections(target, library).mapNotNull { connection ->
        val relevant = connection.concepts.filter { it.id in ids }
        if (relevant.isEmpty()) null else connection.copy(concepts = relevant)
    }
    val preparation = connections.filter { it.kind == ResourceConnectionKind.PREPARATION }
    return ResourceStudyPath(
        target = target,
        requirements = concepts.map { concept ->
            StudyPathRequirement(concept.id, concept.label, conceptLocation(target, listOf(concept)),
                preparation.filter { connection -> connection.concepts.any { it.id == concept.id } }.map { it.resource.id })
        },
        preparation = preparation,
        explanations = connections.filter { it.kind == ResourceConnectionKind.EXPLANATION },
    )
}

/** Creates an unsaved, fully editable routine input from explicit user choices. */
fun ResourceStudyPath.routineDraft(selection: StudyPathRoutineSelection): RoutineEditorInput {
    require(selection.explanationMinutes in 1..240)
    require(selection.preparationMinutes in 1..240)
    require(selection.targetMinutes in 1..240)
    val explanationsById = explanations.associateBy { it.resource.id }
    val preparationById = preparation.associateBy { it.resource.id }
    require(selection.explanationResourceIds.all(explanationsById::containsKey)) {
        "The routine draft contains an explanation outside this study path."
    }
    require(selection.preparationResourceIds.all(preparationById::containsKey)) {
        "The routine draft contains preparation outside this study path."
    }

    val blocks = buildList {
        explanations.filter { it.resource.id in selection.explanationResourceIds }.forEach { connection ->
            add(connection.toRoutineBlock("Understand", selection.explanationMinutes, "general"))
        }
        preparation.filter { it.resource.id in selection.preparationResourceIds }.forEach { connection ->
            add(connection.toRoutineBlock(
                prefix = "Prepare",
                minutes = selection.preparationMinutes,
                fallbackSkill = skillForConcepts(connection.concepts.map { it.id }),
            ))
        }
        add(RoutineBlockInput(
            id = null,
            name = "Apply · ${target.title}",
            minutes = selection.targetMinutes,
            bpm = target.tabSections().firstNotNullOfOrNull { it.bpm },
            resourceId = target.id,
            skill = if (target.musicalMetadata()?.role == "song") "repertorio"
                else skillForConcepts(requirements.map { it.id }),
            notes = requirements.takeIf { it.isNotEmpty() }
                ?.joinToString(prefix = "Apply: ", separator = ", ") { it.label },
        ))
    }
    return RoutineEditorInput(
        id = null,
        name = "${target.title} study path",
        description = "Review the selected preparation, durations and tempo before saving.",
        category = "Study path",
        blocks = blocks,
    )
}

private fun ResourceConnection.toRoutineBlock(
    prefix: String,
    minutes: Int,
    fallbackSkill: String,
) = RoutineBlockInput(
    id = null,
    name = "$prefix · ${resource.title}",
    minutes = minutes,
    bpm = resource.tabSections().firstNotNullOfOrNull { it.bpm },
    resourceId = resource.id,
    skill = fallbackSkill,
    notes = concepts.joinToString(prefix = "Focus: ", separator = ", ") { it.label }
        .takeIf { concepts.isNotEmpty() },
)

private fun skillForConcepts(conceptIds: List<String>): String = when {
    conceptIds.any { it.startsWith("arpeggio:") } -> "arpegios"
    conceptIds.any { it.startsWith("transition:") } -> "cambios-acordes"
    conceptIds.any { it.startsWith("pattern:") } -> "patrones"
    conceptIds.any { it.startsWith("technique:") } -> "tecnica"
    else -> "general"
}
