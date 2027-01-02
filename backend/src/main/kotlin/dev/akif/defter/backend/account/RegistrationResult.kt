package dev.akif.defter.backend.account

internal sealed interface RegistrationResult<out T> {
    class Created<out T>(val value: T) : RegistrationResult<T>
    data class Duplicate(val field: AccountField) : RegistrationResult<Nothing>
    data object Error : RegistrationResult<Nothing>
}
