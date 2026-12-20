package dev.akif.defter.domain.js

import dev.akif.defter.domain.AppInfo as Model

@OptIn(ExperimentalJsExport::class)
@JsExport
class AppInfo(name: String, version: String) {
    private val model = Model(name, version)

    val name: String get() = model.name
    val version: String get() = model.version
}
