package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class WordTest {
    private val book by lazy { wordbook(RuntimeEnvironment.getApplication()) }

    @Test fun marksCountRepeatedLettersOnlyAsOftenAsTheyOccur() {
        fun read(guess:String,word:String)=marks(guess,word).joinToString("") { it.name.take(1) }
        check(read("CLOUD","CLOUD")=="RRRRR")
        check(read("DUMPS","CLOUD")=="NNAAA")
        // Both E of the word are in place, so the other three are not in it.
        check(read("EEEEE","MERGE")=="ARAAR")
        check(read("ALARM","KANAL")=="NNNAA")
        check(read("NETTO","TOKEN")=="NNNAN")
        check((1..6).map(::codeScore)==listOf(20,15,10,7,5,3) && codeScore(7)==0)
    }

    @Test fun scoresGrowWithLengthAndRareLettersUpToTwenty() {
        check(wordScore("")==0 && wordScore("LAN")==1 && wordScore("SQL") in 1..3)
        check(wordScore("DATEN")==4 && wordScore("SCRUM")==5 && wordScore("QUELLTEXT")==WORD_TOP)
        if(book.terms.isEmpty())return
        val byLength=book.terms.keys.groupBy { it.length }.mapValues { (_,w)->w.map(::wordScore).average() }
        check((3..8).all { byLength.getValue(it)<byLength.getValue(it+1) }) { "$byLength" }
        // An ordinary word is worth about five, twenty stays a rare find.
        val usual=book.terms.keys.filter { it.length in 5..6 }.map(::wordScore).average()
        check(usual in 4.5..6.5) { "$usual" }
        val peak=book.terms.keys.count { wordScore(it)==WORD_TOP }
        check(peak in 5..book.terms.size/150) { "$peak" }
        check(book.terms.keys.all { wordScore(it) in 1..WORD_TOP })
    }

    @Test fun wordListsAreLargeAndClean() {
        if(book.terms.isEmpty())return
        check(book.codes.map { it.word }.distinct().size>=500 && book.terms.size>=2900)
        check(book.codes.all { it.word.length==CODE_LENGTH && it.word.all { c->c in 'A'..'Z' } && !it.meaning.contains(it.word,true) })
        check(book.codes.groupBy { it.subject }.let { g->Subject.entries.all { g.getValue(it.title).size>=30 } })
        for(word in listOf("ROUTER","SQL","BILANZEN","AZUBI","LÖHNE","FUSSNOTE"))
            check(word in book.terms) { word }
    }

    @Test fun everyRackHoldsManyWordsAndAGoodOne() {
        if(book.terms.isEmpty())return
        val racks=HashSet<String>()
        val sizes=ArrayList<Int>()
        val peaks=ArrayList<Int>()
        for(level in 1..3)for(seed in 1..150) {
            val play=deal(MoonSpec(MoonGame.RACK,level),emptyList(),null,level*1000+seed,book) as RackPlay
            sizes+=play.words.size
            peaks+=play.words.getValue(play.best)
            racks+=play.letters.toList().sorted().joinToString("")
            check(play.letters.length==RACK_SIZE && play.best in play.words && play.words.getValue(play.best)==play.words.values.max())
            check(play.words.size>=3 && play.words.getValue(play.best)>=7) { "$level/$seed $play" }
            for(w in play.words.keys)check(w.toList().groupingBy { it }.eachCount().all { (c,n)->play.letters.count { it==c }>=n }) { "$w ${play.letters}" }
            check(deal(MoonSpec(MoonGame.RACK,level),emptyList(),null,level*1000+seed,book)==play)
        }
        check(racks.size>420) { "${racks.size}" }
        println("Balance Wortwerft: ${racks.size} verschiedene Sätze von 450, im Schnitt ${sizes.average()} Wörter, bestes ${peaks.average()}, 20 möglich in ${peaks.count { it==WORD_TOP }}")
        val words=(1..300).map { (deal(MoonSpec(MoonGame.CODE,1+it%3),emptyList(),Subject.BWL,it,book) as CodePlay).code }
        check(words.map { it.word }.distinct().size>120 && words.count { it.subject=="BWL" }>120)
    }

    @Test fun moonsPayWordGamesByPoints() {
        val base=voyage(5,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L).copy(funds=3,hulls=1)
        val v=(0..200).map { base.copy(stop=it) }.first { it.moonHere.game==MoonGame.RACK }.copy(phase=Phase.MOON,moon=Moon.STATION,orbit=null)
        check(v.moonDone(true,12).let { it.funds==15 && it.hulls==1 } && v.moonDone(true).funds==3+WORD_USUAL && v.moonDone(false).funds==3)
        check(v.moonHere.reward(Moon.STATION)=="bis 20 Funken")
        check(quizGames(emptyList(),3,1,true,MoonGame.CODE).map { it.substringBefore(':') }==listOf("CODE","CODE","CODE"))
    }
}
