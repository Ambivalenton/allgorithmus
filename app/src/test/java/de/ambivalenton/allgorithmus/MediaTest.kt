package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Modules look like storage media: one medium per family, all in the same tile, with the name printed where the label
 * would be. Free places are dashed circles. A finger reshapes both, and a click still arrives exactly once.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MediaTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()

    private val samples=listOf("zehnfinger","matrixorganisation","kritischerpfad","crowdfunding","loadbalancer","wissensdatenbank")
        .map { moduleByKey.getValue(it) }
    private fun def(key:String)=moduleByKey.getValue(key)

    private fun stage(look:Look,clicks:()->Unit={}) {
        ui.runOnUiThread {
            ui.activity.setContent {
                val view=LocalView.current
                val deck=remember { SoundDeck(view) }
                CompositionLocalProvider(LocalSound provides deck) {
                    SpaceTheme(look,false) {
                        Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                            for(row in samples.chunked(3))Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                for(d in row)MediumTile(d,Modifier.testTag(d.name).clickable { clicks() })
                            }
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                MediumTile(def("checkliste"),status="noch 2")
                                MediumTile(def("pareto"),status="Rate 4")
                                MediumTile(def("leasing"),off=true)
                                MediumTile(def("backup"),edition=Edition.CHROME,upgrades=3)
                                MediumTile(def("kaizen"),status="im Bau 2")
                            }
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                MediumTile(def("taschenrechner"))
                                repeat(4) { MediumSlot(Modifier.testTag("slot-$it"),seed=it) }
                            }
                            for(f in Format.entries)FormatKey(f,f.ordinal%3)
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
    }

    private fun capture(name:String):Bitmap {
        lateinit var bitmap:Bitmap
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder=File("build/screens-extra").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        return bitmap
    }

    private fun differs(a:Bitmap,b:Bitmap):Int {
        var n=0
        for(y in 0 until a.height step 2)for(x in 0 until a.width step 2)if(a.getPixel(x,y)!=b.getPixel(x,y))n++
        return n
    }

    /** One row per rarity: plain, the four special finishes; below them the levels. All look different at a glance. */
    @Test fun everyFinishHasItsOwnShimmer() {
        val rows=Rarity.entries.map { r->catalog.first { it.rarity==r && it.family==(if(r==Rarity.EPIC)Family.RULE else if(r==Rarity.LEGENDARY)Family.MULTIPLIER else Family.ENERGY) || it.rarity==r } }
        ui.runOnUiThread {
            ui.activity.setContent {
                val view=LocalView.current
                val deck=remember { SoundDeck(view) }
                CompositionLocalProvider(LocalSound provides deck) {
                    SpaceTheme(Look.DARK,false) {
                        Column(Modifier.fillMaxSize().padding(14.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
                            for(d in rows)Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                for(e in Edition.entries)MediumTile(d,Modifier.testTag("${d.rarity}-$e"),edition=e)
                            }
                            for(d in rows.takeLast(2))Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                for(n in listOf(1L,2,3,5,12))MediumTile(d,Modifier.testTag("${d.rarity}-up$n"),upgrades=n,edition=if(n==12L)Edition.CHROME else Edition.NONE)
                            }
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        val all=capture("Modul-Schimmer")
        fun crop(tag:String):Bitmap {
            val b=ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            return Bitmap.createBitmap(all,b.left.toInt(),b.top.toInt(),b.width.toInt(),b.height.toInt())
        }
        for(d in rows)for(a in Edition.entries)for(b in Edition.entries)if(a<b)
            check(differs(crop("${d.rarity}-$a"),crop("${d.rarity}-$b"))>600) { "${d.rarity}: $a und $b sehen gleich aus" }
    }

    /** Every module with its number, as it stands in the shop at the start of a flight. */
    @Test fun everyModuleShowsItsNumber() {
        ui.runOnUiThread {
            ui.activity.setContent {
                val view=LocalView.current
                val deck=remember { SoundDeck(view) }
                CompositionLocalProvider(LocalSound provides deck) {
                    SpaceTheme(Look.DARK,true) {
                        Column(Modifier.fillMaxSize().padding(4.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            for(row in catalog.chunked(9))Row { for(d in row)androidx.compose.foundation.layout.Box(Modifier.size(42.dp,76.dp)) {
                                MediumTile(d,Modifier.wrapContentSize(unbounded=true).scale(.66f)) } }
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        capture("Module-Zahlen")
    }

    /** A module that climbs lights up with arrows, also with reduced motion; every module has climbed once, not twice. */
    @Test fun aClimbingModuleShowsItsBuff() {
        val moment=androidx.compose.runtime.mutableFloatStateOf(0f)
        for(calm in listOf(false,true)) {
            moment.floatValue=0f
            ui.runOnUiThread {
                ui.activity.setContent {
                    val view=LocalView.current
                    val deck=remember { SoundDeck(view) }
                    CompositionLocalProvider(LocalSound provides deck) {
                        SpaceTheme(Look.DARK,calm) {
                            Row(Modifier.padding(32.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                                for(key in listOf("checkliste","vieraugen","raid1","rekursion"))MediumTile(def(key),Modifier.testTag(key),buff={ moment.floatValue })
                            }
                        }
                    }
                }
            }
            ui.waitForIdle()
            val still=capture("Modul-Buff-aus")
            ui.runOnIdle { moment.floatValue=.42f }
            ui.waitForIdle()
            val lit=capture(if(calm)"Modul-Buff-ruhig" else "Modul-Buff")
            check(differs(still,lit)>4000) { "Der Aufstieg ist nicht zu sehen" }
        }
        val before=voyage(7,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(modules=listOf(Owned(1,"checkliste",upgrades=2),Owned(2,"raid1")))
        val after=before.copy(modules=before.modules.map { it.copy(upgrades=it.upgrades+if(it.uid==2)1 else 0) })
        val buffs=Buffs()
        check(buffs.climbed(before).isEmpty() && buffs.climbed(after)==listOf(2) && buffs.climbed(after).isEmpty())
        check(buffs.climbed(before.copy(id="neu")).isEmpty() && buffs.climbed(after.copy(id="neu"))==listOf(2))
    }

    @Test fun everyFamilyHasItsMedium() {
        check(Family.entries.map { it.medium }.toSet().size==Family.entries.size)
        check(Family.MULTIPLIER.medium==Medium.DISC)
        check(def("vieraugen").family.medium==Medium.MICRO && def("tagesgeld").family.medium==Medium.STICK)
        check(Rarity.entries.map { rarityColor(it) }.distinct().size==4)
        // The medium is decoration only: no module name or family title mentions it.
        val words=listOf("CD","Diskette","SD","USB","Stick","Festplatte","Karte")
        for(d in catalog)check(words.none { w-> d.name.split(' ','-').any { it.equals(w,true) } }) { d.name }
        check(moduleByKey.getValue("taschenrechner").label=="Taschenrechner-Modul" && moduleByKey.getValue("kritischerpfad").label=="Kritischer-Pfad-Modul")
        stage(Look.DARK)
        capture("Module-dunkel")
        stage(Look.LIGHT)
        capture("Module-hell")
    }

    /** The same slot must look identical to a freshly composed tile after changing the medium. */
    @Test fun rerollFromUsbToMicroSdReplacesTheContour() {
        val current=androidx.compose.runtime.mutableStateOf(def("tagesgeld"))
        val revision=androidx.compose.runtime.mutableIntStateOf(0)
        ui.runOnUiThread {
            ui.activity.setContent {
                val view=LocalView.current
                val deck=remember { SoundDeck(view) }
                CompositionLocalProvider(LocalSound provides deck) {
                    SpaceTheme(Look.DARK,true) {
                        Column(Modifier.padding(32.dp)) {
                            androidx.compose.runtime.key(revision.intValue) {
                                MediumTile(current.value)
                            }
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        val usb=capture("Rahmen-USB")
        ui.runOnIdle { current.value=def("vieraugen") }
        ui.waitForIdle()
        val changed=capture("Rahmen-microSD")
        ui.runOnIdle { revision.intValue++ }
        ui.waitForIdle()
        val fresh=capture("Rahmen-Referenz")
        check(differs(usb,changed)>500)
        check(differs(changed,fresh)<50) { "Nach dem Wechsel ist noch die alte Kontur sichtbar" }
    }

    @Test fun aFingerReshapesModulesAndSlotsAndClicksArriveOnce() {
        var clicks=0
        stage(Look.DARK) { clicks++ }
        ui.mainClock.autoAdvance=false
        try {
            val still=capture("Module-ruhig")
            for(tag in listOf("Kritischer Pfad","slot-1")) {
                ui.onNodeWithTag(tag).performTouchInput { down(Offset(width*.8f,height*.3f)) }
                ui.mainClock.advanceTimeBy(160)
                val touched=capture("Module-beruehrt-$tag")
                check(differs(still,touched)>200) { "Berührung verändert $tag nicht" }
                ui.onNodeWithTag(tag).performTouchInput { up() }
                ui.mainClock.advanceTimeBy(1200)
            }
        } finally { ui.mainClock.autoAdvance=true }
        ui.onNodeWithTag("Crowdfunding").performClick()
        ui.waitForIdle()
        // One click from the finger that rested on the disc, one from the tap: each arrives exactly once.
        check(clicks==2) { "Klicks: $clicks" }
    }
}
