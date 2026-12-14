package com.example.cinehub.stitch

import androidx.annotation.DrawableRes
import com.example.cinehub.R
import com.example.cinehub.searchKey

@DrawableRes
internal fun searchCountryFlag(country: String): Int? = when (searchKey(country).replace(' ', '-')) {
    "anh" -> R.drawable.flag_gb
    "ba-lan" -> R.drawable.flag_pl
    "brazil" -> R.drawable.flag_br
    "bo-dao-nha" -> R.drawable.flag_pt
    "canada" -> R.drawable.flag_ca
    "ha-lan" -> R.drawable.flag_nl
    "han-quoc" -> R.drawable.flag_kr
    "hong-kong" -> R.drawable.flag_hk
    "indonesia" -> R.drawable.flag_id
    "malaysia" -> R.drawable.flag_my
    "mexico" -> R.drawable.flag_mx
    "na-uy" -> R.drawable.flag_no
    "nam-phi" -> R.drawable.flag_za
    "nga" -> R.drawable.flag_ru
    "nhat-ban" -> R.drawable.flag_jp
    "philippines" -> R.drawable.flag_ph
    "phap" -> R.drawable.flag_fr
    "thai-lan" -> R.drawable.flag_th
    "tho-nhi-ky" -> R.drawable.flag_tr
    "thuy-si" -> R.drawable.flag_ch
    "thuy-dien" -> R.drawable.flag_se
    "trung-quoc" -> R.drawable.flag_cn
    "tay-ban-nha" -> R.drawable.flag_es
    "uae" -> R.drawable.flag_ae
    "ukraina" -> R.drawable.flag_ua
    "viet-nam" -> R.drawable.flag_vn
    "uc" -> R.drawable.flag_au
    "y" -> R.drawable.flag_it
    "dan-mach" -> R.drawable.flag_dk
    "dai-loan" -> R.drawable.flag_tw
    "duc" -> R.drawable.flag_de
    "a-rap-xe-ut" -> R.drawable.flag_sa
    "an-do" -> R.drawable.flag_in
    else -> null
}
