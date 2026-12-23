package fr.chatondearu.nmcc.ui.screens

import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.ui.components.Snackbars

/* "Proposer à la liste partagée" (PRD-72). Shared lists are block-only. */

const val PROPOSE_LABEL = "Proposer à la liste partagée"
const val PROPOSE_SIGNED_OUT = "Connectez une instance pour proposer"

/** The number a journal entry can propose: blocked calls with a visible number only. */
fun proposableNumber(entry: JournalEntry): String? = entry.digits.takeIf { entry.blocked }

/**
 * The rule of a row to propose, null for an allow row. A French row holds "07…" and "337…": the
 * international one is what the shared list stores.
 */
fun proposableRule(row: RuleRowModel): SyncRule? =
    if (row.effect != RuleEffect.BLOCK) {
        null
    } else {
        row.rules.firstOrNull { !it.pattern.startsWith("0") } ?: row.rules.first()
    }

/** Sends, then says how it went. [name] is the formatted number or pattern. */
fun Snackbars.propose(name: String, send: suspend () -> Result<Unit>) {
    launch {
        if (send().isSuccess) {
            show("$name proposé à la liste partagée")
        } else {
            show("La proposition n’a pas pu être envoyée", "Réessayer") { propose(name, send) }
        }
    }
}
