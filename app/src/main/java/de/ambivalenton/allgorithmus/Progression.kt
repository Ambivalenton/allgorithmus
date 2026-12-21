package de.ambivalenton.allgorithmus

import kotlin.random.Random

/** Answer options in a stable order per round. Early cards may show fewer distractors. */
internal fun choicesFor(q:Exercise,seed:Int,limit:Int):List<Int> {
    if(q.kind==Kind.TRUTH)return q.options.indices.toList()
    val rng=Random(seed xor q.id.hashCode())
    val shuffled=q.options.indices.shuffled(rng)
    val ids=if(limit<shuffled.size && q.kind==Kind.SINGLE)
        (q.right.toList()+shuffled.filterNot {it in q.right}.take(limit-1)).shuffled(rng)
    else shuffled
    return if(q.options.any {it.length==1 && it[0] in 'A'..'D'})ids.sorted() else ids
}
