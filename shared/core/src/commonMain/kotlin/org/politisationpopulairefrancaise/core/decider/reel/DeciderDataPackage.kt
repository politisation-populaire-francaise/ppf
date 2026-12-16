package org.politisationpopulairefrancaise.core.decider.reel

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/*
 * The data of the candidates as the server hands them to the application (D-277, `docs/FORMATS.md`, « Paquet des
 * fiches de Décider »): one JSON document, the same for everyone, read without account at
 * `GET /api/v1/decider/donnees`. It carries the files of the directory PPF_DECIDER_DATA_DIR that the site itself
 * accepted, under their names, so that the application reads them with exactly the rules of the site
 * ([DeciderData.parse]). The files about real persons never enter the repository: only the server holds them.
 */
object DeciderDataPackage {
    const val FORMAT: String = "ppf-decider-paquet/1"

    /** Where the server serves the package. */
    const val PATH: String = "/api/v1/decider/donnees"

    /** The files every package holds; `mesures.json` is optional, the sheets are those the index names. */
    const val INDEX: String = "index.json"
    const val ACTS: String = "actes.json"
    const val MEASURES: String = "mesures.json"

    private val JSON = Json { ignoreUnknownKeys = true }

    /**
     * The names of the files a package made from [indexText] may hold: the index, the acts, the measures, then the
     * sheets of the persons and of the parties the index names, in its order. A name that climbs out of the
     * directory (`..`), starts at its root or holds a backslash is left out: it is never read.
     */
    fun namesOf(indexText: String): List<String> {
        val index = runCatching { JSON.parseToJsonElement(indexText) }.getOrNull() as? JsonObject ?: return emptyList()
        val sheets = listOf("personnes", "partis").flatMap { key ->
            (index[key] as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { entry ->
                ((entry as? JsonObject)?.get("fichier") as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
            }
        }
        return (listOf(INDEX, ACTS, MEASURES) + sheets).filter(::isSafeName).distinct()
    }

    /** True for a relative name inside the directory: no `..` segment, no root, no backslash, no control character. */
    fun isSafeName(name: String): Boolean =
        name.isNotEmpty() && name.length <= 200 && !name.startsWith("/") && '\\' !in name && ':' !in name &&
            name.none { it.isISOControl() } && name.split('/').none { it.isEmpty() || it == "." || it == ".." } && name.endsWith(".json")

    /**
     * The package of [files] (name to text): each file that is a JSON document goes in under its name, the others
     * are left out. The order of [files] is kept, so that the same files always give the same bytes.
     */
    fun encode(files: List<Pair<String, String>>): String {
        val body = buildJsonObject {
            put("format", JsonPrimitive(FORMAT))
            put(
                "fichiers",
                buildJsonObject {
                    files.forEach { (name, text) ->
                        if (!isSafeName(name)) return@forEach
                        val element: JsonElement = runCatching { JSON.parseToJsonElement(text) }.getOrNull() ?: return@forEach
                        put(name, element)
                    }
                },
            )
        }
        return body.toString()
    }

    /** The files of a package, by name; null when [text] is not a package of this format. */
    fun files(text: String): Map<String, String>? {
        val root = runCatching { JSON.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
        if ((root["format"] as? JsonPrimitive)?.content != FORMAT) return null
        val files = root["fichiers"] as? JsonObject ?: return null
        return files.filterKeys(::isSafeName).mapValues { (_, element) -> element.toString() }
    }

    /**
     * The sheets of a package, read with the rules of the site, with the text of its acts (which the screens of the
     * application read with their own reader of `ppf-actes/1`); null when [text] is not a package, when its index or
     * its acts cannot be read, or when it holds the fictional set ([DeciderData.isExample]): the application then
     * keeps its own [EXEMPLE] sheets.
     */
    fun read(text: String): DeciderSheets? {
        val files = files(text) ?: return null
        val data = try {
            DeciderData.parse { name -> files[name] }
        } catch (refused: DeciderDataException) {
            return null
        }
        if (data.isExample) return null
        return DeciderSheets(data, files[ACTS] ?: return null)
    }

    /** Like [read], the sheets only. */
    fun decode(text: String): DeciderData? = read(text)?.data
}

/** The real sheets of a package and the text of its file of acts (`ppf-actes/1`). */
class DeciderSheets(val data: DeciderData, val actsText: String)
