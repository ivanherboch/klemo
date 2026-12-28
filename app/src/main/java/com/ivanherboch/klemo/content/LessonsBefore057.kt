package com.ivanherboch.klemo.content

/**
 * Les leçons telles qu'elles étaient rangées jusqu'à la 0.56, en six étapes : de quoi reconnaître celles que l'enfant a déjà faites. Elles étaient numérotées sans s'arrêter à la dernière,
 * un tour après l'autre. Rien ne change plus ici.
 */
object LessonsBefore057 {
    private val syllables = listOf(
        "ma mi mo,la li lo,sa si so,ra ri ro,mu mé,lu lé,su sé,ru ré,al il ol,ar or ir,ur os",
        "fa fi fo,va vi vo,na ni no,cha chi cho,ja ji jo,za zi,fu fé,vu vé,nu né,chu ché,ju jé,zu zé,fou lou chou,vou rou,mou jou sou,nou zou,le me se,fe re che,ve ne je,our oul ouf",
        "pa pi po,ta ti to,ba bi bo,da di do,pu pé,tu té,bu bé,du dé,ca cu,ka ki,ga gu,pou dou kou,tou gou,bou cou,pè lè sè,tè mè,dè rè,bè tê",
        "mon ton ron,bon son,pon lon,roi moi toi,poi voi,foi loi,man tan,pan van,ban lan,ven ten,den men lun,pau mau sau,bau fau,beau seau,peau veau,pin lin vin,fin min",
        "mai lai fai,rai pai vai,nei pei,rei vei net,feu neu jeu,peu veu,qui que qua,gui gue,ça ço çu,ci ce,gi ge,nez let",
        "pain nain,bain tein,main pein,foin coin,loin soin,bien rien chien,lien tien,gna gno,gni gnon,pha phi,pho phu,xi xa,wi wa",
    )
    private val words = listOf(
        "lama mur sol,salami ami rue,mare rame os,morse iris",
        "velo lune mamie,vache roue chou,zero joue four,cheval jus ours,farine olive",
        "klemo papa moto,bebe robe poule,papi jupe sac,koala pomme lit,chat banane regle,table livre dos,kimono zebre bus,canape botte tete,gomme foret bol,colle nappe bras,frere gris,cou pull",
        "maman lapin bateau,mouton sapin avion,gateau camion roi,voiture poire etoile,chapeau lampe dent,pantalon banc jambe,manteau tableau oncle,compote gant ventre,tante noir blanc,timbre jaune,tempete brun",
        "maison girafe fusee,poisson chaise nez,bonnet fraise garcon,citron neige soeur,pigeon rouge langue,chemise luge bleu,fromage trousse coeur,pouce brosse violet,chaussette feutre vert,casquette rocher vague,casque rose,equerre orange",
        "chien soleil taxi,papillon train main,kiwi fille stylo,telephone pain montagne,famille cahier wagon,pyjama bille feuille,oreille peinture kayak,ceinture herbe,portail foin",
    )

    /** Combien de fois l'enfant a vu chaque syllabe ou chaque mot dans les leçons qu'il avait faites : [done] donne leurs numéros, étape par étape. */
    private fun seen(mode: SessionMode, done: Map<Int, List<Int>>): Map<String, Int> {
        val table = if (mode == SessionMode.SYLLABLES) syllables else words
        val items = done.flatMap { (step, numbers) ->
            val lessons = table.getOrNull(step - 1)?.split(",") ?: return@flatMap emptyList()
            numbers.flatMap { lessons[it % lessons.size].split(" ") }
        }
        return items.groupingBy { it }.eachCount()
    }

    /** Les mêmes leçons, rangées comme aujourd'hui : une leçon est faite autant de fois que chacune de ses syllabes, ou chacun de ses mots, a été vu. */
    fun today(mode: SessionMode, done: Map<Int, List<Int>>): Map<Int, List<Int>> {
        val seen = seen(mode, done)
        if (seen.isEmpty()) return emptyMap()
        return (1..Progression.LAST_STEP).associateWith { step ->
            Lessons.inStep(mode, step).flatMap { lesson ->
                val times = lesson.cards.minOf { card -> seen[if (card is LessonCard.Syllable) card.syllable.written else (card as LessonCard.Word).word.id] ?: 0 }
                List(times) { lesson.number + it * Lessons.ROUND }
            }
        }.filterValues { it.isNotEmpty() }
    }
}
