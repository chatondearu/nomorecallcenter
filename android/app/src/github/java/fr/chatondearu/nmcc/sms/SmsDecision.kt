package fr.chatondearu.nmcc.sms

import fr.chatondearu.nmcc.matcher.ListEntry
import fr.chatondearu.nmcc.matcher.PersonalRule
import fr.chatondearu.nmcc.matcher.ScreenDecision
import fr.chatondearu.nmcc.matcher.decideScreen
import fr.chatondearu.nmcc.matcher.normalizeNumber

/**
 * The call screening order, except that "Contacts only" and hidden-number blocking never
 * apply to SMS. An alphanumeric sender ID is not a number, so it is never looked up.
 */
fun decideSms(
    sender: String?,
    listEntries: Iterable<ListEntry>,
    personalRules: Iterable<PersonalRule>,
    isDeviceContact: (String) -> Boolean,
): ScreenDecision {
    val number = sender?.takeIf { s -> s.none { it.isLetter() } }?.let(::normalizeNumber)
    return decideScreen(
        rawNumber = sender,
        listEntries = listEntries,
        personalRules = personalRules,
        isDeviceContact = number != null && isDeviceContact(number),
    )
}
