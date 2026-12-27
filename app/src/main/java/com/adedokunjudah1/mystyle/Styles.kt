package com.adedokunjudah1.mystyle

enum class Strength(val label: String) {
    SUBTLE("Subtle"), NORMAL("Normal"), STRONG("Strong")
}

enum class SubjectType(val label: String) {
    AUTO("Auto"),
    PERSON("Person"),
    ANIMAL("Animal"),
    LANDSCAPE("Landscape"),
    OBJECT("Object-Building"),
    DRAWING("Drawing")
}

enum class Tier(val label: String) {
    BEST("Best Results"),
    EXPERIMENTAL("Experimental - Subject May Change More")
}

data class ArtStyle(
    val id: String,
    val name: String,
    val tier: Tier,
    val prompt: String,
    val emoji: String,
    val colors: List<Long>
)

object StyleCatalog {
    // Gradient palettes (start, end) cycled across the style cards.
    private val palettes: List<List<Long>> = listOf(
        listOf(0xFF3A2A55, 0xFF120C1C),
        listOf(0xFF1F3B4D, 0xFF0B1620),
        listOf(0xFF4A2C2A, 0xFF1A0F0E),
        listOf(0xFF2E4A3A, 0xFF0D1712),
        listOf(0xFF5A4318, 0xFF1C1408),
        listOf(0xFF4B1E3A, 0xFF180A13),
        listOf(0xFF23395B, 0xFF0C1524),
        listOf(0xFF5B3A1E, 0xFF1D1209),
        listOf(0xFF2A4B4B, 0xFF0E1A1A),
        listOf(0xFF512A4A, 0xFF1A0D17),
        listOf(0xFF3E4A1F, 0xFF131708),
        listOf(0xFF1E4A5E, 0xFF09161D)
    )

    private fun p(index: Int): List<Long> = palettes[index % palettes.size]

    val styles: List<ArtStyle> = listOf(
        // ---------------- TIER 1: BEST RESULTS ----------------
        ArtStyle(
            "silhouette", "Silhouette", Tier.BEST,
            "Bold silhouette art, main subject as solid black silhouette shape against dramatic gradient sky background, sharp clean edges, minimal detail inside subject, poster style",
            "\uD83C\uDF05", p(0)
        ),
        ArtStyle(
            "dada_collage", "Dada Collage", Tier.BEST,
            "Dada collage art in style of Hannah Hoch and Marcel Duchamp, cut-out photographic collage, surreal juxtaposition, vintage newspaper textures, absurd playful composition, no readable text",
            "\u2702\uFE0F", p(1)
        ),
        ArtStyle(
            "sketch", "Sketch", Tier.BEST,
            "Detailed pencil sketch drawing, graphite shading, crosshatching shadows, white paper background, hand-drawn lines, no color",
            "\u270F\uFE0F", p(2)
        ),
        ArtStyle(
            "engraving", "Engraving", Tier.BEST,
            "Classic engraving print, black ink crosshatching and fine line work on cream paper, vintage book illustration, no color",
            "\uD83D\uDD0D", p(3)
        ),
        ArtStyle(
            "byzantine_icon", "Byzantine Icon", Tier.BEST,
            "Byzantine gold icon painting, flat frontal composition, gold leaf background, mosaic-like tempera, ornate decorative details",
            "\uD83D\uDC51", p(4)
        ),
        ArtStyle(
            "gothic_stained_glass", "Gothic Stained Glass", Tier.BEST,
            "Gothic stained glass window, thick black lead lines, jewel colors ruby blue emerald, cathedral light, flat medieval glass panels",
            "\uD83D\uDD4C", p(5)
        ),
        ArtStyle(
            "ukiyoe", "Japanese Ukiyo-e", Tier.BEST,
            "Japanese ukiyo-e woodblock print, flat color, bold black outline, stylized waves and clouds, Edo period print texture",
            "\uD83C\uDF0A", p(6)
        ),
        ArtStyle(
            "raphael", "Renaissance Raphael", Tier.BEST,
            "High Renaissance oil painting in style of Raphael, soft sfumato, balanced composition, serene noble atmosphere, distant landscape",
            "\uD83D\uDDBC\uFE0F", p(7)
        ),
        ArtStyle(
            "durer", "Durer Engraving", Tier.BEST,
            "Albrecht Durer engraving, black and white crosshatching, woodcut line detail, Renaissance print, no color",
            "\uD83E\uDE9A", p(8)
        ),
        ArtStyle(
            "rembrandt", "Rembrandt Baroque", Tier.BEST,
            "Rembrandt Baroque oil painting, dark brown background, warm golden side light, chiaroscuro, visible oil brushstrokes",
            "\uD83D\uDD6F\uFE0F", p(9)
        ),
        ArtStyle(
            "caravaggio", "Caravaggio Baroque", Tier.BEST,
            "Caravaggio Baroque painting, dramatic spotlight from darkness, deep black background, strong contrast, theatrical realism",
            "\uD83C\uDFAD", p(10)
        ),
        ArtStyle(
            "rococo", "Rococo", Tier.BEST,
            "Rococo painting in style of Fragonard, soft pastel pink blue cream, elegant decorative details, garden flowers, light playful atmosphere, delicate brushstrokes",
            "\uD83C\uDF38", p(11)
        ),
        ArtStyle(
            "david", "Neoclassicism David", Tier.BEST,
            "Neoclassical painting in style of Jacques-Louis David, clean sharp lines, classical Roman atmosphere, marble columns, calm heroic composition, muted colors",
            "\uD83C\uDFDB\uFE0F", p(0)
        ),
        ArtStyle(
            "courbet", "Realism Courbet", Tier.BEST,
            "Realist oil painting in style of Gustave Courbet, natural colors, earthy tones, honest unidealized rendering, visible paint texture",
            "\uD83C\uDF3E", p(1)
        ),
        ArtStyle(
            "monet", "Impressionism Monet", Tier.BEST,
            "Impressionist painting in style of Monet, broken short brushstrokes, dappled sunlight, blue violet shadows, forms made of color patches",
            "\uD83C\uDF3A", p(2)
        ),
        ArtStyle(
            "seurat", "Seurat Pointillism", Tier.BEST,
            "Seurat pointillism painting, entire image made of small distinct dots of pure color, optical color mixing, no outlines",
            "\uD83D\uDD34", p(3)
        ),
        ArtStyle(
            "van_gogh", "Van Gogh", Tier.BEST,
            "Post-Impressionist painting in style of Van Gogh, swirling thick impasto brushstrokes, vibrant yellow and deep blue, expressive sky",
            "\uD83C\uDF1B", p(4)
        ),
        ArtStyle(
            "cezanne", "Cezanne", Tier.BEST,
            "Cezanne Post-Impressionist painting, patchy geometric brushstrokes, structured planes of color, muted green ochre blue, solid form",
            "\uD83C\uDFD4\uFE0F", p(5)
        ),
        ArtStyle(
            "gauguin", "Gauguin", Tier.BEST,
            "Gauguin Post-Impressionist painting, flat areas of bold unnatural color, dark outlines, tropical symbolic color",
            "\uD83C\uDF34", p(6)
        ),
        ArtStyle(
            "matisse", "Fauvism Matisse", Tier.BEST,
            "Fauvist painting in style of Matisse, wild unrealistic colors, flat bold color, expressive brushwork, simplified forms",
            "\uD83C\uDFA8", p(7)
        ),
        ArtStyle(
            "munch", "Expressionism Munch", Tier.BEST,
            "Expressionist painting in style of Edvard Munch and Kirchner, emotional distorted color, wavy lines, intense orange blue, psychological mood, simplified planes",
            "\uD83D\uDE31", p(8)
        ),
        ArtStyle(
            "warhol", "Warhol Pop Art", Tier.BEST,
            "Andy Warhol pop art, flat neon screenprint colors, high contrast, solid bright background, poster style, no gradients",
            "\uD83C\uDF6F", p(9)
        ),
        ArtStyle(
            "lichtenstein", "Lichtenstein Pop Art", Tier.BEST,
            "Roy Lichtenstein pop art, comic book Ben-Day dots, thick black outlines, primary colors red yellow blue, flat comic shading",
            "\uD83D\uDCA5", p(10)
        ),

        // ---------------- TIER 2: EXPERIMENTAL ----------------
        ArtStyle(
            "picasso", "Cubism Picasso", Tier.EXPERIMENTAL,
            "Cubist painting in style of Picasso, fragmented geometric planes, subject shown from multiple angles at once, ochre blue grey shapes, still recognizable",
            "\uD83D\uDD37", p(11)
        ),
        ArtStyle(
            "greek_statue", "Greek Marble Statue", Tier.EXPERIMENTAL,
            "Ancient Greek marble sculpture, white marble material, classical carved details, museum sculpture, stone texture, plain dark background",
            "\uD83C\uDFDB\uFE0F", p(0)
        ),
        ArtStyle(
            "mughal", "Mughal Miniature", Tier.EXPERIMENTAL,
            "Indian Mughal miniature painting, intricate detailed border, flat composition, rich jewel colors, gold details, palace garden atmosphere",
            "\uD83E\uDD4B", p(1)
        ),
        ArtStyle(
            "ink_wash", "Chinese Ink Wash", Tier.EXPERIMENTAL,
            "Chinese ink wash painting, black ink brushstrokes on rice paper, minimal color, flowing lines, misty atmosphere, lots of empty space",
            "\uD83D\uDC03", p(2)
        ),
        ArtStyle(
            "el_greco", "El Greco Mannerism", Tier.EXPERIMENTAL,
            "Mannerist painting in style of El Greco, elongated forms, dramatic twisting composition, cold blue grey and acid yellow colors, stormy sky",
            "\u26A1", p(3)
        ),
        ArtStyle(
            "delacroix", "Romanticism Delacroix", Tier.EXPERIMENTAL,
            "Romantic painting in style of Delacroix, dramatic emotion, dynamic movement, rich warm colors, stormy dramatic atmosphere, expressive brushwork",
            "\uD83C\uDF0B", p(4)
        ),
        ArtStyle(
            "moreau", "Symbolism Moreau", Tier.EXPERIMENTAL,
            "Symbolist painting in style of Gustave Moreau, dreamy mystical atmosphere, ornate jewels and flowers, golden hazy light, mythological mood",
            "\uD83D\uDC8E", p(5)
        ),
        ArtStyle(
            "dali", "Dali Surrealism", Tier.EXPERIMENTAL,
            "Surrealist painting in style of Salvador Dali, dream desert landscape, melting soft forms in background, precise rendering, strange symbolic objects, long shadows",
            "\uD83C\uDFDC\uFE0F", p(6)
        ),
        ArtStyle(
            "chagall", "Chagall Surrealism", Tier.EXPERIMENTAL,
            "Surrealist painting in style of Marc Chagall, floating dreamlike composition, deep blue night, soft poetic colors, moon in background",
            "\uD83C\uDF19", p(7)
        ),
        ArtStyle(
            "balla", "Futurism Balla", Tier.EXPERIMENTAL,
            "Futurist painting in style of Giacomo Balla, motion blur, repeated overlapping forms showing movement, speed lines, dynamic diagonal composition",
            "\uD83D\uDCA8", p(8)
        ),
        ArtStyle(
            "bauhaus", "Bauhaus Poster", Tier.EXPERIMENTAL,
            "Bauhaus poster design, geometric shapes, primary colors red yellow blue, black lines, simplified forms made of circles and triangles, no text",
            "\uD83D\uDD36", p(9)
        ),
        ArtStyle(
            "aztec", "Aztec Codex", Tier.EXPERIMENTAL,
            "Aztec codex manuscript painting, flat forms on aged paper, bold black outline, turquoise red ochre colors, glyph-like decorative symbols, no readable text",
            "\uD83D\uDD25", p(10)
        ),
        ArtStyle(
            "benin_bronze", "Benin Bronze", Tier.EXPERIMENTAL,
            "Benin bronze plaque sculpture, dark bronze metal relief, detailed carved patterns, museum artifact texture, plain background",
            "\uD83E\uDD4F", p(11)
        )
    )

    val byId: Map<String, ArtStyle> = styles.associateBy { it.id }
    val best: List<ArtStyle> = styles.filter { it.tier == Tier.BEST }
    val experimental: List<ArtStyle> = styles.filter { it.tier == Tier.EXPERIMENTAL }

    fun find(id: String?): ArtStyle? = if (id == null) null else byId[id]
}

object PromptBuilder {
    const val COMMON =
        "Transform the input image into the art style described below. Preserve the main subject, composition, " +
            "camera angle, position of main elements, and overall scene layout. Change only artistic rendering, " +
            "brushwork, colors, texture, background treatment, and material to match the style. No extra subjects, " +
            "no text, no watermark, no signature."

    private const val AUTO =
        "Preserve the main subject exactly as recognizable, same pose, position, proportions, expression, markings, " +
            "and layout if present. If person, preserve face identity and expression. If animal, preserve species and " +
            "markings. If landscape, preserve horizon and element positions. If drawing, preserve drawn subject and composition."

    private const val PERSON =
        "Preserve same person, face identity, skin tone, hairstyle, facial expression including wink/smile, pose, head angle, clothing shape."

    private const val ANIMAL =
        "Preserve same animal species, fur/feather markings, pose, expression, number of animals, proportions."

    private const val LANDSCAPE =
        "Preserve horizon, mountains, trees, water, road, buildings positions, layout, time of day. No people or animals added."

    private const val OBJECT =
        "Preserve shape, proportions, angle, architectural/object details, position."

    private const val DRAWING =
        "This is a drawing/sketch. Preserve drawn subject, line composition and pose. Render and color it fully in selected style, do not replace subject."

    const val SUBTLE = "Subtle style effect, subject very clear, light brushwork."
    const val NORMAL = "Clear strong art style, subject still clearly recognizable."
    const val STRONG = "Very strong exaggerated art style, bold transformation, subject still recognizable in composition."

    fun subjectPreserve(type: SubjectType): String = when (type) {
        SubjectType.AUTO -> AUTO
        SubjectType.PERSON -> PERSON
        SubjectType.ANIMAL -> ANIMAL
        SubjectType.LANDSCAPE -> LANDSCAPE
        SubjectType.OBJECT -> OBJECT
        SubjectType.DRAWING -> DRAWING
    }

    fun strengthText(strength: Strength): String = when (strength) {
        Strength.SUBTLE -> SUBTLE
        Strength.NORMAL -> NORMAL
        Strength.STRONG -> STRONG
    }

    /**
     * Final prompt = COMMON + SUBJECT_PRESERVE + STYLE_PROMPT + STRENGTH.
     * A filled custom prompt overrides the style button prompt.
     */
    fun build(stylePrompt: String?, customPrompt: String, subject: SubjectType, strength: Strength): String {
        val stylePart = customPrompt.trim().ifBlank { stylePrompt.orEmpty().trim() }
        return listOf(COMMON, subjectPreserve(subject), stylePart, strengthText(strength))
            .filter { it.isNotBlank() }
            .joinToString(" ")
    }
}
