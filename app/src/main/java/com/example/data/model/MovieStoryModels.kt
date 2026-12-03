package com.example.data.model

import com.example.util.MultilingualManager
import com.example.util.SupportedLanguage

data class MovieScene(
    val sceneNumber: Int,
    val heading: String,
    val storyNarration: String,
    val dialogue: String,
    val visualPrompt: String,
    val cameraAngle: String = "Cinematic Drone Sweep, 4K Anamorphic 35mm",
    val lightingAndAtmosphere: String = "Volumetric golden hour lighting, cinematic film grain",
    val soundtrackMood: String = "Dramatic cinematic score with emotional strings",
    val selectedSoundEffectId: String? = null,
    val selectedSoundEffectName: String? = null,
    val customVoiceAudioPath: String? = null,
    val voiceFxFilter: String? = null,
    val isRendering: Boolean = false,
    val renderedVideoId: String? = null,
    val renderedVideoUrl: String? = null
)

data class MovieStoryScript(
    val id: String,
    val title: String,
    val genre: String,
    val language: String,
    val languageCode: String,
    val logline: String,
    val synopsis: String,
    val characters: List<String> = emptyList(),
    val scenes: List<MovieScene> = emptyList(),
    val globalSoundEffectId: String? = null,
    val userCustomVoicePath: String? = null,
    val userVoiceFxFilter: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class MovieGenreInfo(
    val id: String,
    val name: String,
    val swahiliName: String,
    val iconEmoji: String,
    val visualStylePrompt: String
)

object MovieGenres {
    val ALL = listOf(
        MovieGenreInfo(
            id = "african_epic",
            name = "African Kingdom Epic",
            swahiliName = "Ufalme na Hadithi za Kiafrika",
            iconEmoji = "👑",
            visualStylePrompt = "Cinematic 8K African kingdom aesthetic, majestic golden savannah, regal royal attire with rich kente and gold beads, epic photorealistic lighting"
        ),
        MovieGenreInfo(
            id = "bongo_movie",
            name = "Swahili Bongo Movie & Drama",
            swahiliName = "Bongo Movie & Maisha ya Mtaa",
            iconEmoji = "🇹🇿",
            visualStylePrompt = "Authentic East African Swahili coastal urban realism, Kariakoo and Stone Town vibrant streets, dramatic emotional confrontations, warm golden cinematic 4K"
        ),
        MovieGenreInfo(
            id = "hollywood_action",
            name = "Hollywood Action & Spy",
            swahiliName = "Action & Ujasusi wa Hollywood",
            iconEmoji = "💥",
            visualStylePrompt = "Hollywood blockbuster action cinematography, high octane speed, dramatic lens flares, anamorphic cinema cameras, rain slicked streets"
        ),
        MovieGenreInfo(
            id = "kung_fu",
            name = "Kung Fu & Martial Arts",
            swahiliName = "Sanaa ya Mapigano & Kung Fu",
            iconEmoji = "🥋",
            visualStylePrompt = "Shaolin temple misty mountains, high-flying martial arts combat choreography, slow motion dynamic kick impacts, bamboo forest aesthetic, 4K film"
        ),
        MovieGenreInfo(
            id = "horror_terror",
            name = "Horror & Paranormal Terror",
            swahiliName = "Tishio, Hofu & Majini (Horror)",
            iconEmoji = "👻",
            visualStylePrompt = "Terrifying eerie haunted mansion, creeping shadowy silhouettes, cold pale moonlight through broken glass, sinister fog, heart-pounding horror atmosphere"
        ),
        MovieGenreInfo(
            id = "sci_fi_cyberpunk",
            name = "Sci-Fi & Cyberpunk 2099",
            swahiliName = "Sayansi na Teknolojia ya Baadaye",
            iconEmoji = "🚀",
            visualStylePrompt = "Hyper-futuristic cyberpunk cityscape, glowing cyan and magenta holographic neon, flying shuttles, blade runner style atmospheric fog"
        ),
        MovieGenreInfo(
            id = "comedy_funny",
            name = "Comedy & Hilarious Pranks",
            swahiliName = "Vichekesho & Vituko vya Mtaani",
            iconEmoji = "😂",
            visualStylePrompt = "Bright saturated comedy film aesthetic, expressive animated facial reactions, slapstick street humor, high energy comedic timing, sunny 4K cinema"
        ),
        MovieGenreInfo(
            id = "crime_mafia",
            name = "Crime Syndicate & Detective",
            swahiliName = "Ujambazi, Makachero & Mafia",
            iconEmoji = "🕵️",
            visualStylePrompt = "Gritty neo-noir mafia thriller, low key Venetian blind lighting, cigarette smoke swirling under streetlamp, undercover detective stakeout, 35mm film"
        ),
        MovieGenreInfo(
            id = "pixar_3d",
            name = "3D Pixar Animation",
            swahiliName = "Katuni ya 3D (Pixar Style)",
            iconEmoji = "🌟",
            visualStylePrompt = "Stunning 3D Pixar Disney animation style, rich subsurface scattering, vibrant warm colors, expressive stylized characters, award-winning cinematic charm"
        ),
        MovieGenreInfo(
            id = "romantic_drama",
            name = "Romantic Drama",
            swahiliName = "Hadithi ya Mapenzi na Hisia",
            iconEmoji = "💖",
            visualStylePrompt = "Warm romantic cinema photography, sunset coastal breeze, soft bokeh, emotional character close-ups, elegant high-end production"
        ),
        MovieGenreInfo(
            id = "fantasy_magic",
            name = "Fantasy & Magic Realms",
            swahiliName = "Uchawi na Nchi za Ndoto",
            iconEmoji = "🪄",
            visualStylePrompt = "Epic high fantasy realm, mythical dragons soaring over misty ancient waterfalls, glowing magical runes, breathtaking cinematic grandeur"
        ),
        MovieGenreInfo(
            id = "nollywood_drama",
            name = "Nollywood Drama",
            swahiliName = "Nollywood & Mchezo wa Kuigiza",
            iconEmoji = "🎬",
            visualStylePrompt = "Vibrant upscale African drama aesthetic, luxurious mansions, dramatic intense confrontations, ultra-sharp 4K cinematic clarity"
        ),
        MovieGenreInfo(
            id = "anime_masterpiece",
            name = "Anime Masterpiece",
            swahiliName = "Anime ya Kijapani (Makoto Shinkai)",
            iconEmoji = "🌸",
            visualStylePrompt = "Masterpiece Japanese anime visual style, Makoto Shinkai aesthetic, gorgeous starry twilight skies, cherry blossoms fluttering in wind, hyper-detailed backgrounds"
        ),
        MovieGenreInfo(
            id = "western_outlaw",
            name = "Western & Desert Outlaws",
            swahiliName = "Majambazi wa Jangwani (Cowboy)",
            iconEmoji = "🤠",
            visualStylePrompt = "Classic Sergio Leone spaghetti western, dusty frontier desert town, extreme eyeball close-ups, revolver quick draw standoff, blazing orange sun"
        ),
        MovieGenreInfo(
            id = "custom_genre",
            name = "Custom Any Movie Genre",
            swahiliName = "Aina Yoyote Unayotaka (Binafsi)",
            iconEmoji = "✨",
            visualStylePrompt = "Bespoke cinematic director cut, versatile premium film production, artistic atmospheric lighting, award-winning visual narrative"
        )
    )
}
