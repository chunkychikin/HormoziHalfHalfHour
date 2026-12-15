package app.halfhalfhour.tracker.data

/** Why a repository refused a change. */
sealed class DataError(message: String) : Exception(message) {
    class DuplicateName(name: String) : DataError("An active item named \"$name\" already exists")
    class HasHistory(name: String) : DataError("\"$name\" has logged blocks; archive it instead")
    class NotFound(what: String) : DataError("$what not found")
    class FutureBlock : DataError("Cannot log a block that starts in the future")
    class Invalid(reason: String) : DataError(reason)
}
