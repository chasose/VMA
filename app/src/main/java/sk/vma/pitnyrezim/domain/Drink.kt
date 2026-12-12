package sk.vma.pitnyrezim.domain

/** Jeden vypitý pohár. [createdAt] je v ms od 1. 1. 1970 UTC. */
data class Drink(val amountMl: Int, val createdAt: Long)
