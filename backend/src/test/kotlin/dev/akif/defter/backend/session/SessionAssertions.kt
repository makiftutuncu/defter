package dev.akif.defter.backend.session

import dev.akif.defter.domain.AccountId
import kotlin.test.assertEquals

internal fun assertAccount(result: SessionLookup, accountId: AccountId) {
    assertEquals(SessionLookup.Active(accountId), result)
}
