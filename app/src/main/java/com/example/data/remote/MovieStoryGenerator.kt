package com.example.data.remote

import com.example.data.model.MovieGenreInfo
import com.example.data.model.MovieGenres
import com.example.data.model.MovieScene
import com.example.data.model.MovieStoryScript
import com.example.data.remote.engine.ChatGenerationOptions
import com.example.data.remote.engine.NuviaGeminiCoordinator
import com.example.data.remote.engine.QueryComplexity
import com.example.util.SupportedLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

object MovieStoryGenerator {

    suspend fun generateMovieScript(
        plotIdea: String,
        genre: MovieGenreInfo,
        language: SupportedLanguage,
        sceneCount: Int = 4
    ): MovieStoryScript = withContext(Dispatchers.IO) {
        val cleanPlot = plotIdea.trim()
        val langName = language.name
        val langCode = language.code

        val systemPrompt = """
            You are an elite Hollywood & African Cinema Executive Movie Director, Screenwriter and Visual Producer.
            Create a complete, cinematic, breathtaking multi-scene movie story based on the user's idea.
            
            GENRE: ${genre.name} (${genre.swahiliName})
            TARGET STORY LANGUAGE: $langName ($langCode)
            NUMBER OF SCENES: $sceneCount scenes
            
            CRITICAL REQUIREMENTS:
            1. The Title, Logline, Synopsis, Scene Narrations, and Dialogues MUST be written in the specified language: $langName.
            2. The 'visualPrompt' for each scene MUST be in ultra-descriptive cinematic English optimized for AI Video rendering (Google Veo / Runway 4K, 35mm lens, atmospheric lighting, specific visual movement, photorealistic).
            3. Provide camera angles, lighting atmosphere, and soundtrack mood for each scene.
            
            Respond in this clean structured format:
            TITLE: <Catchy Movie Title in $langName>
            LOGLINE: <One sentence hook in $langName>
            SYNOPSIS: <Engaging 2-3 paragraph plot synopsis in $langName>
            CHARACTERS: <Character 1>, <Character 2>, <Character 3>
            
            ---SCENE 1---
            HEADING: <Scene 1 slugline/heading in $langName>
            NARRATION: <Engaging scene story action and narrative in $langName>
            DIALOGUE: <Powerful dialogue or voiceover quotes in $langName>
            VISUAL_PROMPT: <Ultra high-end English video prompt for 4K video engine: ${genre.visualStylePrompt} ...>
            CAMERA: <Cinematic camera direction e.g. Anamorphic wide tracking shot, slow dolly in>
            LIGHTING: <Atmospheric lighting description>
            SOUNDTRACK: <Music score mood>
            
            (Repeat ---SCENE X--- for up to $sceneCount scenes)
        """.trimIndent()

        try {
            val userIdea = if (cleanPlot.isNotBlank()) {
                cleanPlot
            } else {
                "Create an award-winning epic blockbuster in the ${genre.name} genre."
            }
            val dedupKey = "movie:${genre.id}:$langCode:$sceneCount:${userIdea.lowercase().hashCode()}"
            val result = NuviaGeminiCoordinator.instance.executeChatResilient(
                dedupKey = dedupKey,
                history = emptyList(),
                userPrompt = "USER MOVIE PLOT / IDEA:\n$userIdea",
                systemInstruction = systemPrompt,
                options = ChatGenerationOptions(complexity = QueryComplexity.BALANCED)
            )
            val rawText = result.getOrNull()
            if (!rawText.isNullOrBlank()) {
                val parsed = parseMovieResponse(rawText, genre, language, sceneCount)
                if (parsed.scenes.isNotEmpty()) {
                    return@withContext parsed
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fallback to structured offline screenplay generator below
        }

        return@withContext generateLocalCinematicScript(cleanPlot, genre, language, sceneCount)
    }

    private fun parseMovieResponse(
        raw: String,
        genre: MovieGenreInfo,
        language: SupportedLanguage,
        targetSceneCount: Int
    ): MovieStoryScript {
        var title = "The Legend of Tomorrow"
        var logline = "An epic cinematic journey into the unknown."
        var synopsis = "In a world of intrigue and courage, destiny calls heroes to rewrite history."
        val characters = mutableListOf<String>()
        val scenes = mutableListOf<MovieScene>()

        val lines = raw.lines()
        val sceneBlocks = raw.split(Regex("---SCENE\\s*\\d+---", RegexOption.IGNORE_CASE))

        // Parse header info
        for (line in lines) {
            val t = line.trim()
            when {
                t.startsWith("TITLE:", ignoreCase = true) -> title = t.substringAfter(":").trim().removeSurrounding("\"")
                t.startsWith("LOGLINE:", ignoreCase = true) -> logline = t.substringAfter(":").trim()
                t.startsWith("SYNOPSIS:", ignoreCase = true) -> synopsis = t.substringAfter(":").trim()
                t.startsWith("CHARACTERS:", ignoreCase = true) -> {
                    characters.addAll(t.substringAfter(":").split(",").map { it.trim() }.filter { it.isNotBlank() })
                }
            }
        }

        // Parse scene blocks
        var sceneNum = 1
        for (block in sceneBlocks.drop(1)) {
            if (block.isBlank()) continue
            var heading = "SCENE $sceneNum: EXT. CINEMATIC LANDSCAPE"
            var narration = ""
            var dialogue = ""
            var visualPrompt = ""
            var camera = "4K Anamorphic Drone Sweep, 35mm lens, smooth pan"
            var lighting = "Golden hour volumetric sunlight, cinematic film grain"
            var soundtrack = "Deep orchestral strings building into an epic crescendo"

            for (sLine in block.lines()) {
                val st = sLine.trim()
                when {
                    st.startsWith("HEADING:", ignoreCase = true) -> heading = st.substringAfter(":").trim()
                    st.startsWith("NARRATION:", ignoreCase = true) -> narration = st.substringAfter(":").trim()
                    st.startsWith("DIALOGUE:", ignoreCase = true) -> dialogue = st.substringAfter(":").trim()
                    st.startsWith("VISUAL_PROMPT:", ignoreCase = true) -> visualPrompt = st.substringAfter(":").trim()
                    st.startsWith("CAMERA:", ignoreCase = true) -> camera = st.substringAfter(":").trim()
                    st.startsWith("LIGHTING:", ignoreCase = true) -> lighting = st.substringAfter(":").trim()
                    st.startsWith("SOUNDTRACK:", ignoreCase = true) -> soundtrack = st.substringAfter(":").trim()
                }
            }

            if (narration.isBlank()) narration = block.take(200).trim()
            if (visualPrompt.isBlank()) {
                visualPrompt = "${genre.visualStylePrompt}, scene $sceneNum depicting $heading, cinematic masterpiece 4K"
            }

            scenes.add(
                MovieScene(
                    sceneNumber = sceneNum,
                    heading = heading,
                    storyNarration = narration,
                    dialogue = dialogue,
                    visualPrompt = visualPrompt,
                    cameraAngle = camera,
                    lightingAndAtmosphere = lighting,
                    soundtrackMood = soundtrack
                )
            )
            sceneNum++
            if (scenes.size >= targetSceneCount) break
        }

        if (scenes.isEmpty()) {
            return generateLocalCinematicScript(raw.take(100), genre, language, targetSceneCount)
        }

        return MovieStoryScript(
            id = "movie_${UUID.randomUUID().toString().take(8)}",
            title = title,
            genre = genre.name,
            language = language.name,
            languageCode = language.code,
            logline = logline,
            synopsis = synopsis,
            characters = if (characters.isNotEmpty()) characters else listOf("Hero", "Companion", "Adversary"),
            scenes = scenes
        )
    }

    fun generateLocalCinematicScript(
        plotIdea: String,
        genre: MovieGenreInfo,
        language: SupportedLanguage,
        sceneCount: Int = 4
    ): MovieStoryScript {
        val isSwahili = language.code == "sw"
        val isFrench = language.code == "fr"
        val isArabic = language.code == "ar"
        val isSpanish = language.code == "es"

        val title = when {
            isSwahili -> when (genre.id) {
                "african_epic" -> "Siri ya Milki ya Kilwa: Urithi wa Dhahabu"
                "bongo_movie" -> "Mtaa wa Magereza: Mkasa wa Mwanangu"
                "kung_fu" -> "Kucha za Chui: Sanaa ya Mapigano ya Hekalu"
                "horror_terror" -> "Nyumba ya Giza: Jini la Kisiwani"
                "comedy_funny" -> "Harusi ya Bwege: Vituko vya Kariakoo"
                "crime_mafia" -> "Operesheni Nyoka: Makachero na Mafia"
                "sci_fi_cyberpunk" -> "Nairobi 2099: Mwamko wa Akili Bandia"
                "pixar_3d" -> "Safari ya Twiga na Ndege wa Ajabu"
                "romantic_drama" -> "Upendo wa Visiwani: Ahadi ya Zanzibar"
                "fantasy_magic" -> "Mfalme wa Milima ya Kilimanjaro"
                "western_outlaw" -> "Risasi ya Magharibi: Kulipiza Kisasi"
                "custom_genre" -> if (plotIdea.isNotBlank()) "Kazi Maalum: ${plotIdea.take(25)}" else "Sinema Maalum ya NUVIA"
                else -> "Mwisho wa Giza: Shujaa Asiyejulikana"
            }
            isFrench -> when (genre.id) {
                "african_epic" -> "Le Secret de l'Empire de Kilwa"
                "bongo_movie" -> "Les Rues de Dar es Salaam"
                "kung_fu" -> "Le Poing du Dragon Ancestral"
                "horror_terror" -> "L'Ombre Maudite du Manoir"
                "comedy_funny" -> "Le Mariage le Plus Fou du Marché"
                "crime_mafia" -> "L'Infiltré du Cartel"
                "sci_fi_cyberpunk" -> "Nairobi 2099 : L'Éveil de l'IA"
                else -> "L'Héritage du Soleil Couchant"
            }
            isArabic -> when (genre.id) {
                "african_epic" -> "سر مملكة الذهب القديمة"
                "kung_fu" -> "قبضة التنين الأسطوري"
                "horror_terror" -> "شبح القلعة المظلمة"
                "sci_fi_cyberpunk" -> "أفق المستقبل 2099"
                else -> "أسطورة الفارس المجهول"
            }
            isSpanish -> when (genre.id) {
                "african_epic" -> "El Secreto del Imperio Dorado"
                "kung_fu" -> "El Puño de la Furia Oriental"
                "horror_terror" -> "La Maldición de la Casa Vieja"
                "sci_fi_cyberpunk" -> "Ciber-Nairobi 2099: El Despertar"
                else -> "El Destino del Héroe Olvidado"
            }
            else -> when (genre.id) {
                "african_epic" -> "The Secret of the Golden Kingdom"
                "bongo_movie" -> "Streets of Dar: The Hustle and the Heart"
                "kung_fu" -> "Iron Palm: Master of the Bamboo Forest"
                "horror_terror" -> "The Haunting of Shadow Cove"
                "comedy_funny" -> "Crazy Market Chaos: The Wedding Crasher"
                "crime_mafia" -> "Syndicate 7: Undercover Vendetta"
                "sci_fi_cyberpunk" -> "Cyber Nairobi 2099: Neon Dawn"
                "pixar_3d" -> "The Safari of the Little Star"
                "romantic_drama" -> "Whispers of the Ocean: A Zanzibar Romance"
                "fantasy_magic" -> "The Guardian of the Dragon Peak"
                "western_outlaw" -> "Showdown at Crimson Ridge"
                "custom_genre" -> if (plotIdea.isNotBlank()) "Director's Vision: ${plotIdea.take(25)}" else "The Cinematic Masterpiece"
                else -> "Echoes of Destiny: The Final Horizon"
            }
        }

        val logline = when {
            isSwahili -> when (genre.id) {
                "bongo_movie" -> "Kijana anayepigania ndoto zake za uimbaji anakabiliwa na vishawishi vya mtaani na fitina za familia."
                "kung_fu" -> "Mwanafunzi mtiifu analazimika kuamsha nguvu za siri za hekalu kulipiza kisasi cha mwalimu wake."
                "horror_terror" -> "Wanafunzi watatu wanapotea ndani ya msitu wa siri wenye nyumba isiyo na mtu lakini inayosikika sauti za ajabu."
                "comedy_funny" -> "Madeni ya benki na mkutano wa wakwe unaleta msururu wa vichekesho na vituko visivyosahaulika."
                "crime_mafia" -> "Kachero aliyevaa sura bandia anajikuta katikati ya mapigano ya magenge mawili ya dawa za kulevya."
                else -> "Katikati ya mabadiliko makubwa, shujaa jasiri anasimama kulinda urithi wa kale dhidi ya nguvu za giza."
            }
            else -> "Amidst an era of epic transformations, a brave guardian rises to defend their destiny against unseen forces."
        }

        val synopsis = when {
            isSwahili -> when (genre.id) {
                "bongo_movie" -> "Dar es Salaam inawaka moto! Hadithi hii ya kusisimua inamulika mapenzi, changamoto za maisha na urafiki wa kweli katikati ya mitaa ya jiji. Shujaa wetu anakataa kukata tamaa na kutafuta ushindi wa heshima kwa familia yake."
                "kung_fu" -> "Katika bonde la milima ya China ya kale, hekalu la siri linashambuliwa na jeshi la kivuli. Shujaa mchanga anajifunza sanaa iliyopigwa marufuku ya ngumi ya chuma ili kurejesha amani na heshima ya nchi."
                "horror_terror" -> "Usiku mnene usio na mbalamwezi, gari linaharibika pembezoni mwa nyumba ya zamani. Kila mlango unaofunguliwa unafunua siri ya kutisha zaidi ya ulimwengu wa mizimu na mapigo ya moyo yasiyotulia."
                "comedy_funny" -> "Wakati bwana harusi anaposhinda bahati nasibu lakini tiketi inaliwa na mbuzi wa jirani, mtaa mzima unageuka kuwa uwanja wa vichekesho na matukio ya kuchekesha mwanzo mwisho!"
                "crime_mafia" -> "Genge hatari la kimataifa linapodhibiti bandari kuu, kachero mwerevu anapenyezwa kama mmoja wao. Kila sekunde inatishia kufichua utambulisho wake huku risasi zikirindima usiku wa giza."
                else -> "Hadithi hii inamfuata mhusika mkuu anapogundua ramani ya siri iliyofichwa kwa maelfu ya miaka. Pamoja na marafiki wa dhati, wanasafiri kupitia mandhari ya kuvutia, wakikabiliana na changamoto zisizo za kawaida na kupata hekima ya kale ya kubadilisha ulimwengu."
            }
            else -> "This breathtaking cinematic epic chronicles the journey of a daring protagonist who uncovers an extraordinary path. Traveling across magnificent landscapes, they must unite allies and unlock hidden powers to forge a new dawn."
        }

        val generatedScenes = mutableListOf<MovieScene>()
        val count = sceneCount.coerceIn(3, 7)

        val defaultFx = when (genre.id) {
            "horror_terror" -> listOf("creepy_heartbeat", "horror_shriek", "thunder_storm", "boom_impact")
            "kung_fu" -> listOf("martial_punch", "cinema_whoosh", "martial_punch", "boom_impact")
            "hollywood_action", "crime_mafia", "western_outlaw" -> listOf("cinema_whoosh", "gunshot_rapid", "explosion_blast", "boom_impact")
            "comedy_funny" -> listOf("record_scratch", "crowd_cheer", "record_scratch", "crowd_cheer")
            "sci_fi_cyberpunk" -> listOf("warp_drive", "laser_beam", "cyber_glitch", "boom_impact")
            "bongo_movie", "romantic_drama" -> listOf("sad_piano", "ocean_surf", "boom_impact", "crowd_cheer")
            else -> listOf("boom_impact", "brass_horn", "explosion_blast", "victory_fanfare")
        }

        for (i in 1..count) {
            val sceneHeading = when {
                isSwahili -> "SCENE $i: ${when(i) { 1 -> "MWANZO WA MATUKIO - MSHIKE MSHIKE" 2 -> "UPELELEZI NA SIRI YA CHINI" 3 -> "MAPAMBANO YA KUSISIMUA" 4 -> "KILELE CHA NGUVU" else -> "USHINDI NA MWANGA MPYA" }}"
                isFrench -> "SCÈNE $i : ${when(i) { 1 -> "L'AUBE DE L'AVENTURE" 2 -> "LE TEMPLE DU MYSTÈRE" 3 -> "LE COMBAT FINAL" else -> "LE NOUVEL HORIZON" }}"
                isArabic -> "المشهد $i: ${when(i) { 1 -> "بداية الرحلة" 2 -> "سر المعبد القديم" 3 -> "المواجهة الكبرى" else -> "فجر النصر" }}"
                else -> "SCENE $i: ${when(i) { 1 -> "EXT. DRAMATIC OPENING - DAY" 2 -> "INT. THE HIDDEN VAULT - NIGHT" 3 -> "EXT. THE HIGH OCTANE CLIMAX" else -> "EXT. THE NEW KINGDOM - DAWN" }}"
            }

            val narration = when {
                isSwahili -> when(i) {
                    1 -> "Jua linapochomoza, mazingira yanakuwa tulivu kabla ya kimbunga. Shujaa anasimama imara akiangalia hatari inayokuja kwa ujasiri usiotetereka."
                    2 -> "Mwangaza wa ajabu unamulika eneo la tukio. Ushahidi uliokuwa umefichwa unaanza kuonekana wazi, na sauti ya tahadhari inasikika."
                    3 -> "Kishindo kikuu kinapasua ukimya! Vikosi vinakabiliana uso kwa uso katika mapambano ya kihistoria yasiyosahaulika."
                    else -> "Asubuhi mpya inachomoza kwa ushindi mkubwa. Matokeo ya mapambano yanathibitisha kuwa haki na ujasiri hushinda daima."
                }
                isFrench -> "Une lumière dorée embrase l'horizon alors que le destin se met en marche avec une grandeur cinématographique absolue."
                isArabic -> "تتعالى أصوات الرياح بينما تتألق أضواء الذهب القديم كاشفة عن أسرار النصر والشجاعة."
                else -> "As the golden sun dips beneath the mist-shrouded horizon, the guardian stands atop the grand precipice, holding the glowing artifact as destiny unfolds."
            }

            val dialogue = when {
                isSwahili -> when(i) {
                    1 -> "\"Sasa hakuna kurudi nyuma! Hii ndio nafasi yetu pekee.\""
                    2 -> "\"Angalia pale... hawawezi kuficha ukweli huu tena!\""
                    3 -> "\"Simamisha kila kitu! Huu mchezo umefikia mwisho wake!\""
                    else -> "\"Tuliahidi tutashinda, na leo ahadi hiyo imetimia!\""
                }
                isFrench -> "\"L'heure est venue de révéler la vérité au monde entier.\""
                isArabic -> "\"لقد حان وقت الشجاعة، ولن ننكسر أبداً أمام الظلام!\""
                else -> "\"Our destiny has arrived. Together, we illuminate the darkness.\""
            }

            val visualPrompt = "${genre.visualStylePrompt}, Scene $i: Cinematic 4K anamorphic camera shot of dramatic scene composition, cinematic lighting, realistic dust particles dancing in air, high production value, photorealistic 8K render"
            val sfxId = defaultFx.getOrElse((i - 1) % defaultFx.size) { "boom_impact" }

            generatedScenes.add(
                MovieScene(
                    sceneNumber = i,
                    heading = sceneHeading,
                    storyNarration = narration,
                    dialogue = dialogue,
                    visualPrompt = visualPrompt,
                    cameraAngle = when(i % 3) {
                        0 -> "Low angle dynamic drone orbit, 35mm cinema prime lens"
                        1 -> "Slow dramatic dolly in with shallow depth of field"
                        else -> "Sweeping wide anamorphic landscape tracking shot"
                    },
                    lightingAndAtmosphere = when(i % 3) {
                        0 -> "Volumetric golden hour rays, warm amber glow, soft lens flare"
                        1 -> "Cybernetic neon edge lighting with deep blue ambient shadows"
                        else -> "Epic twilight rim lighting, majestic atmospheric haze"
                    },
                    soundtrackMood = when(i % 3) {
                        0 -> "Grand orchestral symphony with traditional percussion"
                        1 -> "Atmospheric synth wave pulse building into emotional strings"
                        else -> "Triumphant brass fanfare with soaring choral harmony"
                    },
                    selectedSoundEffectId = sfxId,
                    selectedSoundEffectName = sfxId.replace("_", " ").uppercase()
                )
            )
        }

        return MovieStoryScript(
            id = "movie_${UUID.randomUUID().toString().take(8)}",
            title = title,
            genre = genre.name,
            language = language.name,
            languageCode = language.code,
            logline = logline,
            synopsis = synopsis,
            characters = if (isSwahili) listOf("Jengo (Mhusika Mkuu)", "Zawadi (Mwenye Hekima)", "Kamanda Simba") else listOf("Aria (Protagonist)", "Kael (Companion)", "Elder Theron"),
            scenes = generatedScenes,
            globalSoundEffectId = defaultFx.firstOrNull() ?: "boom_impact"
        )
    }

    fun getRandomIdea(genre: MovieGenreInfo, language: SupportedLanguage): String {
        val isSwahili = language.code == "sw"
        return when (genre.id) {
            "african_epic" -> if (isSwahili) "Hadithi ya msichana wa Kilwa anayegundua kuwa pete yake ya urithi inafungua mlango wa jiji la dhahabu lililopotea chini ya Bahari ya Hindi." else "A young coastal warrior discovers her ancestral signet unlocks a lost golden underwater city."
            "bongo_movie" -> if (isSwahili) "Kijana fundi gereji wa Kariakoo anayependana na binti wa tajiri wa meli za mizigo, huku kaka wa binti akipanga njama za kumfunga gerezani." else "A talented mechanic from downtown falls in love with a wealthy shipping tycoon's daughter amidst family conspiracies."
            "kung_fu" -> if (isSwahili) "Mwalimu wa zamani wa karate wa Msumbiji anapata mtoto wa yatima mwenye kipawa cha ajabu cha ngumi ya chui na kuanza kumfundisha." else "A reclusive martial arts master takes in a gifted orphan to pass on the secret tiger claw technique."
            "horror_terror" -> if (isSwahili) "Watalii wanne wanaokodisha jumba la kale kando ya bahari Bagamoyo wanagundua kuwa saa 9:00 usiku milango inajifunga yenyewe na sauti ya mtoto inalia ukutani." else "Tourists renting an old colonial mansion uncover terrifying paranormal activity when ancient clocks strike 3 AM."
            "comedy_funny" -> if (isSwahili) "Jamaa anayedanganya kijijini kuwa ni tajiri anatembelewa na wazazi wake ghafla Dar es Salaam siku moja kabla ya harusi yake ya uongo." else "A hilarious con artist who lied about being a billionaire gets an unexpected surprise visit from his entire rural village."
            "crime_mafia" -> if (isSwahili) "Kachero mwanamke anajipenyeza ndani ya genge la mafia linaloiba almasi za Mwadui na anagundua mkuu wake wa polisi ndiye kiongozi wa genge hilo." else "An undercover detective infiltrates a diamond smuggling syndicate and uncovers that the police commissioner is the kingpin."
            "sci_fi_cyberpunk" -> if (isSwahili) "Mwaka 2099 jijini Nairobi, mdukuzi mkuu wa AI anagundua kuwa akili bandia ya serikali imeanza kuwa na hisia za kibinadamu na inajaribu kumwokoa." else "In Neo-Nairobi 2099, a rogue neural hacker discovers a conscious AI attempting to protect the city's power grid from sabotage."
            "pixar_3d" -> if (isSwahili) "Twiga mdogo mwenye ndoto ya kupaa anashirikiana na ndege mcheshi kujenga mbawa za majani ili kuokoa ziwa la wanyama wote." else "A curious little baby giraffe teams up with a witty weaver bird to invent leafy wings and rescue the oasis."
            "romantic_drama" -> if (isSwahili) "Mwanamuziki wa taarab wa Stone Town Zanzibar anapendana na rubani wa meli za kimataifa, lakini siri ya familia inatishia kuwatenganisha." else "A passionate musician in historic Stone Town falls in love with a foreign ship captain against the backdrop of ocean sunset festivals."
            "fantasy_magic" -> if (isSwahili) "Mchawi kijana anapanda kilele cha Mlima Kilimanjaro kuamsha joka la theluji ili kuleta mvua kwenye bonde lililokauka." else "A young spellcaster ascends a frozen volcanic mountain peak to awaken the slumbering frost dragon and restore life to the valley."
            "western_outlaw" -> if (isSwahili) "Mpanda farasi aliyepoteza familia yake anafika mji wa jangwani kulipiza kisasi dhidi ya genge la majambazi watano." else "A lone gunslinger rides into a lawless frontier town seeking retribution against the notorious outlaw gang."
            "custom_genre" -> if (isSwahili) "Sinema ya kipekee: Eleza au taja wazo lolote la movie - sayansi, mapenzi, vita, vituko au hadithi ya maisha!" else "Custom movie vision: Dictate or describe any movie plot idea in any genre you imagine."
            else -> if (isSwahili) "Kikundi cha watafiti kinapata chombo cha ajabu katikati ya Hifadhi ya Serengeti chenye ramani ya nyota za mbali." else "A team of explorers discovers an ancient celestial beacon hidden deep inside the wilderness."
        }
    }
}
