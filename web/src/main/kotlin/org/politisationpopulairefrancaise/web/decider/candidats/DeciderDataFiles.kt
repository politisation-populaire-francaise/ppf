package org.politisationpopulairefrancaise.web.decider.candidats

import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataException
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import java.nio.file.Files
import java.nio.file.Path

/*
 * Where the site finds the data of the candidates: the directory named by PPF_DECIDER_DATA_DIR on the server, else
 * the fictional set bundled with the site, marked [EXEMPLE]. The reading itself is common to the site and the
 * application ([DeciderData.parse], shared/core): only the files live here.
 */

private const val BUNDLED: String = "decider-exemple"

/** The fictional set bundled with the site, every person and fact marked [EXEMPLE]. */
fun DeciderData.Companion.bundled(): DeciderData {
    val loader = DeciderData::class.java.classLoader
    return parse { name -> loader.getResourceAsStream("$BUNDLED/$name")?.use { it.readBytes().toString(Charsets.UTF_8) } }
}

/**
 * The data of [directory]: `index.json`, `actes.json`, `mesures.json` (optional), and the files of the persons and
 * of the parties the index names. Refuses the whole directory when its index or its acts cannot be read
 * ([DeciderDataException]); a sheet that cannot be read is refused alone and listed in [DeciderData.refused]. A file
 * named outside the directory is never opened.
 */
fun DeciderData.Companion.load(directory: Path): DeciderData {
    val read = directoryReader(directory)
    return parse(read)
}

/** The data of the variable [DeciderData.DIRECTORY_VARIABLE] when it is set, the bundled example otherwise. */
fun DeciderData.Companion.fromEnvironment(env: (String) -> String? = System::getenv): DeciderData =
    directoryOf(env)?.let { load(it) } ?: bundled()

/** The directory named by [DeciderData.DIRECTORY_VARIABLE]; null when the variable is absent or blank. */
fun DeciderData.Companion.directoryOf(env: (String) -> String? = System::getenv): Path? =
    env(DIRECTORY_VARIABLE)?.trim()?.takeIf { it.isNotEmpty() }?.let { Path.of(it) }

/**
 * The package the application downloads (D-277, [DeciderDataPackage]): the files of [directory] that [data] (read
 * from it) accepted, nothing else: no refused sheet, no file the index does not name (`README.md`,
 * `actes-hors-format.json`), no file outside the directory. Null for the fictional set: the application keeps its own.
 */
fun DeciderData.Companion.packageOf(directory: Path, data: DeciderData): String? {
    if (data.isExample) return null
    val read = directoryReader(directory)
    val index = read(DeciderDataPackage.INDEX) ?: return null
    val refused = data.refused.map { it.file }.toSet()
    val files = DeciderDataPackage.namesOf(index).filter { it !in refused }.mapNotNull { name -> read(name)?.let { name to it } }
    return DeciderDataPackage.encode(files)
}

private fun directoryReader(directory: Path): (String) -> String? {
    val root = directory.toAbsolutePath().normalize()
    if (!Files.isDirectory(root)) throw DeciderDataException("${DeciderData.DIRECTORY_VARIABLE} : le dossier $root n’existe pas.")
    return { name ->
        val file = root.resolve(name).normalize()
        if (!file.startsWith(root) || !Files.isRegularFile(file)) null else Files.readString(file)
    }
}
