package com.example.timerboxing

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

private val defaultStrings by lazy {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/res/values/strings.xml"))
    val entries = document.getElementsByTagName("string")
    (0 until entries.length).associate { index ->
        val entry = entries.item(index) as Element
        val id = R.string::class.java.getField(entry.getAttribute("name")).getInt(null)
        id to entry.textContent.replace("\\'", "'").replace("\\\"", "\"")
    }
}

internal val testStrings = AppStrings { id, args ->
    val template = defaultStrings.getValue(id)
    if (args.isEmpty()) template else String.format(Locale.ROOT, template, *args)
}
