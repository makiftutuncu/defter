package dev.akif.defter.domain

import kotlin.time.Instant

data class Notebook(val id: NotebookId, val createdAt: Instant, val updatedAt: Instant)
