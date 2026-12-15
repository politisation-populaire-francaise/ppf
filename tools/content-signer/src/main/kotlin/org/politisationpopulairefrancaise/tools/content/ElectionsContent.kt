package org.politisationpopulairefrancaise.tools.content

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.argent.AllowanceScale
import org.politisationpopulairefrancaise.core.elections.argent.AssetDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.CampaignAccounts
import org.politisationpopulairefrancaise.core.elections.argent.InterestsDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.MoneyCatalog
import org.politisationpopulairefrancaise.core.elections.argent.MoneyTags
import org.politisationpopulairefrancaise.core.elections.argent.ParliamentaryActivity
import org.politisationpopulairefrancaise.core.elections.argent.PartyMoney
import org.politisationpopulairefrancaise.core.elections.argent.PersonRegister
import org.politisationpopulairefrancaise.core.elections.justice.AccusationTags
import org.politisationpopulairefrancaise.core.elections.justice.JusticeCase
import org.politisationpopulairefrancaise.core.elections.justice.JusticeTags
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.elections.paroles.PositionChange
import org.politisationpopulairefrancaise.core.elections.paroles.PressMention
import org.politisationpopulairefrancaise.core.elections.paroles.PressMentionCatalog
import org.politisationpopulairefrancaise.core.elections.paroles.PressMentionTags
import org.politisationpopulairefrancaise.core.elections.paroles.PublicStatement
import org.politisationpopulairefrancaise.core.elections.paroles.StatementCatalog
import org.politisationpopulairefrancaise.core.elections.paroles.StatementTags
import org.politisationpopulairefrancaise.core.elections.scrutins.Candidacy
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyStatus
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyTags
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectoralRecord
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectoralRecordCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectoralRecordTags
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollTags
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.elections.scrutins.Scrutin
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinTags
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.signing.ContentAddress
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
    setOf(
        ArticleType.SCRUTIN.tagValue, ArticleType.RESULTATS_ELECTION.tagValue, ArticleType.CANDIDATURE.tagValue, ArticleType.SONDAGE.tagValue,
        ArticleType.DECLARATION.tagValue, ArticleType.CHANGEMENT_POSITION.tagValue, ArticleType.PARCOURS_ELECTORAL.tagValue,
        ArticleType.MENTION_PRESSE.tagValue, ArticleType.ACCUSATION_PUBLIQUE.tagValue,
    ) + MoneyCatalog.TYPES.map { it.tagValue }

/** True for a file of `content/decider/elections` that belongs to this block rather than to « Décider ». */
internal fun isElectionsDocument(document: Document): Boolean = document.metadata["type"] in ELECTIONS_TYPES

/**
 * The persons with a published candidacy of status « déclarée », by identifier of the election, read as the application
 * reads them: since D-264 (« tous les candidats déclarés publiquement jusqu'à la liste officielle »), such a candidacy
 * lets a candidate into the comparator of the election before the official list, without a request.
 */
internal fun declaredCandidacies(documents: List<Document>, author: PublicKey): Map<String, Set<ContentAddress>> =
    documents.filter { it.metadata["type"] == ArticleType.CANDIDATURE.tagValue }
        .mapNotNull { document -> Article.from(unchecked(electionsEvent(document, author)))?.let(Candidacy::from) }
        .filter { it.status == CandidacyStatus.DECLARED }
        .groupBy({ it.election.id }, { it.candidate })
        .mapValues { (_, candidates) -> candidates.toSet() }

/**
 * The « Élections » block of the signer (`docs/integration/elections.md`, lot 2): the pages of the ballots (`type:
 * scrutin`), the results of the past elections (`type: resultats-election`), the candidacies (`type: candidature`) and
 * the published polls (`type: sondage`) written in `content/decider/elections`, beside the electoral calendar of
 * « Décider », become NIP-23 blocks written to `elections.json`. In a candidacy, `candidate: <slug>` names the sheet of
 * the person in « Voir » (a link); in a `poll-score` line the candidate is written like in a `score` line.
 * The public statements (`type: declaration`) and the changes of position (`type: changement-position`) of the persons
 * are signed here too: `person: <slug>` names the sheet of the person, `earlier:` and `later:` name the two statements
 * of a change by their slugs. A change of position has no body: no comment is ever signed with it.
 * The electoral record of a candidate (`type: parcours-electoral`), the press mentions (`type: mention-presse`) and the
 * public accusations (`type: accusation-publique`) are signed here too. An accusation without its identified source is
 * refused; `case: <slug>` links it to the case of « Voir » that followed, which must exist.
 * The family « Argent et intérêts » (section 10.7) is signed here too: a scale (`bareme`), declarations of interests
 * and of assets, registers (déports, gifts, declared meetings, opinions on a move to the private sector), campaign
 * accounts, loans and flows with the party, activity at Parliament. A declaration of assets of a member of Parliament
 * or of a local elected official is refused (loi n° 2013-907, article 26 III), so is any field for a name, an address
 * or an account.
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
            ArticleType.DECLARATION -> {
                val statement = PublicStatement.from(article)
                    ?: error("${document.name}: the application would not read this statement (check person, statement-quote of ${PublicStatement.MAX_QUOTE_LENGTH} characters at most, statement-date, theme and a source with its address)")
                checkNotNull(voir.person(statement.person)) { "${document.name}: person without a sheet in Voir: ${statement.person.identifier}" }
                check(example == statement.isExample) { "${document.name}: the title and the quotation disagree on the [EXEMPLE] mark" }
                if (!example) check(statement.sources.all { it.url != null && it.date != null }) { "${document.name}: every source of a real statement has its address and the day it was read" }
            }
            ArticleType.PARCOURS_ELECTORAL -> {
                val record = ElectoralRecord.from(article)
                    ?: error("${document.name}: the application would not read this electoral record (check candidate, each result line: ballot, day as AAAA, AAAA-MM or AAAA-MM-JJ, round, votes, share, outcome, https source)")
                checkNotNull(voir.person(record.candidate)) { "${document.name}: candidate without a sheet in Voir: ${record.candidate.identifier}" }
            }
            ArticleType.MENTION_PRESSE -> {
                val mention = PressMention.from(article)
                    ?: error("${document.name}: the application would not read this press mention (check person, press-criterion, press-article: medium, day, exact title, https page, and press-quote of ${PressMention.MAX_QUOTE_LENGTH} characters at most)")
                checkNotNull(voir.person(mention.person)) { "${document.name}: person without a sheet in Voir: ${mention.person.identifier}" }
                check(example == mention.isExample) { "${document.name}: the title and the medium disagree on the [EXEMPLE] mark" }
            }
            ArticleType.ACCUSATION_PUBLIQUE -> {
                val accusation = PublicAccusation.from(article)
                    ?: error("${document.name}: the application would not read this accusation (an identified source is required: accusation-source with medium, day, exact title and https page; check also person, justice-domain, accusation-nature, accusation-date, accusation-accuser, and the answer and the follow-up)")
                checkNotNull(voir.person(accusation.person)) { "${document.name}: person without a sheet in Voir: ${accusation.person.identifier}" }
                check(example == accusation.isExample) { "${document.name}: the title and the medium disagree on the [EXEMPLE] mark" }
                accusation.case?.let { case ->
                    check(voir.facts.any { it.address == case && JusticeCase.of(it) != null }) { "${document.name}: the linked case is not a case of Voir: ${case.identifier}" }
                }
            }
            in MoneyCatalog.TYPES -> {
                val person = when (article.type) {
                    ArticleType.BAREME -> {
                        AllowanceScale.from(article) ?: error("${document.name}: the application would not read this scale (check allowance-mandate and each allowance-item: kind, label, gross or net, period mois or an, https page, date)")
                        null
                    }
                    ArticleType.DECLARATION_INTERETS -> (InterestsDeclaration.from(article) ?: error("${document.name}: the application would not read this declaration of interests (check person, declarant-quality, hatvp-declaration, the lines, and that no field names a person, an address or an account)")).person
                    ArticleType.PATRIMOINE -> (AssetDeclaration.from(article) ?: error("${document.name}: the application would not read this declaration of assets: only ministers, former ministers and presidential candidates, on a page of the HATVP, with totals by category (loi n° 2013-907, article 26 III)")).person
                    ArticleType.COMPTES_CAMPAGNE -> (CampaignAccounts.from(article) ?: error("${document.name}: the application would not read these campaign accounts (check person, election, campaign-decision and the amounts)")).person
                    ArticleType.PRET_FLUX_PARTI -> (PartyMoney.from(article) ?: error("${document.name}: the application would not read these loans and flows (check person, each loan and party-flow line)")).person
                    ArticleType.ACTIVITE_PARLEMENTAIRE -> (ParliamentaryActivity.from(article) ?: error("${document.name}: the application would not read this activity (check person, activity-assembly, activity-period and each activity-count, once per kind)")).person
                    else -> (PersonRegister.from(article) ?: error("${document.name}: the application would not read this register (check person, register-read with its https page, and each line)")).person
                }
                person?.let { checkNotNull(voir.person(it)) { "${document.name}: person without a sheet in Voir: ${it.identifier}" } }
            }
            ArticleType.CHANGEMENT_POSITION -> {
                val change = PositionChange.from(article)
                    ?: error("${document.name}: the application would not read this change of position (check person, change-subject, theme, earlier and later)")
                checkNotNull(voir.person(change.person)) { "${document.name}: person without a sheet in Voir: ${change.person.identifier}" }
                // Two quotations side by side and nothing else: a comment would be a verdict.
                check(document.body.isBlank()) { "${document.name}: a change of position has no body (no comment, no verdict)" }
            }
            else -> error("${document.name}: type ${article.type.tagValue} does not belong to the Élections rubric")
        }
    }
    // Every case of Voir is shown in a section of the tab « Affaires judiciaires »: one without a domain lands in « Autres infractions ».
    voir.facts.mapNotNull { fact -> JusticeCase.of(fact)?.takeIf { it.domain == null }?.let { fact } }.forEach { fact ->
        println("elections: ${fact.article.slug}: case without ${JusticeTags.DOMAIN}: counted under « Autres infractions » until it is classified")
    }
    // Every change of position shows its two statements: both exist, are of the person it names, the earlier first.
    val statements = StatementCatalog.from(articles)
    articles.mapNotNull(PositionChange::from).forEach { change ->
        check(statements.changes.any { it.change.address == change.address }) {
            "${change.article?.slug}: its two statements must exist, be of the same person and be said on different days, the earlier first"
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
            "${CandidacyCatalog.from(articles).all.size} candidacy(ies), ${PollCatalog.from(articles).size} poll(s), " +
            "${statements.statements.size} statement(s), ${statements.changes.size} change(s) of position, " +
            "${ElectoralRecordCatalog.from(articles).all.size} electoral record(s), ${PressMentionCatalog.from(articles).all.size} press mention(s), " +
            "${PublicAccusationCatalog.from(articles).all.size} public accusation(s), " +
            "${MoneyCatalog.from(articles).let { it.scales.size + it.interests.size + it.assets.size + it.registers.size + it.campaigns.size + it.partyMoney.size + it.activities.size }} content(s) of « Argent et intérêts »",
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
        ScrutinTags.KIND, DeciderTags.ELECTION, CANDIDATE_KEY, CandidacyTags.STATUS, CandidacyTags.DECLARED, CandidacyTags.KNOWN_SINCE, CandidacyTags.OFFICIAL,
        CandidacyTags.WITHDRAWN, CandidacyTags.LABEL, CandidacyTags.QUOTE, CandidacyTags.CONFIRMED, CandidacyTags.CAMPAIGN_SITE, VoirTags.SOURCE,
    ),
    ArticleType.SONDAGE to setOf(
        ScrutinTags.KIND, DeciderTags.ELECTION, PollTags.INSTITUTE, PollTags.SPONSOR, PollTags.FIELDWORK, PollTags.SAMPLE, PollTags.METHOD, PollTags.MARGINS,
        PollTags.NOTICE, PollTags.PUBLISHED, PollTags.HYPOTHESIS, PollTags.SCORE, PollTags.MEASURE, PollTags.NONRESPONSE, VoirTags.SOURCE,
    ),
    ArticleType.DECLARATION to setOf(PERSON_KEY, StatementTags.QUOTE, StatementTags.SAID, StatementTags.CONTEXT, DeciderTags.THEME, VoirTags.SOURCE),
    ArticleType.CHANGEMENT_POSITION to setOf(PERSON_KEY, StatementTags.SUBJECT, DeciderTags.THEME, EARLIER_KEY, LATER_KEY),
    ArticleType.PARCOURS_ELECTORAL to setOf(CANDIDATE_KEY, ElectoralRecordTags.RESULT, ElectoralRecordTags.NONE, VoirTags.SOURCE),
    ArticleType.MENTION_PRESSE to setOf(PERSON_KEY, PressMentionTags.CRITERION, PressMentionTags.ARTICLE, PressMentionTags.QUOTE, PressMentionTags.AUTHOR),
    ArticleType.BAREME to setOf(MoneyTags.MANDATE, MoneyTags.ALLOWANCE),
    ArticleType.DECLARATION_INTERETS to setOf(
        PERSON_KEY, MoneyTags.QUALITY, MoneyTags.HATVP_DECLARATION, MoneyTags.INCOME, MoneyTags.DIRECTORSHIP, MoneyTags.HOLDING, MoneyTags.DECLARED_NONE,
    ),
    ArticleType.PATRIMOINE to setOf(PERSON_KEY, MoneyTags.QUALITY, MoneyTags.HATVP_DECLARATION, MoneyTags.ASSET_TOTAL),
    ArticleType.DEPORT to setOf(PERSON_KEY, MoneyTags.REGISTER_READ, MoneyTags.DEPORT),
    ArticleType.DON_AVANTAGE to setOf(PERSON_KEY, MoneyTags.REGISTER_READ, MoneyTags.GIFT),
    ArticleType.REUNION_DECLAREE to setOf(PERSON_KEY, MoneyTags.REGISTER_READ, MoneyTags.MEETING),
    ArticleType.AVIS_RECONVERSION to setOf(PERSON_KEY, MoneyTags.REGISTER_READ, MoneyTags.RECONVERSION),
    ArticleType.COMPTES_CAMPAGNE to setOf(
        PERSON_KEY, DeciderTags.ELECTION, MoneyTags.CAMPAIGN_DECISION, MoneyTags.CAMPAIGN_EXPENSES, MoneyTags.CAMPAIGN_REFUND, MoneyTags.CAMPAIGN_CEILING,
    ),
    ArticleType.PRET_FLUX_PARTI to setOf(PERSON_KEY, MoneyTags.LOAN, MoneyTags.PARTY_FLOW),
    ArticleType.ACTIVITE_PARLEMENTAIRE to setOf(PERSON_KEY, MoneyTags.ACTIVITY_ASSEMBLY, MoneyTags.ACTIVITY_PERIOD, MoneyTags.ACTIVITY_COUNT, VoirTags.SOURCE),
    ArticleType.ACCUSATION_PUBLIQUE to setOf(
        PERSON_KEY, JusticeTags.DOMAIN, AccusationTags.NATURE, AccusationTags.DATE, AccusationTags.ACCUSER, AccusationTags.ACCUSER_COUNT, AccusationTags.SOURCE,
        AccusationTags.QUOTE, AccusationTags.RESPONSE, AccusationTags.OUTCOME, CASE_KEY,
    ),
)

private const val SHEET_PREFIX = "fiche:"

/** `candidate: <slug>` in a candidacy: not a `ppf-` tag but a link to the sheet of the person in « Voir ». */
private const val CANDIDATE_KEY = "ppf-candidate"
private const val PERSON_KEY = "ppf-person"
private const val EARLIER_KEY = "ppf-earlier"
private const val LATER_KEY = "ppf-later"
private const val CASE_KEY = "ppf-case"

/** The front matter keys that name another content by its slug: each becomes a link (`a` tag) with its role. */
private val ELECTIONS_LINK_KEYS: Map<String, String> = mapOf(
    CANDIDATE_KEY to DeciderTags.ROLE_CANDIDATE,
    PERSON_KEY to VoirTags.ROLE_PERSON,
    EARLIER_KEY to StatementTags.ROLE_EARLIER,
    LATER_KEY to StatementTags.ROLE_LATER,
    CASE_KEY to AccusationTags.ROLE_CASE,
)

private fun electionsEvent(document: Document, author: PublicKey): UnsignedEvent {
    val type = ArticleType.fromTag(document.require("type")) ?: error("${document.name}: unknown type")
    val accepted = ELECTIONS_KEYS[type] ?: error("${document.name}: type ${type.tagValue} does not belong to the Élections rubric")
    val extra = document.entries.filter { (key, _) -> key !in ELECTIONS_COMMON_KEYS }.map { (key, value) ->
        val tag = "ppf-$key"
        require(tag in accepted) { "${document.name}: field not used by the type ${type.tagValue}: $key" }
        val fields = value.split('|').map { it.trim() }
        val linkRole = ELECTIONS_LINK_KEYS[tag]
        if (linkRole != null) {
            listOf(VoirTags.LINK, "${Article.KIND}:${author.hex}:${value.trim()}", "", linkRole)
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
