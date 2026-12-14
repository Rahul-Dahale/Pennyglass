package com.pennyglass.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/** Colours come from the chosen theme colour (see Palette.shade), so a category only needs its position. */
class Cat(val key: String, val label: String, val icon: ImageVector, val subs: List<String> = emptyList())

val CATS = listOf(
    Cat("BILLS", "Recharge & Bills", Icons.Filled.ReceiptLong, listOf("Recharges", "Utilities", "Subscriptions")),
    Cat("GROCERY", "Grocery", Icons.Filled.ShoppingCart),
    Cat("RENT", "Rent", Icons.Filled.Home),
    Cat("TRAVEL", "Travel", Icons.Filled.Flight),
    Cat("FUEL", "Fuel", Icons.Filled.LocalGasStation, listOf("Petrol", "Diesel", "CNG", "EV charging", "LPG")),
    Cat("FOOD", "Food & Dining", Icons.Filled.Restaurant),
    Cat("SHOP", "Shopping", Icons.Filled.ShoppingBag),
    Cat("HEALTH", "Health", Icons.Filled.LocalHospital),
    Cat("OTHER", "Other", Icons.Filled.MoreHoriz)
)

fun catOf(key: String): Cat = CATS.firstOrNull { it.key == key } ?: CATS.last()
fun catIndex(key: String): Int = CATS.indexOfFirst { it.key == key }.coerceAtLeast(0)

class Mode(val label: String, val icon: ImageVector)
val TRAVEL_MODES = listOf(
    Mode("Train", Icons.Filled.Train), Mode("Bus", Icons.Filled.DirectionsBus), Mode("Plane", Icons.Filled.Flight),
    Mode("Cab", Icons.Filled.LocalTaxi), Mode("Metro", Icons.Filled.Subway), Mode("Other", Icons.Filled.MoreHoriz)
)
val VEHICLES = listOf(
    Mode("Bike", Icons.Filled.TwoWheeler), Mode("Scooter", Icons.Filled.ElectricScooter), Mode("Car", Icons.Filled.DirectionsCar),
    Mode("Auto", Icons.Filled.LocalTaxi), Mode("Truck", Icons.Filled.LocalShipping), Mode("Other", Icons.Filled.MoreHoriz)
)
