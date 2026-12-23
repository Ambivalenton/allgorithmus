package de.ambivalenton.allgorithmus

enum class Upgrade(val title:String,val price:Int,val text:String) {
    RANDOM("Aufwertung",5,"Ein zufälliges Modul steigt eine Stufe auf."),
    CHOICE("Wahl-Aufwertung",9,"Du wählst, welches Modul eine Stufe aufsteigt.")
}

/** Prices and steps are independent. Tenths keep e.g. 10 upgrades of ×0.1 exact. */
internal enum class Boost { ENERGY, FOCUS, FACTOR, INCOME, PER_MODULE, PER_SWAP, PER_CARD, PER_TURN, PER_PLAY, PER_STACK, GROWTH, COPY, SECONDS }
internal data class Tuning(val stat:Boost,val tenths:Int) {
    fun extra(level:Long)=level.toDouble()*tenths/10
}

// Score modules improve on their own trigger. Discrete rules keep their original limits
// (e.g. no endless hands, shields or free rerolls) and convert their benefit into points.
internal val Owned.tuning:Tuning get()=when(key) {
    "paragrafenreiter","checkliste","taschenrechner","handbuch","ping","wetterballon","faktencheck","rgb","corporatedesign"->Tuning(Boost.ENERGY,50)
    "glossar","zehnfinger","lastenheft","kaufvertrag","dienstvertrag","werkvertrag"->Tuning(Boost.ENERGY,30)
    "deckungsbeitrag","cache"->Tuning(Boost.ENERGY,40)
    "reserve"->Tuning(Boost.PER_SWAP,10)
    "ergonomie"->Tuning(Boost.PER_TURN,20)
    "volumenlizenz"->Tuning(Boost.PER_MODULE,10)
    "pufferzeit"->Tuning(Boost.SECONDS,50)
    "primaerschluessel","changemanagement","ticketsystem","sla"->Tuning(Boost.FOCUS,4)
    "pflichtenheft","stichprobe","kanban","nutzwertanalyse","matrixorganisation","farbtiefe"->Tuning(Boost.FOCUS,3)
    "vieraugen","fehlerkultur"->Tuning(Boost.FOCUS,5)
    "dailyscrum"->Tuning(Boost.PER_PLAY,1)
    "stapel"->Tuning(Boost.PER_STACK,20)
    "schnittstelle"->Tuning(Boost.FACTOR,2)
    "kritischerpfad","kiassistent","rekursion"->Tuning(Boost.FACTOR,5)
    "kaltstart"->Tuning(Boost.FACTOR,20)
    "zweifaktor","breakeven","netzwerkeffekt","bigdata","blockchain"->Tuning(Boost.FACTOR,1)
    "wiederanlauf","datensparsamkeit","pruefungsfieber","pruefungsamt"->Tuning(Boost.FACTOR,2)
    "raid1","digitalerzwilling"->Tuning(Boost.COPY,1)
    "raid0","pareto","adakern","mehrkern","quantencomputer","hochverfuegbar","opensource"->Tuning(Boost.PER_CARD,5)
    "tagesgeld","skonto","mengenrabatt","cloudabo","zinseszins","makeorbuy","leasing","monopol"->Tuning(Boost.INCOME,5)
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
        Boost.ENERGY->"+$n Farbe"
        Boost.FOCUS->"Multiplikator +$n"
        Boost.PER_MODULE->"+$n Farbe je Modul"
        Boost.PER_TURN->"+$n Farbe je übrigem Versuch"
        Boost.PER_STACK->"+"+factorText(12+bonus)+" Farbe je Antwort"
        Boost.GROWTH->"Bonus ×"+factorText(1+bonus)
        Boost.PER_PLAY->"Multiplikator +$n je Versuch"
        Boost.PER_SWAP->"+$n Farbe je übrigem Tausch"
        Boost.PER_CARD->"Multiplikator +$n"
        Boost.INCOME->"+$n Funken je Kampf"
        Boost.SECONDS->"Fragenhagel +"+factorText(RUSH_EXTRA+bonus)+" Sekunden"
        Boost.COPY->"Kopie ×"+factorText(1+bonus)
        Boost.FACTOR->when(key) {
            "zweifaktor","breakeven","schnittstelle"->"Multiplikator ×"+factorText(2+bonus)
            "kritischerpfad","kiassistent","pruefungsamt"->"Multiplikator ×"+factorText(3+bonus)
            "wiederanlauf"->"Multiplikator ×"+factorText(2.5+bonus)
            "kaltstart"->"Multiplikator ×"+factorText(10+bonus)
            else->"Multiplikator zusätzlich +$n"
        }
    }
}

/** The next level in one short line: "Stufe 3: +10 Farbe". */
internal fun Owned.upgradePreview():String="Stufe ${upgrades+1}: "+upgradeValue(upgrades+1)

internal fun Owned.upgradeDetail():String=(if(upgrades>0)"Stufe $upgrades: "+upgradeValue() else "")
