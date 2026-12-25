package dev.akif.defter.api

import dev.akif.defter.domain.NotebookId
import dev.akif.tapik.*
import dev.akif.tapik.format.kotlinx.jsonBody
import kotlinx.serialization.Serializable

@Serializable
data class NotebookResponse(@Serializable(with = NotebookIdSerializer::class) val id: NotebookId)

internal val defaultNotebookPath = root / "api" / "notebooks" / "default"

/** The current account's default notebook. */
object Notebooks : Api() {
    val getDefault by get(defaultNotebookPath)
        .summary("Get the default notebook")
        .description("Returns the single default notebook associated with the signed-in account.")
        .tag("Notebooks")
        .output(
            (Status.Ok with jsonBody<NotebookResponse>(registry = resourceIdSchemas))
                .description("The signed-in account's default notebook.")
        )
        .output(authenticationRequired)
}
