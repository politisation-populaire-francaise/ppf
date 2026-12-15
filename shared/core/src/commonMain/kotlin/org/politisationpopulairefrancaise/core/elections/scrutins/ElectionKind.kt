package org.politisationpopulairefrancaise.core.elections.scrutins

/**
 * The elections a French citizen votes in, in the order of the menu of the « Élections » rubric
 * (`docs/integration/elections.md`, sections 2 and 7): from the most important to the least, the order asked by
 * the owner on 12 November 2026. The order of the entries IS the order of the menu: never sort them otherwise.
 *
 * [id] is the stable identifier shared with the menu, the internal navigation (`ElectionsDestination.Scrutin(id)`)
 * and the site (`/elections/<id>`): never rename one. The senatorial elections have no entry (indirect suffrage:
 * the citizen does not vote); the page of the referendums carries a short note about the Senate.
 */
enum class ElectionKind(val id: String) {
    PRESIDENTIELLE("presidentielle"),
    LEGISLATIVES("legislatives"),
    EUROPEENNES("europeennes"),
    REGIONALES("regionales"),
    DEPARTEMENTALES("departementales"),
    MUNICIPALES("municipales"),

    /** The territorial assemblies overseas and the councillors of the French abroad. */
    OUTRE_MER_ETRANGER("outre-mer-etranger"),
    REFERENDUMS("referendums"),
    ;

    companion object {
        /** The kinds in the order of the menu. */
        val menuOrder: List<ElectionKind> get() = entries

        /** The identifiers in the order of the menu, for the lots that know the ballots by these strings only. */
        val ids: List<String> get() = entries.map { it.id }

        fun fromId(id: String?): ElectionKind? = id?.trim()?.let { value -> entries.firstOrNull { it.id == value } }
    }
}
