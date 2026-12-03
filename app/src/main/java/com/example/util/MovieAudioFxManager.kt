package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class AudioFxItem(
    val id: String,
    val name: String,
    val swahiliName: String,
    val category: String,
    val iconEmoji: String,
    val description: String,
    val durationSeconds: Float = 1.5f
)

data class VoiceFilterItem(
    val id: String,
    val name: String,
    val swahiliName: String,
    val iconEmoji: String,
    val pitchMultiplier: Float,
    val description: String
)

class MovieAudioFxManager(private val context: Context) {

    companion object {
        private const val TAG = "MovieAudioFxManager"
        private const val SAMPLE_RATE = 22050

        val ALL_SOUND_EFFECTS = listOf(
            // Cinematic & Impact
            AudioFxItem("boom_impact", "Cinematic Sub Boom", "Mlio wa Kishindo Kikubwa", "Cinematic", "💥", "Deep sub-bass impact drop for dramatic reveals", 1.8f),
            AudioFxItem("brass_horn", "Inception Horn (BRRAAM)", "Pembe ya Kutisha ya Sinema", "Cinematic", "🎺", "Monumental cinematic brass horn blast", 2.2f),
            AudioFxItem("cinema_whoosh", "High Speed Whoosh", "Upepo wa Kasi (Whoosh)", "Cinematic", "⚡", "Fast aerodynamic whoosh for dynamic camera cuts", 0.8f),

            // Action & Combat
            AudioFxItem("explosion_blast", "Massive Explosion & Debris", "Mlipuko Mkubwa wa Bomu", "Action", "🔥", "Thunderous Hollywood explosion shockwave", 2.0f),
            AudioFxItem("gunshot_rapid", "Tactical Gunfire & Reload", "Milio ya Risasi za Kijeshi", "Action", "🔫", "High-velocity gunshots with metallic mechanical reload", 1.2f),
            AudioFxItem("martial_punch", "Heavy Combat Punch", "Pigo zito la Karate / Ngumi", "Action", "🥊", "Exaggerated kung-fu cinematic impact thud", 0.6f),
            AudioFxItem("car_drift", "Tire Screech & Nitro Boost", "Gari Inayoteleza kwa Kasi", "Action", "🏎️", "High speed racing drift and turbo whoosh", 1.6f),

            // Horror & Suspense
            AudioFxItem("creepy_heartbeat", "Ominous Heartbeat", "Mapigo ya Moyo ya Hofu", "Horror", "💓", "Terrifying muffled heartbeat thumping under tension", 2.5f),
            AudioFxItem("horror_shriek", "Dissonant String Shriek", "Kelele ya Kutisha (Suspense)", "Horror", "👻", "Piercing high-pitch psycho violin screech", 1.5f),
            AudioFxItem("thunder_storm", "Thunderclap & Heavy Rain", "Radi na Mvua Kubwa", "Horror", "⛈️", "Deep rolling thunder crackle and pouring rain", 2.5f),

            // Sci-Fi & Cyber
            AudioFxItem("laser_beam", "Plasma Laser Cannon", "Mlio wa Silaha ya Laser", "Sci-Fi", "🛸", "Futuristic laser energy blast frequency dive", 0.9f),
            AudioFxItem("warp_drive", "Hyperspace Warp Engine", "Kasi ya Chombo cha Anga", "Sci-Fi", "🚀", "Deep cosmic engine accelerating into warp speed", 2.2f),
            AudioFxItem("cyber_glitch", "Cybernetic Neural Glitch", "Hitilafu ya Kisayansi (Glitch)", "Sci-Fi", "👾", "Digital matrix data artifact stutter", 0.9f),

            // Drama & Emotional Strings
            AudioFxItem("sad_piano", "Emotional Melancholy Piano", "Kinanda cha Huzuni na Machozi", "Drama", "🎹", "Heartbreaking solo piano melody chord", 2.6f),
            AudioFxItem("victory_fanfare", "Royal Kingdom Fanfare", "Tarumbeta za Kifalme za Ushindi", "Drama", "👑", "Majestic uplifting victory brass fanfare", 2.2f),

            // Atmosphere & Nature
            AudioFxItem("ocean_surf", "Calm Ocean Waves", "Mawimbi ya Bahari", "Atmosphere", "🌊", "Gentle rhythmic surf breaking on tropical shore", 2.5f),
            AudioFxItem("forest_night", "Night Wind & Crickets", "Upepo na Vidudu vya Usiku", "Atmosphere", "🌲", "Eerie serene forest atmosphere", 2.5f),

            // Comedy & Crowd
            AudioFxItem("record_scratch", "Comedy Record Scratch", "Mkwamo wa Diski ya Muziki", "Comedy", "😂", "Hilarious needle scratch stopping the scene dead", 0.8f),
            AudioFxItem("crowd_cheer", "Massive Stadium Applause", "Kelele na Makofi ya Ushangiliaji", "Comedy", "👏", "Loud enthusiastic stadium crowd cheering", 2.2f)
        )

        val ALL_VOICE_FILTERS = listOf(
            VoiceFilterItem("clean_studio", "Studio Crystal Clean", "Sauti Safi ya Studio", "🎙️", 1.0f, "Crisp cinematic clarity with zero distortion"),
            VoiceFilterItem("movie_trailer", "Deep Movie Trailer Voice", "Sauti Nzito ya Sinema (Narrator)", "📢", 0.78f, "Deep booming Hollywood narrator baritone"),
            VoiceFilterItem("robot_cyborg", "Futuristic Cyborg", "Sauti ya Roboti (Cyborg)", "🤖", 1.25f, "Metallic mechanical robotic modulation"),
            VoiceFilterItem("walkie_talkie", "Police Radio Dispatch", "Upepo wa Walkie-Talkie", "📻", 1.15f, "Bandpass tactical radio transmission with static"),
            VoiceFilterItem("cathedral_echo", "Cathedral Reverb", "Mwangwi wa Ukumbi Mkubwa", "🌌", 0.95f, "Spacious orchestral echo and atmospheric reverb"),
            VoiceFilterItem("dark_villain", "Dark Monster / Villain", "Mnyama / Jambazi wa Kutisha", "😈", 0.65f, "Ominous ultra-low pitch villain resonance"),
            VoiceFilterItem("ghost_whisper", "Whispering Ghost", "Minong'ono ya Siri", "💨", 1.1f, "Airy ethereal whisper effect")
        )
    }

    private val scope = CoroutineScope(Dispatchers.Default)
    private var currentPlayingJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null
    private var voicePlayer: MediaPlayer? = null

    private val _currentlyPlayingFxId = MutableStateFlow<String?>(null)
    val currentlyPlayingFxId: StateFlow<String?> = _currentlyPlayingFxId.asStateFlow()

    private val _isPlayingUserVoice = MutableStateFlow(false)
    val isPlayingUserVoice: StateFlow<Boolean> = _isPlayingUserVoice.asStateFlow()

    fun playSoundEffect(fxId: String) {
        stopAllAudio()
        _currentlyPlayingFxId.value = fxId

        currentPlayingJob = scope.launch {
            try {
                val samples = generateSyntheticEffect(fxId)
                playPcmBuffer(samples)
            } catch (e: Exception) {
                Log.e(TAG, "Error synthesizing sound effect: ${e.message}")
            } finally {
                _currentlyPlayingFxId.value = null
            }
        }
    }

    fun playUserVoice(filePath: String, pitchMultiplier: Float = 1.0f) {
        stopAllAudio()
        val file = File(filePath)
        if (!file.exists()) return

        try {
            voicePlayer?.release()
            voicePlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _isPlayingUserVoice.value = false
                    release()
                    voicePlayer = null
                }
                setOnErrorListener { _, _, _ ->
                    _isPlayingUserVoice.value = false
                    release()
                    voicePlayer = null
                    true
                }
                prepare()
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    try {
                        playbackParams = playbackParams.setPitch(pitchMultiplier)
                    } catch (_: Exception) {}
                }
                start()
                _isPlayingUserVoice.value = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play voiceover: ${e.message}")
            _isPlayingUserVoice.value = false
        }
    }

    fun stopAllAudio() {
        currentPlayingJob?.cancel()
        currentPlayingJob = null
        _currentlyPlayingFxId.value = null

        try {
            activeAudioTrack?.stop()
            activeAudioTrack?.release()
        } catch (_: Exception) {}
        activeAudioTrack = null

        try {
            voicePlayer?.stop()
            voicePlayer?.release()
        } catch (_: Exception) {}
        voicePlayer = null
        _isPlayingUserVoice.value = false
    }

    private fun playPcmBuffer(buffer: ShortArray) {
        val minBufferSize = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val trackBufferSize = buffer.size.coerceAtLeast(minBufferSize)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(trackBufferSize * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = track
        track.play()
        track.write(buffer, 0, buffer.size)

        // Wait for buffer to finish playing
        val durationMs = (buffer.size.toDouble() / SAMPLE_RATE * 1000).toLong()
        Thread.sleep(durationMs.coerceAtLeast(100L))

        try {
            track.stop()
            track.release()
        } catch (_: Exception) {}
        if (activeAudioTrack == track) {
            activeAudioTrack = null
        }
    }

    /**
     * Synthesizes crisp, realistic cinematic sound effect audio samples using DSP mathematics.
     */
    private fun generateSyntheticEffect(fxId: String): ShortArray {
        val duration = ALL_SOUND_EFFECTS.find { it.id == fxId }?.durationSeconds ?: 1.5f
        val totalSamples = (SAMPLE_RATE * duration).toInt()
        val buffer = ShortArray(totalSamples)

        when (fxId) {
            "boom_impact" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 80.0 * exp(-t * 2.8) + 38.0
                    val env = exp(-t * 2.2)
                    val sine = sin(2.0 * PI * freq * t)
                    val noise = (Random.nextDouble(-1.0, 1.0) * exp(-t * 12.0) * 0.4)
                    val sample = ((sine * 0.85 + noise) * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "brass_horn" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 55.0 // Low A
                    val env = (1.0 - exp(-t * 15.0)) * exp(-t * 0.8)
                    val harmonic1 = sin(2.0 * PI * freq * t)
                    val harmonic2 = 0.5 * sin(2.0 * PI * freq * 2.0 * t)
                    val harmonic3 = 0.3 * sin(2.0 * PI * freq * 3.0 * t)
                    val sample = ((harmonic1 + harmonic2 + harmonic3) * 0.6 * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "cinema_whoosh" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = (t / duration).coerceIn(0.0, 1.0)
                    val env = sin(PI * progress)
                    val freq = 200.0 + 800.0 * progress
                    val noise = Random.nextDouble(-1.0, 1.0) * 0.5
                    val sweep = sin(2.0 * PI * freq * t) * 0.5
                    val sample = ((sweep + noise) * env * 0.8).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "explosion_blast" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 2.0)
                    val rumbleFreq = 50.0 * exp(-t * 1.5) + 30.0
                    val rumble = sin(2.0 * PI * rumbleFreq * t) * 0.6
                    val noise = Random.nextDouble(-1.0, 1.0) * 0.7
                    val sample = ((rumble + noise) * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "gunshot_rapid" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val shot1 = if (t < 0.4) Random.nextDouble(-1.0, 1.0) * exp(-t * 22.0) else 0.0
                    val shot2 = if (t in 0.45..0.85) Random.nextDouble(-1.0, 1.0) * exp(-(t - 0.45) * 22.0) else 0.0
                    val metallic = if (t > 0.85) sin(2.0 * PI * 1200.0 * t) * exp(-(t - 0.85) * 8.0) * 0.3 else 0.0
                    val sample = (shot1 + shot2 + metallic).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "martial_punch" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 120.0 * exp(-t * 20.0) + 40.0
                    val env = exp(-t * 10.0)
                    val sine = sin(2.0 * PI * freq * t)
                    val thud = Random.nextDouble(-0.5, 0.5) * exp(-t * 30.0)
                    val sample = ((sine * 0.8 + thud) * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "creepy_heartbeat" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val p1 = if (t in 0.1..0.4) sin(2.0 * PI * 55.0 * t) * exp(-(t - 0.1) * 12.0) else 0.0
                    val p2 = if (t in 0.5..0.8) sin(2.0 * PI * 50.0 * t) * exp(-(t - 0.5) * 12.0) * 0.75 else 0.0
                    val p3 = if (t in 1.4..1.7) sin(2.0 * PI * 55.0 * t) * exp(-(t - 1.4) * 12.0) else 0.0
                    val p4 = if (t in 1.8..2.1) sin(2.0 * PI * 50.0 * t) * exp(-(t - 1.8) * 12.0) * 0.75 else 0.0
                    val sample = (p1 + p2 + p3 + p4).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "horror_shriek" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = (1.0 - exp(-t * 8.0)) * exp(-t * 1.2)
                    val f1 = sin(2.0 * PI * 1850.0 * t)
                    val f2 = sin(2.0 * PI * 1960.0 * t) // Dissonant minor second
                    val vibrato = sin(2.0 * PI * 7.0 * t) * 0.2
                    val sample = ((f1 + f2) * 0.45 * (1.0 + vibrato) * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "laser_beam" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 1600.0 * exp(-t * 5.0) + 120.0
                    val env = exp(-t * 3.5)
                    val sine = sin(2.0 * PI * freq * t)
                    val sample = (sine * env * 0.85).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "sad_piano" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 0.85)
                    val chord = sin(2.0 * PI * 220.0 * t) + // A3
                            0.7 * sin(2.0 * PI * 261.63 * t) + // C4
                            0.5 * sin(2.0 * PI * 329.63 * t) // E4
                    val sample = (chord * 0.4 * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "record_scratch" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = t / duration
                    val freq = 400.0 + 900.0 * sin(2.0 * PI * 14.0 * t)
                    val noise = Random.nextDouble(-1.0, 1.0) * 0.4
                    val scratch = sin(2.0 * PI * freq * t) * 0.6
                    val env = if (progress < 0.7) 1.0 else exp(-(progress - 0.7) * 15.0)
                    val sample = ((scratch + noise) * env * 0.8).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            "thunder_storm" -> {
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val crack = if (t in 0.1..0.5) Random.nextDouble(-1.0, 1.0) * exp(-(t - 0.1) * 6.0) else 0.0
                    val rumble = Random.nextDouble(-0.35, 0.35) * exp(-t * 0.6)
                    val sample = (crack * 0.85 + rumble * 0.6).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
            else -> {
                // Default rich cinematic chord
                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 1.2)
                    val s = sin(2.0 * PI * 110.0 * t) * 0.6 + sin(2.0 * PI * 220.0 * t) * 0.4
                    val sample = (s * env).coerceIn(-1.0, 1.0)
                    buffer[i] = (sample * 32767).toInt().toShort()
                }
            }
        }

        return buffer
    }
}
