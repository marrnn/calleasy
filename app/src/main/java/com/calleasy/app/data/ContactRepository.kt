package com.calleasy.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Familiar que aparece como tarjeta en la pantalla principal. */
data class FamilyContact(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    /** URI de la foto: file:// (copiada desde la agenda) o content:// (galería, permiso persistente). */
    val photoUri: String? = null,
)

/**
 * Persistencia ligera: la lista se guarda como JSON en SharedPreferences.
 * No necesita base de datos ni internet.
 */
class ContactRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<FamilyContact> {
        val raw = prefs.getString(KEY_CONTACTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                FamilyContact(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    name = o.optString("name"),
                    phone = o.optString("phone"),
                    photoUri = o.optString("photoUri").ifBlank { null },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(contacts: List<FamilyContact>) {
        val array = JSONArray()
        contacts.forEach { c ->
            array.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("phone", c.phone)
                    .put("photoUri", c.photoUri ?: "")
            )
        }
        prefs.edit().putString(KEY_CONTACTS, array.toString()).apply()
    }

    /** Cuántos contactos (los primeros del orden manual) quedan fijados; el resto va alfabético. */
    var pinnedCount: Int
        get() = prefs.getInt(KEY_PINNED, DEFAULT_PINNED).coerceIn(0, MAX_CONTACTS)
        set(value) = prefs.edit().putInt(KEY_PINNED, value.coerceIn(0, MAX_CONTACTS)).apply()

    /** Contactos por pantalla: 2 o 4. */
    var perPage: Int
        get() = prefs.getInt(KEY_PER_PAGE, DEFAULT_PER_PAGE).let { if (it == 2) 2 else 4 }
        set(value) = prefs.edit().putInt(KEY_PER_PAGE, if (value == 2) 2 else 4).apply()

    companion object {
        private const val PREFS_NAME = "calleasy"
        private const val KEY_CONTACTS = "contacts"
        private const val KEY_PINNED = "pinnedCount"
        private const val KEY_PER_PAGE = "perPage"
        private const val DEFAULT_PINNED = 8
        private const val DEFAULT_PER_PAGE = 4

        /** Límite de contactos; la pantalla principal los reparte en páginas deslizables. */
        const val MAX_CONTACTS = 40

        /**
         * Orden de visualización: los primeros [pinnedCount] en el orden manual
         * y el resto en orden alfabético.
         */
        fun orderedForDisplay(contacts: List<FamilyContact>, pinnedCount: Int): List<FamilyContact> {
            val n = pinnedCount.coerceIn(0, contacts.size)
            val rest = contacts.drop(n).sortedWith(
                compareBy(java.text.Collator.getInstance(java.util.Locale("es"))) { it.name }
            )
            return contacts.take(n) + rest
        }
    }
}
