package org.politisationpopulairefrancaise.tools.content

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.scrutins.Candidacy
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyTags
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollTags
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.elections.scrutins.Scrutin
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinTags
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.signing.UnsignedEvent
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.name
import kotlin.io.path.readText

/** The signed file of the « Élections » rubric, bundled with the application. */
internal const val ELECTIONS_BUNDLE: String = "elections.json"

/** The types of content of the « Élections » rubric: the page of a ballot, the results of a past election, a candidacy, a published poll. */
internal val ELECTIONS_TYPES: Set<String> =
    setOf(ArticleType.SCRUTIN.tagValue, ArticleType.RESULTATS_ELECTION.tagValue, ArticleType.CANDIDATURE.tagValue, ArticleType.SONDAGE.tagValue)

/** True for a file of `content/decider/elections` that belongs to this block rather than to « Décider ». */
internal fun isElectionsDocument(document: Document): Boolean = document.metadata["type"] in ELECTIONS_TYPES

/**
 * The « Élections » block of the signer (`docs/integration/elections.md`, lot 2): the pages of the ballots (`type:
 * scrutin`), the results of the past elections (`type: resultats-election`), the candidacies (`type: candidature`) and
 * the published polls (`type: sondage`) written in `content/decider/elections`, beside the electoral calendar of
 * « Décider », become NIP-23 blocks written to `elections.json`. In a candidacy, `candidate: <slug>` names the sheet of
 * the person in « Voir » (a link); in a `poll-score` line the candidate is written like in a `score` line.
 *
 * As for « Décider », every front matter key other than the common ones becomes a `ppf-<key>` tag whose fields are
 * separated by `|`; a key the type does not know is refused. In a `score` line the candidate is written
 * `fiche:<slug>` when they have a sheet in « Voir » (the tool writes its address), or left empty and named in the
 * next field. The share of the valid votes is never written: the application computes it.
 *
 * Every block is read back as the application reads it, and the tool fails on a block the application would leave
 * out, on a candidate without a sheet in « Voir », on a calendar that does not exist, on a result whose polling
 * stations are not closed yet (code électoral, article L. 52-2), on two pages for the same ballot, and, for a page
 * that is not marked [EXEMPLE], on a source without its address or without the day it was read.
 */
internal fun signElections(content: Path, output: Path, keys: IdentityKeys, voirEvents: List<UnsignedEvent>, nowEpochSeconds: Long = System.currentTimeMillis() / 1000) {
    val decider = content.resolve("decider")
    val all = if (!decider.isDirectory()) emptyList() else Files.walk(decider).use { paths ->
        paths.filter { it.name.endsWith(".md") && !it.name.equals("README.md", ignoreCase = true) }.toList()
    }.sortedBy { decider.relativize(it).toString().replace('\\', '/') }
        .map { file -> parseDocument(decider.relativize(file).toString().replace('\\', '/'), file.readText()) }
    val documents = all.filter(::isElectionsDocument)
    val author = keys.publicKey
    check(documents.map { it.require("slug") }.distinct().size == documents.size) { "elections: the same slug is used twice" }
    // The elections of the personal calendar (DE-28), by their identifier: a page may name one, never copy its dates.
    val calendars = all.filter { it.metadata["type"] == ArticleType.ELECTION.tagValue }
        .mapNotNull { it.metadata["election"]?.substringBefore('|')?.trim() }.toSet()

    val events = documents.map { document -> electionsEvent(document, author).also { println("prepared elections/${document.name}") } }
    val articles = events.zip(documents).map { (event, document) -> Article.from(unchecked(event)) ?: error("${document.name}: not a readable article") }
    val voir = VoirCatalog.from(voirEvents.mapNotNull { Article.from(unchecked(it)) })

    articles.zip(documents).forEach { (article, document) ->
        val example = article.title.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)
        when (article.type) {
            ArticleType.SCRUTIN -> {
                val scrutin = Scrutin.from(article)
                    ?: error("${document.name}: the application would not read this page (check scrutin, elects, voters, voting-system, vote-status, the dates and the sources)")
                scrutin.calendarElection?.let { id -> check(id in calendars) { "${document.name}: unknown election of the calendar: $id" } }
                if (!example) {
                    check(article.origin == ContentOrigin.AI_ASSISTED || article.origin == ContentOrigin.HUMAN) { "${document.name}: unknown origin" }
                    check(scrutin.sources.all { it.url != null && it.date != null }) { "${document.name}: every source of a real page has its address and the day it was read" }
                }
                scrutin.warnings().forEach { println("elections: ${article.slug}: $it") }
            }
            ArticleType.RESULTATS_ELECTION -> {
                val results = ElectionResults.from(article)
                    ?: error("${document.name}: the application would not read these results (check scrutin, election, result-round, score, the counts and the source)")
                results.sheets.forEach { sheet -> checkNotNull(voir.person(sheet)) { "${document.name}: candidate without a sheet in Voir: ${sheet.identifier}" } }
                check(results.rounds.all { it.isClosed(nowEpochSeconds) }) { "${document.name}: a round whose polling stations are not closed yet (code électoral, article L. 52-2)" }
                // Fictional results say so everywhere: in the title, in the label of the election and in every name written by hand.
                check(example == results.isExample) { "${document.name}: the title and the label of the election disagree on the [EXEMPLE] mark" }
                if (example) {
                    results.rounds.flatMap { it.scores }.mapNotNull { it.name }.forEach { name ->
                        check(name.startsWith(VoirCatalog.EXAMPLE_MARKER)) { "${document.name}: a fictional name without the [EXEMPLE] mark: $name" }
                    }
                }
                results.warnings().forEach { println("elections: ${article.slug}: $it") }
            }
            ArticleType.CANDIDATURE -> {
                val candidacy = Candidacy.from(article)
                    ?: error("${document.name}: the application would not read this candidacy (check scrutin, election, candidate, candidacy-status, candidacy-declared with its day, its source and its https page, and the steps in order)")
                checkNotNull(voir.person(candidacy.candidate)) { "${document.name}: candidate without a sheet in Voir: ${candidacy.candidate.identifier}" }
                check(example == candidacy.isExample) { "${document.name}: the title and the label of the election disagree on the [EXEMPLE] mark" }
            }
            ArticleType.SONDAGE -> {
                val poll = PublishedPoll.from(article)
                    ?: error("${document.name}: the application would not read this poll (every mention is required: poll-institute, poll-sponsor, poll-fieldwork, poll-sample, poll-method, poll-margins, poll-notice in https, poll-published; then poll-hypothesis and poll-score)")
                poll.hypotheses.flatMap { it.scores }.mapNotNull { it.candidate }.distinct().forEach { sheet ->
                    checkNotNull(voir.person(sheet)) { "${document.name}: candidate without a sheet in Voir: ${sheet.identifier}" }
                }
                check(example == poll.isExample) { "${document.name}: the title and the name of the institute disagree on the [EXEMPLE] mark" }
            }
            else -> error("${document.name}: type ${article.type.tagValue} does not belong to the Élections rubric")
        }
    }
    val scrutins = articles.mapNotNull(Scrutin::from)
    check(scrutins.map { it.kind }.distinct().size == scrutins.size) { "elections: two pages for the same ballot" }
    // One candidacy per person and election: a second file would silently replace the first on the device.
    val candidacies = articles.mapNotNull(Candidacy::from)
    check(candidacies.map { it.election.id to it.candidate }.distinct().size == candidacies.size) { "elections: two candidacies of the same person to the same election" }
    val missing = ElectionKind.menuOrder - scrutins.map { it.kind }.toSet()
    if (missing.isNotEmpty()) println("elections: no page yet for ${missing.joinToString { it.id }}")

    val signer = LocalEventSigner(keys)
    Files.createDirectories(output)
    write(output.resolve(ELECTIONS_BUNDLE), events.map { signer.signChecked(it) })
    println(
        "elections: ${ScrutinCatalog.from(articles).all.size} ballot page(s), ${ElectionResultsCatalog.from(articles).all.size} result(s), " +
            "${CandidacyCatalog.from(articles).all.size} candidacy(ies), ${PollCatalog.from(articles).size} poll(s)",
    )
}

/** Keys of a front matter that are not turned into `ppf-` tags. */
private val ELECTIONS_COMMON_KEYS = setOf("slug", "title", "summary", "topics", "type", "origin", "published_at", "updated_at")

/** The keys each type accepts, so that a misspelled line is refused instead of being silently ignored by the application. */
private val ELECTIONS_KEYS: Map<ArticleType, Set<String>> = mapOf(
    ArticleType.SCRUTIN to setOf(
        ScrutinTags.KIND, ScrutinTags.ELECTS, ScrutinTags.VOTERS, ScrutinTags.VOTING_SYSTEM, ScrutinTags.TERM, ScrutinTags.LAST_VOTE,
        ScrutinTags.NEXT_VOTE, ScrutinTags.VOTE_STATUS, ScrutinTags.CALENDAR, ScrutinTags.OFFICIAL_LIST, VoirTags.SOURCE,
    ),
    ArticleType.RESULTATS_ELECTION to setOf(ScrutinTags.KIND, DeciderTags.ELECTION, ScrutinTags.RESULT_ROUND, ScrutinTags.SCORE, VoirTags.SOURCE),
    ArticleType.CANDIDATURE to setOf(
        ScrutinTags.KIND, DeciderTags.ELECTION, CANDIDATE_KEY, CandidacyTags.STATUS, CandidacyTags.DECLARED, CandidacyTags.OFFICIAL, CandidacyTags.WITHDRAWN, VoirTags.SOURCE,
    ),
    ArticleType.SONDAGE to setOf(
        ScrutinTags.KIND, DeciderTags.ELECTION, PollTags.INSTITUTE, PollTags.SPONSOR, PollTags.FIELDWORK, PollTags.SAMPLE, PollTags.METHOD, PollTags.MARGINS,
        PollTags.NOTICE, PollTags.PUBLISHED, PollTags.HYPOTHESIS, PollTags.SCORE, VoirTags.SOURCE,
    ),
)

private const val SHEET_PREFIX = "fiche:"

/** `candidate: <slug>` in a candidacy: not a `ppf-` tag but a link to the sheet of the person in « Voir ». */
private const val CANDIDATE_KEY = "ppf-candidate"

private fun electionsEvent(document: Document, author: PublicKey): UnsignedEvent {
    val type = ArticleType.fromTag(document.require("type")) ?: error("${document.name}: unknown type")
    val accepted = ELECTIONS_KEYS[type] ?: error("${document.name}: type ${type.tagValue} does not belong to the Élections rubric")
    val extra = document.entries.filter { (key, _) -> key !in ELECTIONS_COMMON_KEYS }.map { (key, value) ->
        val tag = "ppf-$key"
        require(tag in accepted) { "${document.name}: field not used by the type ${type.tagValue}: $key" }
        val fields = value.split('|').map { it.trim() }
        if (tag == CANDIDATE_KEY) {
            listOf(VoirTags.LINK, "${Article.KIND}:${author.hex}:${value.trim()}", "", DeciderTags.ROLE_CANDIDATE)
        } else if (tag == ScrutinTags.SCORE || tag == PollTags.SCORE) {
            require(fields.size == 4) { "${document.name}: $key is written \"round or hypothesis | fiche:<slug> or nothing | name or nothing | votes or percentage\"" }
            val sheet = fields[1]
            require(sheet.isEmpty() || sheet.startsWith(SHEET_PREFIX)) { "${document.name}: a candidate with a sheet is written fiche:<slug>" }
            val address = if (sheet.isEmpty()) "" else "${Article.KIND}:${author.hex}:${sheet.removePrefix(SHEET_PREFIX).trim()}"
            listOf(tag, fields[0], address, fields[2], fields[3])
        } else {
            listOf(tag) + fields
        }
    }
    return Article.build(
        author = author,
        slug = document.require("slug"),
        title = document.require("title"),
        summary = document.metadata["summary"],
        topics = document.topics(),
        type = type,
        origin = ContentOrigin.fromTag(document.require("origin")) ?: error("${document.name}: unknown origin"),
        publishedAt = document.require("published_at").dateToEpochSeconds(),
        updatedAt = document.require("updated_at").dateToEpochSeconds(),
        body = document.body,
        extraTags = extra,
    )
}

/** Reads an event back without its signature (the models do not check it). */
private fun unchecked(unsigned: UnsignedEvent): SignedEvent =
    SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128))
