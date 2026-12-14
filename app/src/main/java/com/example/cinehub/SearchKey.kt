package com.example.cinehub

import java.text.Normalizer
import java.util.Locale

internal fun searchKey(value: String): String = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace('đ', 'd').trim()

