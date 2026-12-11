package com.dado.prezzicarburante.data.municipality

import java.io.File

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
    println("Verified 7,894 municipality codes and 7,899 MIMIT town keys, including all five predecessor pairs.")
}
