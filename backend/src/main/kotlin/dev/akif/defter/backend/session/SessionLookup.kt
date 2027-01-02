package dev.akif.defter.backend.session

import dev.akif.defter.domain.AccountId

internal sealed interface SessionLookup {
    data class Active(val accountId: AccountId) : SessionLookup
    data object Inactive : SessionLookup
    data object Error : SessionLookup
}
