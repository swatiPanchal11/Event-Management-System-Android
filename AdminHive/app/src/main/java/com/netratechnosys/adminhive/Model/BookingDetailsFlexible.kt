package com.netratechnosys.adminhive.Model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.*

@Serializable(with = BookingDetailsFlexibleSerializer::class)
data class BookingDetailsFlexible(
    val list: List<BookingDetailsRealtime> = emptyList()
)

object BookingDetailsFlexibleSerializer : KSerializer<BookingDetailsFlexible> {

    override val descriptor: SerialDescriptor =
        JsonElement.serializer().descriptor

    override fun deserialize(decoder: Decoder): BookingDetailsFlexible {
        val input = decoder as JsonDecoder
        val element = input.decodeJsonElement()

        val json = input.json

        return when (element) {
            is JsonArray -> {
                val list = element.mapNotNull {
                    runCatching { json.decodeFromJsonElement(BookingDetailsRealtime.serializer(), it) }.getOrNull()
                }
                BookingDetailsFlexible(list)
            }

            is JsonObject -> {
                val obj = runCatching {
                    json.decodeFromJsonElement(BookingDetailsRealtime.serializer(), element)
                }.getOrNull()

                BookingDetailsFlexible(if (obj != null) listOf(obj) else emptyList())
            }

            else -> BookingDetailsFlexible(emptyList())
        }
    }

    override fun serialize(encoder: Encoder, value: BookingDetailsFlexible) {
        val output = encoder as JsonEncoder
        output.encodeJsonElement(JsonArray(value.list.map { output.json.encodeToJsonElement(BookingDetailsRealtime.serializer(), it) }))
    }
}
