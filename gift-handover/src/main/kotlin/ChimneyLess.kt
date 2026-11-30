package org.santaops.handover

/** 1.7.0, flag `chimney_less_delivery` (off). No household counts are implemented; the number of chimney-less homes is not held in this service. */
enum class DeliveryMode { CHIMNEY, CHIMNEY_LESS }
fun deliveryMode(flagOn: Boolean, hasChimney: Boolean) = if (flagOn && !hasChimney) DeliveryMode.CHIMNEY_LESS else DeliveryMode.CHIMNEY
