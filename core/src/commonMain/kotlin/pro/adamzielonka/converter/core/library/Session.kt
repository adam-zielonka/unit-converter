package pro.adamzielonka.converter.core.library

import kotlinx.serialization.Serializable

/** Where the user left off, restored on the next launch. */
@Serializable
data class SessionState(
    val converterId: String? = null,
    /** The last pair of units used in each converter, by converter id. */
    val units: Map<String, UnitPair> = emptyMap(),
    val input: String = "0",
)

@Serializable
data class UnitPair(val from: String, val to: String)
