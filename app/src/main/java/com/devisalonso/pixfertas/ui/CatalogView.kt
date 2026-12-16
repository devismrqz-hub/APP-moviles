package com.devisalonso.pixfertas.ui

import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import com.devisalonso.pixfertas.R
import com.devisalonso.pixfertas.databinding.ItemOfferBinding
import com.devisalonso.pixfertas.databinding.ItemStoreBinding
import com.devisalonso.pixfertas.databinding.ViewCatalogBinding

internal fun populateCatalog(binding: ViewCatalogBinding, inflater: LayoutInflater) {
    ViewCompat.setAccessibilityHeading(binding.catalogTitle, true)
    ViewCompat.setAccessibilityHeading(binding.webTitle, true)
    ViewCompat.setAccessibilityHeading(binding.localTitle, true)
    showStores(binding.webStores, inflater, WEB_STORES)
    showStores(binding.localStores, inflater, LOCAL_STORES)
}

private fun showStores(container: LinearLayout, inflater: LayoutInflater, stores: List<Store>) {
    for (store in stores) {
        val card = ItemStoreBinding.inflate(inflater, container, true)
        card.name.setText(store.name)
        ViewCompat.setAccessibilityHeading(card.name, true)
        card.description.setText(store.description)
        card.address.setText(store.address)

        for (offer in store.offers) {
            val row = ItemOfferBinding.inflate(inflater, card.offers, true)
            row.product.setText(offer.product)
            row.prices.text = container.context.getString(R.string.offer_prices, offer.before, offer.now)
        }
    }
}

private data class Store(
    @param:StringRes val name: Int,
    @param:StringRes val description: Int,
    @param:StringRes val address: Int,
    val offers: List<Offer>,
)

private data class Offer(@param:StringRes val product: Int, val before: String, val now: String)

private val WEB_STORES = listOf(
    Store(
        R.string.checkpoint_name,
        R.string.checkpoint_description,
        R.string.checkpoint_address,
        listOf(
            Offer(R.string.checkpoint_offer_one, "69.90", "44.90"),
            Offer(R.string.checkpoint_offer_two, "49.90", "29.90"),
        ),
    ),
    Store(
        R.string.bits_name,
        R.string.bits_description,
        R.string.bits_address,
        listOf(
            Offer(R.string.bits_offer_one, "159.90", "119.90"),
            Offer(R.string.bits_offer_two, "109.90", "79.90"),
        ),
    ),
)

private val LOCAL_STORES = listOf(
    Store(
        R.string.andino_name,
        R.string.andino_description,
        R.string.andino_address,
        listOf(
            Offer(R.string.andino_offer_one, "179.90", "149.90"),
            Offer(R.string.andino_offer_two, "89.90", "64.90"),
        ),
    ),
    Store(
        R.string.pixel_name,
        R.string.pixel_description,
        R.string.pixel_address,
        listOf(
            Offer(R.string.pixel_offer_one, "139.90", "99.90"),
            Offer(R.string.pixel_offer_two, "49.90", "34.90"),
        ),
    ),
)
