package com.bageecha

import com.bageecha.feature.settings.domain.AppLanguage
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every app language has a full translation: the same strings and lists as English, with the same
 * placeholders, so no screen falls back to English or shows a broken "%1$d".
 */
class TranslationsTest {
    private val resources = File("src/commonMain/composeResources")
    private val placeholder = Regex("""%\d+\$[sd]""")

    @Test
    fun everyLanguageHasEveryString() {
        val english = read("values")
        AppLanguage.entries.filter { it != AppLanguage.English }.forEach { language ->
            val folder = "values-${language.tag}"
            assertTrue(File(resources, "$folder/strings.xml").exists(), "$folder/strings.xml is missing")
            val translated = read(folder)
            assertEquals(english.strings.keys, translated.strings.keys, "$folder strings")
            assertEquals(
                english.arrays.mapValues { it.value.size },
                translated.arrays.mapValues { it.value.size },
                "$folder lists",
            )
            english.strings.forEach { (name, text) ->
                val wanted = placeholder.findAll(text).map { it.value }.sorted().toList()
                val found = placeholder.findAll(translated.strings.getValue(name)).map { it.value }.sorted().toList()
                assertEquals(wanted, found, "$folder $name placeholders")
            }
        }
    }

    private class Strings(val strings: Map<String, String>, val arrays: Map<String, List<String>>)

    private fun read(folder: String): Strings {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(resources, "$folder/strings.xml"))
        val strings = document.getElementsByTagName("string").let { nodes ->
            (0 until nodes.length).associate { index ->
                val node = nodes.item(index)
                node.attributes.getNamedItem("name").nodeValue to node.textContent
            }
        }
        val arrays = document.getElementsByTagName("string-array").let { nodes ->
            (0 until nodes.length).associate { index ->
                val node = nodes.item(index)
                val items = node.childNodes.let { children ->
                    (0 until children.length).map { children.item(it) }.filter { it.nodeName == "item" }
                }
                node.attributes.getNamedItem("name").nodeValue to items.map { it.textContent }
            }
        }
        return Strings(strings, arrays)
    }
}
