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

enum class Cue(val resource:Int) {
    HIT_A(R.raw.hit_a), HIT_B(R.raw.hit_b), HIT_C(R.raw.hit_c), HIT_D(R.raw.hit_d), HIT_E(R.raw.hit_e), HIT_F(R.raw.hit_f),
    LEARN(R.raw.again), AGAIN_B(R.raw.again_b), AGAIN_C(R.raw.again_c), AGAIN_D(R.raw.again_d), AGAIN_E(R.raw.again_e),
    TAP(R.raw.touch), BUY(R.raw.purchase), DAY(R.raw.star_day), START(R.raw.launch), SPARK(R.raw.spark),
    SOLVED(R.raw.solved), OPEN(R.raw.unfold), CLOSE(R.raw.fold), LINK(R.raw.link)
}

/** How loud the two tracks of the story are against each other. */
private const val STORY_MUSIC=.80f
private const val STORY_EFFECTS=.62f

/** Independent rotations keep a long run of either outcome varied, including across screens. */
internal class AnswerSounds {
    private val wins=listOf(Cue.HIT_A,Cue.HIT_B,Cue.HIT_C,Cue.HIT_D,Cue.HIT_E,Cue.HIT_F)
    private val misses=listOf(Cue.LEARN,Cue.AGAIN_B,Cue.AGAIN_C,Cue.AGAIN_D,Cue.AGAIN_E)
    private var win=0
    private var miss=0
    fun next(correct:Boolean):Cue {
        if(correct) {
            val sound=wins[win]
            win=(win+1)%wins.size
            return sound
        }
        val sound=misses[miss]
        miss=(miss+1)%misses.size
        return sound
    }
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
    private var track:MediaPlayer?=null
    private var fade:ValueAnimator?=null
    private var volume=0f
    private val battles=intArrayOf(
        R.raw.rival_00,R.raw.rival_01,R.raw.rival_02,R.raw.rival_03,R.raw.rival_04,R.raw.rival_05,
        R.raw.rival_06,R.raw.rival_07,R.raw.rival_08,R.raw.rival_09,R.raw.rival_10,R.raw.rival_11,
        R.raw.rival_12,R.raw.rival_13,R.raw.rival_14,R.raw.rival_15,R.raw.rival_16,R.raw.rival_17,
        R.raw.rival_18,R.raw.rival_19,R.raw.rival_20,R.raw.rival_21,R.raw.rival_22,R.raw.rival_23,
        R.raw.rival_24,R.raw.rival_25,R.raw.rival_26,R.raw.rival_27,R.raw.rival_28,R.raw.rival_29,
        R.raw.rival_30,R.raw.rival_31
    )
    private var resource=R.raw.orbit_music
    fun selectTheme(index:Int) {
        val next=battles.getOrNull(index) ?: R.raw.orbit_music
        if(next==resource)return
        resource=next
        fun switch() {
            stopTrack()
            startTrack()
        }
        if(prepared && granted)fadeTo(0f,360) { switch() } else switch()
    }

    private fun cancelFade() {
        fade?.removeAllListeners()
        fade?.cancel()
        fade=null
    }

    private fun fadeTo(target:Float,millis:Long,done:()->Unit={}) {
        cancelFade()
        val animation=ValueAnimator.ofFloat(volume,target)
        fade=animation
        animation.duration=millis
        animation.addUpdateListener {
            volume=it.animatedValue as Float
            track?.setVolume(volume,volume)
        }
        animation.doOnEnd { fade=null;done() }
        animation.start()
    }
    private var prepared=false
    private var resumed=false
    private var granted=false
    private var muted=false
    private var registered=false
    private val headphones=object:BroadcastReceiver() {
        override fun onReceive(ctx:Context,intent:Intent) {
            if(intent.action==AudioManager.ACTION_AUDIO_BECOMING_NOISY){muted=true;dropStory();stopTrack()}
        }
    }
    private val focus=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes).setOnAudioFocusChangeListener { change->
            when(change) {
                AudioManager.AUDIOFOCUS_GAIN->{
                    granted=true
                    if(prepared && resumed && music && !muted)track?.start()
                    // The picture went on without sound, so it says itself where to come in.
                    if(storyOpen && storyAsked!=null)stage++
                }
                AudioManager.AUDIOFOCUS_LOSS->{ muted=true;dropStory();stopTrack() }
                else->{granted=false;if(prepared)track?.pause();if(storyOpen)storyAsked=storyAt() ?: 0f;for(p in film)p.pauseQuietly()}
            }
        }.build()

    private fun load() {
        if(pool!=null || !effects)return
        val sounds=SoundPool.Builder().setMaxStreams(4).setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
        pool=sounds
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
            answer(false)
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

    /** Sound and, unless [haptic] is off, the matching system haptics of an event. */
    fun cue(event:Cue,haptic:Boolean=true) {
        if(!resumed)return
        if(touch && haptic && event!=Cue.SPARK) {
            val kind=when(event) {
                // A wrong answer gets its own short double buzz where the phone knows it.
                Cue.LEARN,Cue.AGAIN_B,Cue.AGAIN_C,Cue.AGAIN_D,Cue.AGAIN_E->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.REJECT else HapticFeedbackConstants.CLOCK_TICK
                Cue.TAP,Cue.OPEN,Cue.LINK->HapticFeedbackConstants.KEYBOARD_TAP
                Cue.START,Cue.BUY->HapticFeedbackConstants.VIRTUAL_KEY
                else->if(Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(kind)
        }
        if(effects && !muted && (!music || granted))clips[event]?.let {pool?.play(it,.75f,.75f,1,0,1f)}
    }
    private fun startTrack() {
        if(!resumed || !music || muted || track!=null || storyOpen)return
        granted=manager?.requestAudioFocus(focus)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if(!granted)return
        try {
            val player=MediaPlayer()
            track=player
            player.setAudioAttributes(attributes)
            context.resources.openRawResourceFd(resource).use {
                player.setDataSource(it.fileDescriptor,it.startOffset,it.length)
            }
            player.isLooping=true
            volume=0f
            player.setVolume(0f,0f)
            player.setOnErrorListener { playing,_,_-> if(track===playing)stopTrack();true }
            player.setOnPreparedListener {
                if(it===track) {
                    prepared=true
                    if(resumed && granted && music && !muted)it.start()
                    fadeTo(.30f,820)
                }
            }
            player.prepareAsync()
        } catch (_:Exception) {stopTrack()}
    }
    private fun stopTrack() {
        cancelFade()
        val old=track
        track=null
        prepared=false
        if(old!=null) {
            old.setOnPreparedListener(null)
            old.release()
        }
        if(old!=null || granted)manager?.abandonAudioFocusRequest(focus)
        granted=false
    }
    // ---- the sound of the story ----
    /** Music and effects of the story, each in a player of its own on the same clock. */
    private var film=emptyList<MediaPlayer>()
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
    /**
     * The story brings its own music. Whoever switched music on or off keeps that choice. Whoever never touched the
     * switch hears it with the effects, unless the phone is set to silent.
     */
    private fun scored()=music || effects && !prefs.contains("music") && manager?.ringerMode==AudioManager.RINGER_MODE_NORMAL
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
        val files=buildList {
            if(scored())add(R.raw.story_music to STORY_MUSIC)
            if(effects && withEffects)add(R.raw.story_effects to STORY_EFFECTS)
        }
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
        val louds=if(players.size==2)listOf(STORY_MUSIC,STORY_EFFECTS) else listOf(if(scored())STORY_MUSIC else STORY_EFFECTS)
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
        if(on){muted=false;load();cue(Cue.HIT_A)} else pool?.autoPause()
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
    Toggle("Musik",fx.music,"Sternenpost und 32 Kampfstücke",fx::setMusicOn)
}
