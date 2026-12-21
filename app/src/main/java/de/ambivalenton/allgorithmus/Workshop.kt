package de.ambivalenton.allgorithmus

enum class Upgrade(val title:String,val price:Int,val text:String) {
    RANDOM("Impuls",5,"Ein zufälliges Modul an Bord steigt um eine Stufe."),
    CHOICE("Feinschliff",9,"Sehr selten · Wähle selbst, welches Modul eine Stufe aufsteigt.")
}

/** Prices and steps are independent. Tenths keep e.g. 10 upgrades of ×0.1 exact. */
internal enum class Boost { ENERGY, FOCUS, FACTOR, INCOME, PER_MODULE, PER_SWAP, PER_CARD, PER_TURN, PER_PLAY, PER_STACK, GROWTH, COPY }
internal data class Tuning(val stat:Boost,val tenths:Int) {
    fun extra(level:Long)=level.toDouble()*tenths/10
}

// Score modules improve on their own trigger. Discrete rules keep their original limits
// (e.g. no endless hands, shields or free rerolls) and convert their benefit into points.
internal val Owned.tuning:Tuning get()=when(key) {
    "paragrafenreiter","checkliste","taschenrechner","handbuch","ping"->Tuning(Boost.ENERGY,50)
    "glossar","zehnfinger","lastenheft","kaufvertrag","dienstvertrag","werkvertrag"->Tuning(Boost.ENERGY,30)
    "deckungsbeitrag","cache"->Tuning(Boost.ENERGY,40)
    "reserve"->Tuning(Boost.PER_SWAP,10)
    "ergonomie"->Tuning(Boost.PER_TURN,20)
    "volumenlizenz"->Tuning(Boost.PER_MODULE,10)
    "primaerschluessel","changemanagement","ticketsystem","sla"->Tuning(Boost.FOCUS,4)
    "pflichtenheft","stichprobe","kanban","nutzwertanalyse","matrixorganisation"->Tuning(Boost.FOCUS,3)
    "vieraugen","fehlerkultur"->Tuning(Boost.FOCUS,5)
    "dailyscrum"->Tuning(Boost.PER_PLAY,1)
    "stapel"->Tuning(Boost.PER_STACK,20)
    "schnittstelle"->Tuning(Boost.FACTOR,1)
    "kritischerpfad","kiassistent"->Tuning(Boost.FACTOR,5)
    "zweifaktor","breakeven","netzwerkeffekt","bigdata","blockchain"->Tuning(Boost.FACTOR,1)
    "wiederanlauf","datensparsamkeit","pruefungsfieber","pruefungsamt"->Tuning(Boost.FACTOR,2)
    "raid1","digitalerzwilling"->Tuning(Boost.COPY,1)
    "raid0","pareto","adakern"->Tuning(Boost.PER_CARD,5)
    "tagesgeld","skonto","mengenrabatt","cloudabo","zinseszins","makeorbuy","leasing"->Tuning(Boost.INCOME,5)
    "crowdfunding","mahnwesen"->Tuning(Boost.INCOME,3)
    "homeoffice","backup","firewall","ueberstunden","zertifikat"->Tuning(Boost.PER_CARD,3)
    "loadbalancer"->Tuning(Boost.PER_SWAP,20)
    "kaizen","lessonslearned","wissensdatenbank"->Tuning(Boost.GROWTH,1)
    "velocity","retrospektive","ausbilderin"->Tuning(Boost.GROWTH,1)
    else->error("Ausbauregel fehlt für $key")
}

internal fun Owned.upgradeValue(level:Long=upgrades):String {
    val rule=tuning
    val bonus=rule.extra(level)
    val n=factorText(bonus)
    return when(rule.stat) {
        Boost.ENERGY->"+$n Energie beim Auslösen"
        Boost.FOCUS->"+$n Multiplikator beim Auslösen"
        Boost.PER_MODULE->"+$n Energie je Modul"
        Boost.PER_TURN->"+$n Energie je Restzug"
        Boost.PER_STACK->"+"+factorText(12+bonus)+" Energie je Treffer im Stapel"
        Boost.GROWTH->"×"+factorText(1+bonus)+" auf den gesammelten Bonus"
        Boost.PER_PLAY->"+$n Multiplikator je gespieltem Zug"
        Boost.PER_SWAP->"+$n Energie je übrigem Tausch"
        Boost.PER_CARD->"+$n Multiplikator pro richtiger Karte"
        Boost.INCOME->"+$n Funken je Kampf"
        Boost.COPY->"×"+factorText(1+bonus)+" bei erfolgreicher Kopie"
        Boost.FACTOR->when(key) {
            "zweifaktor","breakeven"->"×"+factorText(2+bonus)
            "kritischerpfad","kiassistent","pruefungsamt"->"×"+factorText(3+bonus)
            "schnittstelle","wiederanlauf"->"×"+factorText(1.6+bonus)
            else->"Faktor +$n beim Auslösen"
        }
    }
}

internal fun Owned.upgradePreview():String {
    val now=if(upgrades>0 || tuning.stat in listOf(Boost.FACTOR,Boost.COPY,Boost.PER_STACK,Boost.GROWTH))upgradeValue()+" → " else ""
    return "↑${upgrades+1}  "+now+upgradeValue(upgrades+1)
}

internal fun Owned.upgradeDetail():String {
    val carry=if(tuning.stat==Boost.INCOME)"\nBruchteile werden gesammelt. Guthaben "+factorText(credit/10.0)+" Funken." else ""
    return (if(upgrades>0)"Ausbau ↑$upgrades · "+upgradeValue()+"\n" else "")+"Nächste Stufe "+upgradePreview()+carry
}
