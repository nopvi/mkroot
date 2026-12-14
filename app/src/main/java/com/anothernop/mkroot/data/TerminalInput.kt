package com.anothernop.mkroot.data

data class TypedEdit(val deletes: Int, val insert: String)

fun computeTypedEdit(oldText: String, newText: String): TypedEdit {
    var prefix = 0
    val maxPrefix = minOf(oldText.length, newText.length)
    while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) prefix++

    var suffix = 0
    val maxSuffix = minOf(oldText.length - prefix, newText.length - prefix)
    while (suffix < maxSuffix &&
        oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
    ) {
        suffix++
    }

    val deletes = oldText.length - prefix - suffix
    val insert = newText.substring(prefix, newText.length - suffix)
    return TypedEdit(deletes, insert)
}
