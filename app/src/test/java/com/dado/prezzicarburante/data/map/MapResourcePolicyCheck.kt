package com.dado.prezzicarburante.data.map

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val HOST = "tiles.openfreemap.org"
private const val BASE = "https://$HOST"
private const val VERSION = "20261122_124456_pt"
private const val VECTOR = "$BASE/planet/$VERSION"
private const val TEMPLATE = "$VECTOR/{z}/{x}/{y}.pbf"
private const val RASTER = "$BASE/natural_earth/ne2sr"
private const val SPRITE = "$BASE/sprites/ofm_f384/ofm"
private const val FONT = "$BASE/fonts/Noto%20Sans%20Regular"

fun main(args: Array<String>) {
    val styles = File(args.single())
    checkNotices(styles)
    val liberty = checkNotNull(MapResourcePolicy.fromTemplate(MapStyle.Liberty, TEMPLATE, 0, 14))
    val dark = checkNotNull(MapResourcePolicy.fromTemplate(MapStyle.Dark, TEMPLATE, 0, 14))
    checkStyle(styles.resolve("liberty.json"), liberty, relief = true)
    checkStyle(styles.resolve("dark.json"), dark, relief = false)
    checkOriginsAndMethods(liberty)
    checkTemplates(liberty)
    checkTiles(liberty, dark)
    checkGlyphs(liberty, dark)
    println("Offline map checks passed for both styles, notices, origins, templates, tiles, sprites and glyphs.")
}

private fun checkNotices(styles: File) {
    val files = MapNoticeFile.entries
    val paths = files.map { it.path }
    val notices = styles.walkTopDown().filter { it.isFile && it.extension == "txt" }
        .map { it.relativeTo(styles).invariantSeparatorsPath }.toList()
    check(paths.sorted() == notices.sorted())
    val groups = NoticeGroup.entries.map { group -> files.filter { it.group == group } }
    val expectedGroups = listOf(
        listOf(MapNoticeFile.Credits, MapNoticeFile.OpenFreeMap, MapNoticeFile.Liberty, MapNoticeFile.Dark),
        listOf(MapNoticeFile.MapLibre, MapNoticeFile.FreeType, MapNoticeFile.HarfBuzz, MapNoticeFile.Native),
        listOf(
            MapNoticeFile.Gestures, MapNoticeFile.JavaUtilities, MapNoticeFile.AndroidComponents, MapNoticeFile.Apache,
        ),
    )
    check(groups == expectedGroups)
    for (file in files) {
        val source = styles.resolve(file.path).readText()
        check(source.isNotBlank())
        val blocks = file.formatNotice(source)
        if (file.group != NoticeGroup.Styles) {
            checkLegalText(source, blocks)
            continue
        }
        val paragraphs = blocks.filterIsInstance<NoticeBlock.Paragraph>()
        val spans = paragraphs.flatMap { it.spans }
        val links = spans.mapNotNull { it.url }
        // Compare every occurrence, including repeated URLs and parenthesised licence names.
        val expected = Regex("""https://(?:[^\s()>,]|\([^)]*\))+""").findAll(source).map {
            it.value.removeSuffix(".")
        }.toList()
        check(links.sorted() == expected.sorted())
        val text = spans.joinToString("") { it.text }
        check("](" !in text && "[wiki_arrow]" !in text)
        val headings = blocks.filterIsInstance<NoticeBlock.Heading>().map { it.text }
        check(headings.isNotEmpty() && headings.none { it.startsWith("#") || "**" in it })
        when (file) {
            MapNoticeFile.Credits -> check("Map credits" in headings && "© OpenStreetMap contributors" in text)
            MapNoticeFile.OpenFreeMap -> check("Icons" in headings && NoticeBlock.Rule in blocks)
            MapNoticeFile.Liberty -> {
                check(paragraphs.count { it.quote && it.bullet } == 3)
                check(spans.any { it.text == "Wikipedia" && it.url?.endsWith("File:Arrowright.svg") == true })
                check("http://openmaptiles.org/" in text)
            }
            MapNoticeFile.Dark -> check(paragraphs.count { it.bullet } == 3)
            else -> error("Unexpected style notice: $file")
        }
    }
}

private fun checkLegalText(source: String, blocks: List<NoticeBlock>) {
    val paragraphs = blocks.map { it as NoticeBlock.Paragraph }
    check(paragraphs.none { it.quote || it.bullet })
    val restored = paragraphs.joinToString("\n\n") { paragraph ->
        paragraph.spans.joinToString("") { it.text }
    }
    check(restored == source.replace("\r\n", "\n"))

    // Both label and target can contain an address. Preserve each occurrence in source order.
    val expected = Regex("""https://[a-zA-Z0-9._~:/?#%&=+-]+""").findAll(source).map { it.value }.toList()
    val linked = paragraphs.flatMap { it.spans }.filter { it.url != null }
    check(linked.map { it.url } == expected)
    check(linked.all { it.text == it.url && it.text.startsWith("https://") })
}

private fun checkStyle(file: File, policy: MapResourcePolicy, relief: Boolean) {
    val style = Json.parseToJsonElement(file.readText()).jsonObject
    check(style.keys == setOf("version", "sources", "sprite", "glyphs", "layers"))
    check(style.getValue("version").jsonPrimitive.content == "8")
    val sources = style.getValue("sources").jsonObject
    val vector = sources.getValue("openmaptiles").jsonObject
    check(vector == Json.parseToJsonElement("""{"type":"vector","url":"$BASE/planet"}"""))
    val metadata = vector.getValue("url").jsonPrimitive.content
    check(MapResourcePolicy.allowsTileJson("GET", metadata))
    check(policy.classify("GET", metadata) == null)
    if (relief) {
        check(sources.keys == setOf("openmaptiles", "ne2_shaded"))
        check(sources["ne2_shaded"] == Json.parseToJsonElement(
            """{"type":"raster","maxzoom":6,"tileSize":256,"tiles":["$RASTER/{z}/{x}/{y}.png"]}"""
        ))
    } else {
        check(sources.keys == setOf("openmaptiles"))
    }

    val sprite = style.getValue("sprite").jsonPrimitive.content
    check(sprite == SPRITE)
    for (scale in listOf("", "@2x")) {
        check(policy.classify("GET", "$sprite$scale.json") == MapResourceKind.SpriteJson)
        check(policy.classify("GET", "$sprite$scale.png") == MapResourceKind.SpritePng)
    }
    val glyphs = style.getValue("glyphs").jsonPrimitive.content
    check(glyphs == "$BASE/fonts/{fontstack}/{range}.pbf")
    val fonts = style.getValue("layers").jsonArray.mapNotNull { layer ->
        val layout = layer.jsonObject["layout"]?.jsonObject
        layout?.get("text-font")?.jsonArray?.single()?.jsonPrimitive?.content
    }.toSet()
    val regular = setOf("Noto Sans Regular")
    check(fonts == if (relief) regular + setOf("Noto Sans Bold", "Noto Sans Italic") else regular)
    for (font in fonts) {
        val url = glyphs.replace("{fontstack}", font.replace(" ", "%20")).replace("{range}", "0-255")
        check(policy.classify("GET", url) == MapResourceKind.Glyphs)
    }
}

private fun checkOriginsAndMethods(policy: MapResourcePolicy) {
    for (method in listOf("", "get", "HEAD", "POST", "PUT", "GET ")) {
        check(!MapResourcePolicy.allowsTileJson(method, "$BASE/planet"))
        check(policy.classify(method, "$SPRITE.png") == null)
    }
    check(MapResourcePolicy.allowsTileJson("GET", "$BASE:443/planet"))
    check(policy.classify("GET", "$BASE:443/sprites/ofm_f384/ofm.png") == MapResourceKind.SpritePng)
    val origins = listOf(
        "http://$HOST", "//$HOST", "https://sub.$HOST", "$BASE.invalid", "$BASE.", "$BASE:80",
        "$BASE:444", "$BASE:0443", "https://@$HOST", "https://other.invalid@$HOST", "$BASE@other.invalid",
        " $BASE", "$BASE/", "$BASE/..", "$BASE/%2e%2e", "$BASE/%252e%252e", "$BASE\\other.invalid",
    )
    for ((index, origin) in origins.withIndex()) {
        check(!MapResourcePolicy.allowsTileJson("GET", "$origin/planet")) { "Metadata origin $index" }
        check(MapResourcePolicy.fromTemplate(MapStyle.Liberty, TEMPLATE.replace(BASE, origin), 0, 14) == null)
        check(policy.classify("GET", "$origin/sprites/ofm_f384/ofm.png") == null) { "Sprite origin $index" }
    }
    for (suffix in listOf("/", "?", "?x=1", "#", "#x", "\n", "\u0000", "%2F", "%5c", "/../planet")) {
        check(!MapResourcePolicy.allowsTileJson("GET", "$BASE/planet$suffix"))
        check(policy.classify("GET", "$SPRITE.json$suffix") == null)
        check(policy.classify("GET", "$VECTOR/0/0/0.pbf$suffix") == null)
        check(policy.classify("GET", "$FONT/0-255.pbf$suffix") == null)
        check(MapResourcePolicy.fromTemplate(MapStyle.Liberty, TEMPLATE + suffix, 0, 14) == null)
    }
    check(!MapResourcePolicy.allowsTileJson("GET", "$SPRITE.json"))
    val denied = listOf(
        "$BASE/styles/liberty", "$BASE/styles/dark", "$BASE/sprites/other/ofm.png",
        "$SPRITE@3x.png", "$SPRITE.svg", "$SPRITE%402x.json", "$BASE/planet/", TEMPLATE,
        "$BASE/fonts/NotoSans.ttf", "$FONT/font.otf", "$FONT/0-255.woff2", "$BASE/fonts/style.css",
    )
    denied.forEachIndexed { index, url -> check(policy.classify("GET", url) == null) { "Path $index" } }
}

private fun checkTemplates(policy: MapResourcePolicy) {
    for ((min, max) in listOf(-1 to 14, 7 to 6, 0 to 15, 0 to Int.MAX_VALUE)) {
        check(MapResourcePolicy.fromTemplate(MapStyle.Liberty, TEMPLATE, min, max) == null)
    }
    val denied = listOf(
        "", "$BASE/planet", TEMPLATE.replace(VERSION, "latest"), TEMPLATE.replace("_pt", "_pt/.."),
        TEMPLATE.replace("_pt", "_pt%2fother"), TEMPLATE.replace("{x}", "{y}"),
        TEMPLATE.replace("{z}", "0"), TEMPLATE.replace(".pbf", ".png"), "x".repeat(4096),
    )
    for (url in denied) check(MapResourcePolicy.fromTemplate(MapStyle.Liberty, url, 0, 14) == null)
    val other = "$BASE/planet/20261123_000000_pt"
    val scoped = checkNotNull(MapResourcePolicy.fromTemplate(MapStyle.Dark, TEMPLATE.replace(VECTOR, other), 2, 3))
    check(scoped.classify("GET", "$other/1/0/0.pbf") == null)
    check(scoped.classify("GET", "$other/2/0/0.pbf") == MapResourceKind.VectorTile)
    check(scoped.classify("GET", "$other/3/7/7.pbf") == MapResourceKind.VectorTile)
    check(scoped.classify("GET", "$other/4/0/0.pbf") == null)
    check(scoped.classify("GET", "$VECTOR/2/0/0.pbf") == null)
    check(policy.classify("GET", "$other/2/0/0.pbf") == null)
}

private fun checkTiles(liberty: MapResourcePolicy, dark: MapResourcePolicy) {
    for (z in 0..14) {
        val side = 1 shl z
        val edge = "$z/${side - 1}/${side - 1}"
        for (policy in listOf(liberty, dark)) {
            check(policy.classify("GET", "$VECTOR/$edge.pbf") == MapResourceKind.VectorTile)
            check(policy.classify("GET", "$VECTOR/$z/$side/0.pbf") == null)
            check(policy.classify("GET", "$VECTOR/$z/0/$side.pbf") == null)
        }
        val expected = if (z <= 6) MapResourceKind.RasterTile else null
        check(liberty.classify("GET", "$RASTER/$edge.png") == expected)
        check(dark.classify("GET", "$RASTER/$edge.png") == null)
    }
    check(liberty.classify("GET", "$VECTOR/0/0/0.png") == null)
    check(liberty.classify("GET", "$RASTER/0/0/0.pbf") == null)
    check(liberty.classify("GET", "$RASTER/6/64/0.png") == null)
    check(liberty.classify("GET", "$RASTER/6/0/64.png") == null)
    for (xyz in listOf("15/0/0", "32/0/0", "0/-1/0", "0/0/+0", "0/00/0", "0//0", "0/0/2147483648")) {
        check(liberty.classify("GET", "$VECTOR/$xyz.pbf") == null)
        check(liberty.classify("GET", "$RASTER/$xyz.png") == null)
    }
}

private fun checkGlyphs(liberty: MapResourcePolicy, dark: MapResourcePolicy) {
    for (first in 0..65535 step 256) {
        val url = "$FONT/$first-${first + 255}.pbf"
        check(liberty.classify("GET", url) == MapResourceKind.Glyphs)
        check(dark.classify("GET", url) == MapResourceKind.Glyphs)
    }
    for (range in listOf("0-256", "00-255", "1-256", "256-255", "65536-65791", "0-2147483648")) {
        check(liberty.classify("GET", "$FONT/$range.pbf") == null)
    }
    for (face in listOf("Bold", "Italic")) {
        check(dark.classify("GET", FONT.replace("Regular", face) + "/0-255.pbf") == null)
    }
    for (stack in listOf("Other", "Noto Sans Regular", "Noto%20Sans%20Regular%2COther", "Noto%2520Sans%2520Regular")) {
        check(liberty.classify("GET", "$BASE/fonts/$stack/0-255.pbf") == null)
    }
}
