package dev.akif.defter.backend.session

import dev.akif.defter.domain.AccountId

internal suspend fun SessionStore.issueToken(accountId: AccountId): String? {
    val token = SessionToken.generate()
    return if (create(accountId, SessionToken.digest(token))) token else null
}
