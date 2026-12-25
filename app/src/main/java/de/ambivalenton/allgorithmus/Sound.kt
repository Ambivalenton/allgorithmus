package de.ambivalenton.allgorithmus

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.*
import android.media.*
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.animation.doOnEnd
import androidx.lifecycle.compose.LifecycleResumeEffect

enum class CueRole { UI, HIT, MISS, RESULT, REJECT }

enum class Cue(val resource:Int,val role:CueRole=CueRole.UI) {
    HIT_A(R.raw.hit_a,CueRole.HIT), HIT_B(R.raw.hit_b,CueRole.HIT), HIT_C(R.raw.hit_c,CueRole.HIT),
    HIT_D(R.raw.hit_d,CueRole.HIT), HIT_E(R.raw.hit_e,CueRole.HIT), HIT_F(R.raw.hit_f,CueRole.HIT),
    HIT_G(R.raw.hit_g,CueRole.HIT), HIT_H(R.raw.hit_h,CueRole.HIT), HIT_I(R.raw.hit_i,CueRole.HIT),
    HIT_J(R.raw.hit_j,CueRole.HIT), HIT_K(R.raw.hit_k,CueRole.HIT), HIT_L(R.raw.hit_l,CueRole.HIT),
    HIT_M(R.raw.hit_m,CueRole.HIT), HIT_N(R.raw.hit_n,CueRole.HIT), HIT_O(R.raw.hit_o,CueRole.HIT),
    HIT_P(R.raw.hit_p,CueRole.HIT), LEARN(R.raw.again,CueRole.MISS), AGAIN_B(R.raw.again_b,CueRole.MISS),
    AGAIN_C(R.raw.again_c,CueRole.MISS), AGAIN_D(R.raw.again_d,CueRole.MISS), AGAIN_E(R.raw.again_e,CueRole.MISS),
    AGAIN_F(R.raw.again_f,CueRole.MISS), AGAIN_G(R.raw.again_g,CueRole.MISS), AGAIN_H(R.raw.again_h,CueRole.MISS),
    AGAIN_I(R.raw.again_i,CueRole.MISS), AGAIN_J(R.raw.again_j,CueRole.MISS), AGAIN_K(R.raw.again_k,CueRole.MISS),
    AGAIN_L(R.raw.again_l,CueRole.MISS), AGAIN_M(R.raw.again_m,CueRole.MISS), AGAIN_N(R.raw.again_n,CueRole.MISS),
    TAP(R.raw.touch), OPEN(R.raw.unfold), CLOSE(R.raw.fold),
    PAGE_NEXT(R.raw.page_next), PAGE_BACK(R.raw.page_back), CHOOSE(R.raw.choose),
    UNCHOOSE(R.raw.unchoose), HINT(R.raw.hint), BOOKMARK(R.raw.bookmark),
    CLOCK(R.raw.clock), SKIP_CARD(R.raw.skip_card), WRITE_KEY(R.raw.write_key),
    ERASE_KEY(R.raw.erase_key), BINARY(R.raw.binary), BUY(R.raw.purchase),
    SELL(R.raw.sell), LOOT(R.raw.loot), UPGRADE(R.raw.upgrade),
    GRAB(R.raw.grab), INSTALL(R.raw.install), TOOL_USE(R.raw.tool_use),
    CARD_PICK(R.raw.card_pick), CARD_PLAY(R.raw.card_play), SWAP(R.raw.swap),
    REROLL(R.raw.reroll), PACK(R.raw.pack), START(R.raw.launch),
    JUMP(R.raw.jump), PLANET(R.raw.planet), MOON(R.raw.moon),
    SUN(R.raw.sun), SHOP(R.raw.shop), LUNA(R.raw.luna),
    BIT(R.raw.bit), VEGA(R.raw.vega), NOVA(R.raw.nova),
    KERNEL(R.raw.kernel), PIXEL(R.raw.pixel), OTTA(R.raw.otta),
    IGNITE(R.raw.ignite), COUNT_UP(R.raw.count_up), SPARK(R.raw.spark),
    LINK(R.raw.link), TARGET_HIT(R.raw.target_hit,CueRole.RESULT), DAY(R.raw.star_day,CueRole.RESULT),
    SOLVED(R.raw.solved,CueRole.RESULT), SUNRISE(R.raw.sunrise,CueRole.RESULT), SETBACK(R.raw.setback,CueRole.REJECT)
}

internal val Pilot.signature get()=when(this) {
    Pilot.LUNA->Cue.LUNA
    Pilot.BIT->Cue.BIT
    Pilot.VEGA->Cue.VEGA
    Pilot.NOVA->Cue.NOVA
    Pilot.KERNEL->Cue.KERNEL
    Pilot.PIXEL->Cue.PIXEL
    Pilot.OTTA->Cue.OTTA
}

// Ordered like the charts in tools/encounters.py. The release check compares all three lists.
private val battles=intArrayOf(
    R.raw.rival_00,R.raw.rival_01,R.raw.rival_02,R.raw.rival_03,R.raw.rival_04,R.raw.rival_05,
    R.raw.rival_06,R.raw.rival_07,R.raw.rival_08,R.raw.rival_09,R.raw.rival_10,R.raw.rival_11,
    R.raw.rival_12,R.raw.rival_13,R.raw.rival_14,R.raw.rival_15,R.raw.rival_16,R.raw.rival_17,
    R.raw.rival_18,R.raw.rival_19,R.raw.rival_20,R.raw.rival_21,R.raw.rival_22,R.raw.rival_23,
    R.raw.rival_24,R.raw.rival_25,R.raw.rival_26,R.raw.rival_27,R.raw.rival_28,R.raw.rival_29,
    R.raw.rival_30,R.raw.rival_31
)
internal fun musicFor(index:Int)=battles.getOrNull(index) ?: R.raw.orbit_music

/** How loud the two tracks of the story are against each other. */
private const val STORY_MUSIC=.80f
private const val STORY_EFFECTS=.62f

/** Draw each variation once per bag, with no repeat where two shuffles meet. */
internal class AnswerSounds(private val random:kotlin.random.Random=kotlin.random.Random.Default) {
    private inner class Bag(role:CueRole) {
        private val cues=Cue.entries.filter { it.role==role }.toMutableList()
        private var position=cues.size
        private var previous:Cue?=null
        fun next():Cue {
            if(position==cues.size) {
                cues.shuffle(random)
                if(cues.first()==previous)java.util.Collections.swap(cues,0,random.nextInt(1,cues.size))
                position=0
            }
            return cues[position++].also { previous=it }
        }
    }
    private val wins=Bag(CueRole.HIT)
    private val misses=Bag(CueRole.MISS)
    fun next(correct:Boolean)=(if(correct)wins else misses).next()
}

val LocalSound=staticCompositionLocalOf<SoundDeck> { error("Kein Audiokontext") }

/** Activity-bound audio. Music never starts before a user opts in and Android grants focus. */
class SoundDeck(private val view:View) {
    private val context=view.context
    private val prefs=context.getSharedPreferences("sound",Context.MODE_PRIVATE)
    var effects by mutableStateOf(prefs.getBoolean("effects",true))
        private set
    var music by mutableStateOf(prefs.getBoolean("music",false))
        private set
    var touch by mutableStateOf(prefs.getBoolean("touch",true))
        private set
    private val manager=context.getSystemService(AudioManager::class.java)
    private val attributes=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private var pool:SoundPool?=null
    private var clips=emptyMap<Cue,Int>()
    private val answers=AnswerSounds()
    private class Song(val file:Int) {
        val player=MediaPlayer()
        var ready=false
        var gain=0f
        fun release() {
            player.setOnPreparedListener(null)
            player.setOnErrorListener(null)
            player.release()
        }
    }
    private var track:Song?=null
    private var incoming:Song?=null
    private var fade:ValueAnimator?=null
    private var duck:ValueAnimator?=null
    private var backing=1f
    var themeIndex by mutableIntStateOf(-1)
        private set
    private var preview:Int?=null
    internal val resource get()=musicFor(preview ?: themeIndex)
    private var orbitPosition=0

    fun selectTheme(index:Int) {
        val previous=resource
        themeIndex=if(index in battles.indices)index else -1
        if(previous!=resource)startTrack()
    }
    /** Does not alter the flight, preferences or the destination of a return from Settings. */
    internal fun previewTheme(index:Int?) {
        val previous=resource
        preview=index
        if(previous!=resource)startTrack()
    }
    private fun cancelFade() {
        fade?.removeAllListeners()
        fade?.cancel()
        fade=null
    }
    private fun Song.level(value:Float=gain) {
        gain=value
        if(ready) {
            val volume=.28f*value*backing
            player.setVolume(volume,volume)
        }
    }
    /** The answer stays in front of both sides of a transition. Never change system volume. */
    private fun duckMusic() {
        if(track==null && incoming==null)return
        duck?.cancel()
        duck=ValueAnimator.ofFloat(backing,.51f,.51f,.72f,1f).apply {
            duration=760
            interpolator=android.view.animation.LinearInterpolator()
            addUpdateListener {
                backing=it.animatedValue as Float
                track?.level()
                incoming?.level()
            }
            start()
        }
    }
    /** Start the fade only when the decoder for the new song is ready. */
    private fun blend(next:Song) {
        cancelFade()
        val previous=track
        val from=previous?.gain ?: 0f
        val initial=next.gain
        val animation=ValueAnimator.ofFloat(0f,1f)
        fade=animation
        animation.duration=if(previous==null)720 else 940
        animation.addUpdateListener {
            val t=it.animatedValue as Float
            if(previous!==next)previous?.level(from*kotlin.math.sqrt(1f-t))
            next.level(initial+(1f-initial)*kotlin.math.sqrt(t))
        }
        animation.doOnEnd {
            if(previous!==next)previous?.let { retire(it) }
            track=next
            incoming=null
            fade=null
        }
        animation.start()
    }
    private fun retire(song:Song) {
        if(song.file==R.raw.orbit_music && song.ready) {
            orbitPosition=runCatching { song.player.currentPosition }.getOrDefault(0)
        }
        song.release()
    }
    private var resumed=false
    private var granted=false
    private var muted=false
    private var registered=false
    private val headphones=object:BroadcastReceiver() {
        override fun onReceive(ctx:Context,intent:Intent) {
            if(intent.action==AudioManager.ACTION_AUDIO_BECOMING_NOISY){muted=true;pool?.autoPause();dropStory();stopTrack()}
        }
    }
    private val focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes).setOnAudioFocusChangeListener { change->
            when(change) {
                AudioManager.AUDIOFOCUS_GAIN->{
                    if(!resumed || muted)return@setOnAudioFocusChangeListener
                    granted=true
                    if(music)for(song in listOfNotNull(track,incoming))if(song.ready)song.player.start()
                    // The picture went on without sound, so it says itself where to come in.
                    if(storyOpen && storyAsked!=null)stage++
                }
                AudioManager.AUDIOFOCUS_LOSS->{ muted=true;pool?.autoPause();dropStory();stopTrack() }
                else->{
                    granted=false
                    for(song in listOfNotNull(track,incoming))if(song.ready)song.player.pauseQuietly()
                    if(storyOpen)storyAsked=storyAt() ?: 0f
                    for(p in film)p.pauseQuietly()
                    pool?.autoPause()
                }
            }
        }.build()

    private fun load(preview:Boolean=false) {
        if(pool!=null || !effects)return
        val sounds=SoundPool.Builder().setMaxStreams(4).setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
        pool=sounds
        // Loading is asynchronous. Wait for the confirmation clip the first time effects are enabled.
        if(preview)sounds.setOnLoadCompleteListener { source,id,status->
            if(source===pool && id==clips[Cue.HIT_A]) {
                source.setOnLoadCompleteListener(null)
                if(status==0 && effects)cue(Cue.HIT_A,haptic=false)
            }
        }
        clips=Cue.entries.associateWith {sounds.load(context,it.resource,1)}
    }
    private val vibrator:Vibrator?=try {
        if(Build.VERSION.SDK_INT>=31)context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    } catch(_:Exception) { null }
    /** Phones with a good actuator play single primitives at a chosen strength; others get the system haptics. */
    private val primitives:Set<Int> = try {
        if(Build.VERSION.SDK_INT>=30 && vibrator?.hasVibrator()==true) buildSet {
            val wanted=intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK,VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
            val support=vibrator.arePrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_CLICK,VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
            for(i in wanted.indices)if(support[i])add(wanted[i])
        } else emptySet()
    } catch(_:Exception) { emptySet() }
    /** The system switch for touch feedback counts too, also for our own patterns. */
    private fun systemTouch()=try { Settings.System.getInt(context.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,1)!=0 } catch(_:Exception) { true }
    /** Plays a pattern of primitives (kind, strength, delay in ms); false sends the caller to the system haptics. */
    private fun play(vararg parts:Triple<Int,Float,Int>):Boolean=systemTouch() && compose(parts.toList())
    /** The actuator itself. Tests listen in here; phones without these primitives answer false. */
    internal var compose:(List<Triple<Int,Float,Int>>)->Boolean={ parts->
        if(Build.VERSION.SDK_INT<30 || parts.any { it.first !in primitives })false else try {
            val composition=VibrationEffect.startComposition()
            for((primitive,scale,delay) in parts)composition.addPrimitive(primitive,scale.coerceIn(0f,1f),delay)
            val effect=composition.compose()
            if(Build.VERSION.SDK_INT>=33)vibrator!!.vibrate(effect,VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
            else @Suppress("DEPRECATION") vibrator!!.vibrate(effect,AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
            true
        } catch(_:Exception) { false }
    }
    /**
     * One step of a count: [strength] grows from 0 to 1 while a cascade climbs, [heavy] marks a multiplier.
     * Without rich haptics the phone ticks with its own feedback.
     */
    // The primitive ids are compile-time constants; play() only hands them to the vibrator from Android 11 on.
    @SuppressLint("InlinedApi")
    fun tick(strength:Float,heavy:Boolean=false) {
        if(!resumed || !touch)return
        val primitive=if(heavy)VibrationEffect.Composition.PRIMITIVE_CLICK else VibrationEffect.Composition.PRIMITIVE_TICK
        if(!play(Triple(primitive,.15f+.85f*strength,0)))
            view.performHapticFeedback(if(heavy)HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK)
    }
    /** A switch flips: the system's own toggle feel where it has one. Haptics only, no sound. */
    fun flip(on:Boolean) {
        if(!resumed || !touch)return
        view.performHapticFeedback(when {
            Build.VERSION.SDK_INT>=34->if(on)HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
            else->if(on)HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
        })
    }
    /** A notch: sliders, steppers and reordering tick once per step they pass. */
    fun notch(strength:Float=.35f)=tick(strength)
    /** The thrust lands on the gauge: a firm double knock, with a rising swell when the target falls. */
    @SuppressLint("InlinedApi")
    fun land(win:Boolean) {
        if(!resumed || !touch)return
        val click=VibrationEffect.Composition.PRIMITIVE_CLICK
        val done=if(win)play(Triple(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,.7f,0),Triple(click,1f,30),Triple(click,.6f,90))
            else play(Triple(click,.9f,0),Triple(click,.45f,70))
        if(!done)view.performHapticFeedback(if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    }
    fun answer(correct:Boolean,haptic:Boolean=true)=cue(answers.next(correct),haptic)

    /** One cadence per game, independent of animated reward chips and reduced motion. */
    @SuppressLint("InlinedApi")
    fun finishGame(won:Boolean) {
        if(!resumed)return
        if(!won) {
            cue(Cue.SETBACK)
            return
        }
        cue(Cue.SOLVED,haptic=false)
        if(!touch || !systemTouch())return
        val click=VibrationEffect.Composition.PRIMITIVE_CLICK
        val rise=VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
        val pattern=listOf(Triple(click,.36f,0),Triple(click,.58f,78),Triple(rise,.8f,76),Triple(click,.9f,95))
        if(!compose(pattern) && !compose(listOf(Triple(click,.45f,0),Triple(click,.92f,145))))
            view.performHapticFeedback(if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    }

    /** A pentatonic climb as modules fire. Do not duplicate the separate haptics of the cascade. */
    fun countStep(index:Int,total:Int,heavy:Boolean) {
        val step=(index*countRates.lastIndex/(total-1).coerceAtLeast(1)).coerceIn(countRates.indices)
        cue(if(heavy)Cue.SPARK else Cue.COUNT_UP,haptic=false,rate=countRates[step])
    }
    private val countRates=floatArrayOf(.75f,.842f,.944f,1.124f,1.262f,1.5f)

    /** Sound and, unless [haptic] is off, the matching system haptics of an event. */
    fun cue(event:Cue,haptic:Boolean=true,rate:Float=1f) {
        if(!resumed)return
        val reject=event.role==CueRole.MISS || event.role==CueRole.REJECT
        val important=event.role!=CueRole.UI
        if(touch && haptic && event!=Cue.SPARK) {
            val kind=when {
                reject->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.REJECT else HapticFeedbackConstants.CLOCK_TICK
                event==Cue.START || event==Cue.BUY->HapticFeedbackConstants.VIRTUAL_KEY
                !important->HapticFeedbackConstants.KEYBOARD_TAP
                else->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(kind)
        }
        if(!effects || muted || (music && !granted) || storyOpen)return
        val clip=clips[event] ?: return
        val stream=pool?.play(clip,.75f,.75f,if(important)3 else 1,0,rate.coerceIn(.5f,2f)) ?: 0
        if(stream!=0 && important)duckMusic()
    }

    private fun startTrack() {
        if(!resumed || !music || muted || storyOpen || film.isNotEmpty())return
        if(incoming?.file==resource)return
        cancelFade()
        // A fast back gesture may return to the still-playing song before the fade is over.
        incoming?.release()
        incoming=null
        track?.takeIf { it.file==resource }?.let { blend(it);return }
        if(track==null && !granted) {
            granted=manager?.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if(!granted)return
        }
        try {
            val next=Song(resource)
            incoming=next
            val player=next.player
            player.setAudioAttributes(attributes)
            context.resources.openRawResourceFd(next.file).use {
                player.setDataSource(it.fileDescriptor,it.startOffset,it.length)
            }
            player.isLooping=true
            player.setVolume(0f,0f)
            player.setOnErrorListener { playing,_,_->
                if(playing===track?.player || playing===incoming?.player)stopTrack()
                true
            }
            player.setOnPreparedListener {
                if(incoming===next) {
                    next.ready=true
                    if(next.file==R.raw.orbit_music && orbitPosition>0)it.seekTo(orbitPosition)
                    if(resumed && granted && music && !muted)it.start()
                    blend(next)
                }
            }
            player.prepareAsync()
        } catch (_:Exception) {stopTrack()}
    }
    private fun stopTrack() {
        cancelFade()
        duck?.cancel()
        duck=null
        backing=1f
        val active=track!=null || incoming!=null
        track?.let { retire(it) }
        track=null
        incoming?.release()
        incoming=null
        if(active || granted)manager?.abandonAudioFocusRequest(focus)
        granted=false
    }
    // ---- the sound of the story ----
    /** Music and effects of the story, each in a player of its own on the same clock. */
    private var film=emptyList<MediaPlayer>()
    private var louds=emptyList<Float>()
    private var filmReady=0
    private var filmFade:ValueAnimator?=null
    private var storyOpen=false
    /** Where the story was when something interrupted it, or where it is to begin once the players are ready. */
    private var storyAsked:Float?=null
    /** Counts up when the sound has to be set up anew, so the story starts it again at its place. */
    var stage by mutableIntStateOf(0)
        private set
    /** The picture may begin: everything that is to be heard is loaded, or there is nothing to hear. */
    var storyReady by mutableStateOf(true)
        private set
    /** What the story plays, with its loudness. It follows the two switches and nothing else: music off means no music here either. */
    internal fun score(moving:Boolean)=buildList {
        if(music)add(R.raw.story_music to STORY_MUSIC)
        if(effects && moving)add(R.raw.story_effects to STORY_EFFECTS)
    }
    private var withEffects=true
    fun openStory(moving:Boolean) {
        if(storyOpen)return
        storyOpen=true;withEffects=moving
        if(resumed)loadStory()
    }
    private fun loadStory() {
        dropStory()
        stopTrack()
        if(muted)return
        val files=score(withEffects)
        louds=files.map { it.second }
        if(files.isEmpty())return
        granted=manager?.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if(!granted)return
        filmReady=0
        storyReady=false
        try {
            for((file,loud) in files) {
                val player=MediaPlayer()
                film=film+player
                player.setAudioAttributes(attributes)
                context.resources.openRawResourceFd(file).use { player.setDataSource(it.fileDescriptor,it.startOffset,it.length) }
                player.setVolume(loud,loud)
                player.setOnErrorListener { _,_,_->dropStory();true }
                player.setOnPreparedListener { if(it in film && ++filmReady==film.size) { storyReady=true;storyAsked?.let { at->playStory(at) } } }
                player.prepareAsync()
            }
        } catch(_:Exception) { dropStory() }
    }
    /** Plays from [at] seconds on. A jump comes in softly instead of with a click. */
    fun playStory(at:Float) {
        storyAsked=at
        if(film.isEmpty() || !storyReady || !granted || !resumed)return
        storyAsked=null
        try {
            fadeStory(0f,1f,if(at<.1f)1 else 240)
            for(p in film) {
                p.seekTo((at*1000).toLong(),MediaPlayer.SEEK_CLOSEST)
                p.start()
            }
        } catch(_:IllegalStateException) { dropStory() }
    }
    /** The second that is being heard, or null while there is silence. */
    fun storyAt():Float?=try { film.firstOrNull()?.takeIf { storyReady && it.isPlaying }?.let { it.currentPosition/1000f } } catch(_:IllegalStateException) { null }
    private fun MediaPlayer.pauseQuietly() { try { if(isPlaying)pause() } catch(_:IllegalStateException) {} }
    private fun fadeStory(from:Float,to:Float,millis:Long,done:()->Unit={}) {
        filmFade?.removeAllListeners();filmFade?.cancel()
        val players=film
        val louds=louds
        val animation=ValueAnimator.ofFloat(from,to)
        filmFade=animation
        animation.duration=millis
        animation.addUpdateListener { step->for((i,p) in players.withIndex()) { val v=louds[i]*(step.animatedValue as Float);p.setVolume(v,v) } }
        animation.doOnEnd { filmFade=null;done() }
        animation.start()
    }
    /** Fades out, and the music of the orbit takes over if it is wanted. */
    fun closeStory() {
        if(!storyOpen)return
        storyOpen=false;storyAsked=null
        if(film.isEmpty() || !storyReady){ dropStory();startTrack();return }
        try { fadeStory(1f,0f,650) { dropStory();startTrack() } } catch(_:IllegalStateException) { dropStory();startTrack() }
    }
    private fun dropStory() {
        filmFade?.removeAllListeners();filmFade?.cancel();filmFade=null
        val old=film
        film=emptyList()
        storyReady=true
        for(p in old) { p.setOnPreparedListener(null);p.setOnErrorListener(null);p.release() }
        if(old.isNotEmpty() && track==null){ manager?.abandonAudioFocusRequest(focus);granted=false }
    }
    fun enter() {
        resumed=true;muted=false
        if(!registered) {
            ContextCompat.registerReceiver(context,headphones,IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),ContextCompat.RECEIVER_NOT_EXPORTED)
            registered=true
        }
        load()
        if(storyOpen) { loadStory();stage++ } else startTrack()
    }
    fun leave() {
        resumed=false
        dropStory()
        stopTrack()
        pool?.autoPause()
        if(registered){context.unregisterReceiver(headphones);registered=false}
    }
    fun dispose(){leave();pool?.release();pool=null}
    fun setEffectsOn(on:Boolean) {
        effects=on
        prefs.edit { putBoolean("effects",on) }
        if(on) {
            muted=false
            if(pool==null)load(preview=true) else cue(Cue.HIT_A,haptic=false)
        } else pool?.autoPause()
    }
    fun setTouchOn(on:Boolean) {
        touch=on;prefs.edit { putBoolean("touch",on) }
        if(on)cue(Cue.TAP)
    }
    fun setMusicOn(on:Boolean) {
        music=on;muted=false
        prefs.edit { putBoolean("music",on) }
        if(on)startTrack() else stopTrack()
    }
}

@Composable fun SoundEnvironment(content:@Composable ()->Unit) {
    val view=LocalView.current
    val deck=remember(view){SoundDeck(view)}
    LifecycleResumeEffect(deck) {
        deck.enter()
        onPauseOrDispose {deck.leave()}
    }
    DisposableEffect(deck) { onDispose {deck.dispose()} }
    CompositionLocalProvider(LocalSound provides deck,content=content)
}
@Composable fun AudioOptions() {
    val fx=LocalSound.current
    Toggle("Effekttöne",fx.effects,update=fx::setEffectsOn)
    Toggle("Haptik",fx.touch,update=fx::setTouchOn)
    Toggle("Musik",fx.music,"Intro, 7/4-Thema und eigene Musik für jede Sonne",fx::setMusicOn)
}
