package de.ambivalenton.allgorithmus

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/*
 * The two word games. Codewort: find a secret word of five letters in six guesses. Wortwerft: build the most
 * valuable technical term from nine letters. Both pay 1 to 20 points, and on a moon every point is a spark.
 */

/** The most a word game pays, and what an ordinary word is worth. */
const val WORD_TOP=20
const val WORD_USUAL=5

/** A secret word of five plain capitals with its subject and a short meaning. */
data class CodeWord(val word:String,val meaning:String,val subject:String) {
    /** The meaning as a line of its own. */
    val clue get()=meaning.replaceFirstChar { it.uppercase() }
}

/** The word lists: secret words, and every accepted term with its meaning, which may be empty. */
class Wordbook(val codes:List<CodeWord> = emptyList(),val terms:Map<String,String> = emptyMap()) {
    private val counted by lazy { terms.keys.map { it to tally(it) } }
    /** Words that can carry a rack: long enough that a good result is always possible. */
    internal val long by lazy { terms.keys.filter { it.length in 7..RACK_SIZE }.groupBy { it.length } }
    /** All accepted words that can be laid with [letters]. */
    fun fits(letters:String):List<String> {
        val have=tally(letters)
        return counted.filter { (word,need)->word.length<=letters.length && need.indices.all { need[it]<=have[it] } }.map { it.first }
    }
    private fun tally(s:String)=IntArray(ALPHABET.length).also { for(c in s) { val i=ALPHABET.indexOf(c);if(i>=0)it[i]++ } }
}
private const val ALPHABET="ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÜ"

/** Whether the lists this word game needs are there. */
internal fun MoonGame.ready(lex:List<Entry>,book:Wordbook)=when(this) {
    MoonGame.CODE->book.codes.isNotEmpty()
    MoonGame.RACK->book.long.size==RACK_SIZE-6
    else->!words || lex.size>=16
}

// ---- Codewort --------------------------------------------------------------------------------

const val CODE_LENGTH=5
const val CODE_GUESSES=6
/** Points by the number of guesses. */
private val codePoints=listOf(20,15,10,7,5,3)
fun codeScore(guesses:Int)=codePoints.getOrElse(guesses-1) { 0 }

/** The meaning shows after [hint] wrong guesses; null means never. */
data class CodePlay(val code:CodeWord,val hint:Int?):Play

enum class Mark { ABSENT, NEAR, RIGHT }
/** The marks of a guess. A letter is marked near only as often as the secret word still holds it elsewhere. */
fun marks(guess:String,word:String):List<Mark> {
    val rest=word.indices.filter { guess[it]!=word[it] }.map { word[it] }.toMutableList()
    return guess.indices.map { i->
        when {
            guess[i]==word[i]->Mark.RIGHT
            rest.remove(guess[i])->Mark.NEAR
            else->Mark.ABSENT
        }
    }
}

/** Half of the words come from [subject], the others from everywhere, so a planet never runs through its list. */
internal fun codePlay(book:Wordbook,subject:Subject?,level:Int,r:Random):CodePlay {
    val own=book.codes.filter { it.subject==subject?.title }
    val pool=if(own.isNotEmpty() && r.nextBoolean())own else book.codes
    return CodePlay(pool.random(r),listOf(2,4,null)[level.coerceIn(1,3)-1])
}

// ---- Wortwerft -------------------------------------------------------------------------------

const val RACK_SIZE=9

/** [words] are all accepted words these letters can form, with their points. The best of [tries] words counts. */
data class RackPlay(val letters:String,val words:Map<String,Int>,val tries:Int,val best:String,val meaning:String):Play

/** The letter values of the German Scrabble set. */
fun letterValue(c:Char)=when(c) {
    in "ENSIRTUAD"->1
    in "HGLO"->2
    in "MBWZ"->3
    in "CFKP"->4
    in "ÄJÜV"->6
    in "ÖX"->8
    in "QY"->10
    else->0
}
private val lengthPoints=listOf(0,0,0,1,2,4,5,7,10,15)
/**
 * Length counts most and grows faster than the word; every three points a rare letter has above a common one add one more,
 * at most two fewer than the word has letters. So an ordinary word of five letters is worth about 5, and only a word
 * of all nine letters with several rare ones reaches [WORD_TOP].
 */
fun wordScore(word:String):Int {
    if(word.isEmpty())return 0
    val rare=word.sumOf { max(0,letterValue(it)-1) }/3
    return (lengthPoints[word.length.coerceAtMost(RACK_SIZE)]+min(rare,max(0,word.length-2))).coerceIn(1,WORD_TOP)
}

/** Letters that fill up a rack, about as frequent as in German words. */
private const val FILLERS="EEEEEENNNNNIIIISSSSRRRRTTTTAAAADDUULLHGOOMBKPFCWZ"
/** A term of all nine letters leaves nothing to fill up and so no variety, which makes it the rarer case. */
private val hiddenLengths=listOf(7,7,8,8,9)
/**
 * A rack hides a term of seven to nine letters. It is dealt as soon as it holds enough words;
 * always taking the richest of several would deal the same few racks again and again. Easier levels ask for more words.
 */
internal fun rackPlay(book:Wordbook,level:Int,r:Random):RackPlay {
    val l=level.coerceIn(1,3)-1
    val enough=listOf(24,16,10)[l]
    var letters=""
    var words=emptyList<String>()
    for(attempt in 0 until 12) {
        val hidden=book.long.getValue(hiddenLengths.random(r)).random(r)
        val rack=hidden+String(CharArray(RACK_SIZE-hidden.length) { FILLERS.random(r) })
        val fits=book.fits(rack)
        if(fits.size>words.size) { letters=rack;words=fits }
        if(words.size>=enough)break
    }
    val scored=words.associateWith(::wordScore)
    val best=scored.maxBy { it.value }.key
    var mixed=letters.toList().shuffled(r)
    // The best word never lies there in one piece.
    while(best in mixed.joinToString(""))mixed=mixed.shuffled(r)
    return RackPlay(mixed.joinToString(""),scored,listOf(3,3,2)[l],best,book.terms[best].orEmpty())
}
