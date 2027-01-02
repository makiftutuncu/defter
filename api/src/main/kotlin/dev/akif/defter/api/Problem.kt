package dev.akif.defter.api

import kotlinx.serialization.Serializable

/** An HTTP Problem Details response whose type defaults to `about:blank`. */
@Serializable
data class Problem(val title: String, val status: Int, val detail: String? = null, val field: String? = null)
