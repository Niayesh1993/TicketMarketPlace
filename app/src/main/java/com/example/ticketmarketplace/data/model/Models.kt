package com.example.ticketmarketplace.data.model

/** priceCents/currency, matching how the schema represents money (Ticket, CartLine, OwnedTicket). */
data class Money(val cents: Int, val currency: String) {
    fun formatted(): String {
        val symbol = if (currency.equals("EUR", ignoreCase = true)) "€" else "$currency "
        return "$symbol${"%.2f".format(cents / 100.0)}"
    }
}

data class EventSummary(
    val id: String,
    val title: String,
    val imageUrl: String,
    val startsAt: String,
    val venueName: String
)

data class TicketOption(
    val id: String,
    val label: String,
    val price: Money,
    val quantityAvailable: Int
)

data class EventDetail(
    val id: String,
    val title: String,
    val description: String?,
    val imageUrl: String,
    val startsAt: String,
    val venueName: String,
    val tickets: List<TicketOption>
)

data class CartLineUi(
    val ticketId: String,
    val eventTitle: String,
    val ticketLabel: String,
    val price: Money,
    val quantity: Int
)

/** No event reference on OwnedTicket in the schema — can't show which event a ticket's for. */
data class WalletTicketUi(
    val id: String,
    val label: String,
    val price: Money,
    val barcode: String
)
