package de.ambivalenton.allgorithmus

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

internal const val MAX_CALCULATION_LENGTH=96
private val germanNumber=Regex("""(?:[0-9]{1,3}(?:\.[0-9]{3})+|[0-9]+)(?:,[0-9]+)?""")

/** Decimal comma and optional German thousands separators, also for the values in generated examples. */
private fun germanDecimal(text:String):BigDecimal? {
    if(!germanNumber.matches(text))return null
    return text.replace(".","").replace(',','.').toBigDecimalOrNull()
}

fun parseNumber(text:String):Double?=germanDecimal(text.trim())?.toDouble()?.takeIf { it.isFinite() }

/** Prevent malformed numbers and adjacent operands. A closing bracket is possible only for an open one. */
internal fun enterFigure(text:String,key:String):String {
    if(key=="⌫")return text.dropLast(1)
    if(text.length>=MAX_CALCULATION_LENGTH)return text
    val last=text.lastOrNull()
    val digit=last?.isDigit()==true
    val complete=digit || last==')'
    val allowed=when(key) {
        "("->!complete && last!=','
        ")"->complete && text.count { it=='(' }>text.count { it==')' }
        ","->digit && ',' !in text.takeLastWhile { it.isDigit() || it==',' }
        "−"->complete || last==null || last=='('
        "+","×","÷"->complete
        else->last!=')' && key.length==1 && key[0].isDigit()
    }
    return if(allowed)text+key else text
}

/** Only numbers, brackets and the four arithmetic operations. A partial input must never cost a try. */
internal fun calculate(text:String):BigDecimal? {
    if(text.length !in 1..MAX_CALCULATION_LENGTH)return null
    val normalized=text.trim().replace('−','-').replace('×','*').replace('x','*').replace('X','*').replace('÷','/')
    return Calculation(normalized).read()
}

private class Calculation(private val input:String) {
    private var pos=0

    private fun take(token:Char):Boolean {
        while(pos<input.length && input[pos].isWhitespace())pos++
        if(input.getOrNull(pos)!=token)return false
        pos++
        return true
    }

    fun read():BigDecimal? {
        val result=sum() ?: return null
        return result.takeIf { pos==input.length }
    }

    private fun sum():BigDecimal? {
        var value=product() ?: return null
        while(true) {
            when {
                take('+')->value=value+(product() ?: return null)
                take('-')->value=value-(product() ?: return null)
                else->return value
            }
        }
    }

    private fun product():BigDecimal? {
        var value=factor() ?: return null
        while(true) {
            when {
                take('*')->value=value*(factor() ?: return null)
                take('/')->{
                    val divisor=factor() ?: return null
                    if(divisor.signum()==0)return null
                    value=value.divide(divisor,MathContext.DECIMAL128)
                }
                else->return value
            }
        }
    }

    private fun factor():BigDecimal? {
        val negative=take('-')
        val value=if(take('(')) {
            val inside=sum() ?: return null
            if(!take(')'))return null
            inside
        } else {
            val start=pos
            while(pos<input.length && input[pos] in "0123456789,.")pos++
            germanDecimal(input.substring(start,pos)) ?: return null
        }
        return if(negative)value.negate() else value
    }
}

/** Whether [value] needs no rounding. A division like 400 ÷ 600 × 60 leaves a remainder beyond any visible digit. */
internal fun isExact(value:BigDecimal,decimals:Int)=(value.setScale(decimals,RoundingMode.HALF_UP)-value).abs()<=BigDecimal("1E-20")

/** Never show an equality sign next to an approximation. Keep extra digits for a wrong answer. */
internal fun calculationResult(value:BigDecimal,decimals:Int):String {
    val rounded=value.setScale(decimals,RoundingMode.HALF_UP)
    val raw=String.format(java.util.Locale.GERMANY,"%,.${decimals}f",rounded)
    val shown=if(decimals==0)raw else raw.trimEnd('0').trimEnd(',')
    return (if(isExact(value,decimals))" = " else " ≈ ")+shown
}

/** The model calculation supplies the displayed solution and the reference value for every numeric exercise. */
data class FigureAsk(
    override val prompt:String,
    override val shown:String,
    val formula:String,
    val unit:String,
    val explanation:String="",
    val decimals:Int=2
):Ask {
    private val reference=requireNotNull(calculate(formula)) { "Ungültiger Rechenweg $formula" }
    val answer:Double get()=reference.toDouble()
    override val solution:String=buildString {
        if(explanation.isNotBlank())append("$explanation\n")
        append(formula)
        val result=calculationResult(reference,decimals)
        append(result)
        // Amounts end with cents: 12,50 €, not 12,5 €.
        if(unit=="€" && result.substringAfter(',',"").length==1)append("0")
        if(unit.isNotBlank())append(" $unit")
    }

    fun accepts(text:String):Boolean {
        val value=calculate(text) ?: return false
        // Whole counts are exact. Currency and measurements are rounded only after all operations.
        if(decimals==0)return (value-reference).abs()<=BigDecimal("1E-24")
        return value.setScale(decimals,RoundingMode.HALF_UP)==reference.setScale(decimals,RoundingMode.HALF_UP)
    }
}
