@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.tomczyk.quiz

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w660dp-h1190dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AtlasArtTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    // Render the full catalog, including artwork well below the fold of the lazy grid.
    @Test fun portraitsAndVectorIcons() {
        for(items in listOf(false,true)) {
            ui.runOnUiThread {
                ui.activity.setContent {
                    LernTheme(items) {
                        Column(Modifier.fillMaxSize().background(c.surface).padding(horizontal=22.dp,vertical=20.dp),
                            verticalArrangement=Arrangement.SpaceEvenly) {
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))) {
                                Sea(Modifier.matchParentSize(),items)
                                Column(Modifier.padding(21.dp)) {
                                    Text("LERNWELLE    /    WELLENRITT",fontWeight=scoreText,color=lime,letterSpacing=2.sp)
                                    Text(if(items)"108 Joker" else "Crew & Bosse",color=Color.White,fontWeight=scoreText,fontSize=38.sp)
                                }
                                Box(Modifier.align(Alignment.CenterEnd).padding(end=20.dp)) { Portrait(108.dp,Pilot.FINN,if(items)Boss.VORTEX else null,board=!items) }
                            }
                            if(items) {
                                Family.entries.forEach { group ->
                                    Text(group.title,style=type.titleLarge,fontWeight=scoreText,color=c.onSurface)
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                                        Power.entries.filter { it.family==group }.forEach { Badge(it,47.dp) }
                                    }
                                }
                            } else {
                                repeat(9) { row ->
                                    if(row==0 || row==4) Text(if(row==0)"01    ·    20 Figuren" else "02    ·    25 Bosse",
                                        style=type.titleLarge,fontWeight=scoreText,color=c.primary)
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                        repeat(5) { col ->
                                            val i=row*5+col
                                            val hero=Pilot.entries.getOrNull(i)
                                            val b=Boss.entries.getOrNull(i-20)
                                            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                                .background(if(b!=null)c.surfaceContainer else c.primaryContainer).padding(vertical=4.dp),
                                                horizontalAlignment=Alignment.CenterHorizontally) {
                                                Portrait(68.dp,hero?:Pilot.FINN,b)
                                                Text(hero?.title?:requireNotNull(b).title,style=type.labelMedium,
                                                    fontWeight=scoreText,color=ink,maxLines=1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ui.waitForIdle()
            ui.runOnIdle {
                val view=ui.activity.window.decorView
                val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                val folder=File("build/screens").also { it.mkdirs() }
                File(folder,if(items)"Joker.png" else "Atlas.png").outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG,100,it)
                }
                bitmap.recycle()
            }
        }
    }
}
