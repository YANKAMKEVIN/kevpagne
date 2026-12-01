package dev.kevin.kevpagne.domain.campaign.pagnes

import dev.kevin.kevpagne.domain.model.Level

/** Les 60 pagnes de la route, atelier par atelier (fichiers écrits par `outils/FigerPagnes`). */
object Pagnes {
    val ALL: List<Level> by lazy { ATELIER_0 + ATELIER_1 + ATELIER_2 + ATELIER_3 + ATELIER_4 + ATELIER_5 }
}
