package com.dado.prezzicarburante.data.municipality

import java.io.File
import java.text.Normalizer
import java.util.Locale

fun main(args: Array<String>) {
    val catalogue = File(args.single()).inputStream().use { MunicipalityCatalogue.read(it) }
    val municipalities = catalogue.municipalities
    check(municipalities.size == 7894)
    check(municipalities.count { it.requestTowns.size == 1 } == 7889)
    check(municipalities.flatMap { it.requestTowns }.toSet().size == 7899)
    check(municipalities.all { catalogue.findByIstatCode(it.istatCode) == it })
    check(catalogue.findByIstatCode("000000") == null)
    check(catalogue.findByIstatCode("Setteville") == null)

    fun verify(code: String, region: Int, province: String, vararg names: String) {
        val expected = names.map { MimitTown(region, province, it) }
        check(catalogue.findByIstatCode(code)?.requestTowns == expected) { "Unexpected MIMIT keys for $code" }
    }
    verify("013256", 19, "CO", "Ronago", "Uggiate-Trevano")
    verify("018026", 19, "PV", "Albaredo Arnaboldi", "Campospinoso")
    verify("024129", 17, "VI", "Castegnero", "Nanto")
    verify("025075", 17, "BL", "Alano di Piave", "Quero Vas")
    verify("028108", 17, "PD", "Carceri", "Vighizzolo d'Este")
    verify("016065", 19, "BG", "Castro")
    verify("075096", 6, "LE", "Castro")
    verify("007020", 16, "AO", "Chatillon")
    check(catalogue.findByIstatCode("007020")?.officialName == "Châtillon")
    verify("021053", 5, "BZ", "Montagna")
    check(catalogue.findByIstatCode("021053")?.otherLanguageName == "Montan an der Weinstraße")
    verify("119003", 10, "SU", "Carbonia")
    check(catalogue.findByIstatCode("119003")?.displayProvince == "CI")
    val sardinia = municipalities.filter { it.displayRegion == "Sardegna" }
    check(sardinia.size == 377 && sardinia.count { it.requestTowns.single().province != it.displayProvince } == 155)
    fun firstCode(query: String) = catalogue.suggestions(query).firstOrNull()?.istatCode
    check(firstCode("  CHATILLON ") == "007020")
    check(firstCode("Bozen") == "021008")
    check(firstCode("Santa Caterina d’Este") == "028108")
    check(catalogue.suggestions("castro").take(2).map { it.istatCode } == listOf("016065", "075096"))
    check(catalogue.suggestions("san").size == 10)
    verifySuggestionOrder(catalogue)
    for (text in listOf("", "   ", "%", ".*", "not a municipality")) check(catalogue.suggestions(text).isEmpty())
    check(catalogue.singleTownForSnapshot(10, "SU", " carbonia ")?.displayProvince == "CI")
    check(catalogue.singleTownForSnapshot(17, "VI", "Nanto") == null)
    println("Verified offline municipality suggestions, display provinces and snapshot lookup.")
    println("Verified 7,894 municipality codes and 7,899 MIMIT town keys, including all five predecessor pairs.")
}

private fun verifySuggestionOrder(catalogue: MunicipalityCatalogue) {
    // Reference the previous full scan independently of the production index.
    val marks = Regex("\\p{M}+")
    fun key(name: String) = Normalizer.normalize(name.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(marks, "").replace('’', '\'').replace('‘', '\'').replace('ʼ', '\'')
    val entries = catalogue.municipalities.map { town ->
        town to listOfNotNull(town.italianName, town.otherLanguageName, town.officialName).map(::key).distinct()
    }.sortedWith(compareBy({ it.second.first() }, { it.first.displayProvince }))
    val queries = mutableSetOf("a", "san", "castro", "  CHATILLON ", "dʼ", "zzzz")
    for ((town, names) in entries) {
        if (names.size == 1) continue
        queries.add(town.officialName)
        for (name in names) {
            queries.add(name.take(3))
            queries.add(name)
        }
    }
    for (query in queries) {
        val prefix = key(query)
        val exact = mutableListOf<Municipality>()
        val partial = mutableListOf<Municipality>()
        for ((town, names) in entries) {
            if (prefix in names) exact.add(town)
            else if (partial.size < 10 && names.any { it.startsWith(prefix) }) partial.add(town)
        }
        check(catalogue.suggestions(query) == (exact + partial).take(10)) {
            "Unexpected suggestion order for $query"
        }
    }
}
