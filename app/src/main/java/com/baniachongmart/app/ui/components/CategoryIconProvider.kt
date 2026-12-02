package com.baniachongmart.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baniachongmart.app.R
import com.baniachongmart.app.ui.theme.GreenContainer
import com.baniachongmart.app.ui.theme.GreenPrimary
import com.baniachongmart.app.ui.theme.TextPrimary

data class CategoryIconSpec(
    @DrawableRes val iconRes: Int,
    val containerColor: Color
)

object CategoryIconProvider {

    fun resolve(slug: String, name: String): CategoryIconSpec {
        val key = "${slug.lowercase()} ${name.lowercase()}"
        return when {
            key.contains("vegetable") && !key.contains("dry") ->
                CategoryIconSpec(R.drawable.ic_cat_vegetables, Color(0xFFECFDF5))
            key.contains("সবজি") && !key.contains("শুকনা") ->
                CategoryIconSpec(R.drawable.ic_cat_vegetables, Color(0xFFECFDF5))
            key.contains("dry-vegetable") || key.contains("aromatic") || key.contains("egg") || key.contains("ডিম") ->
                CategoryIconSpec(R.drawable.ic_cat_egg_aromatics, Color(0xFFFAF5FF))
            key.contains("fruit") || key.contains("ফল") ->
                CategoryIconSpec(R.drawable.ic_cat_fruits, Color(0xFFFEF2F2))
            key.contains("shutki") || key.contains("শুঁটকি") ->
                CategoryIconSpec(R.drawable.ic_cat_shutki, Color(0xFFFFFBEB))
            key.contains("fish") || key.contains("মাছ") ->
                CategoryIconSpec(R.drawable.ic_cat_fish, Color(0xFFE0F2FE))
            key.contains("meat") || key.contains("poultry") || key.contains("chicken") || key.contains("মাংস") ->
                CategoryIconSpec(R.drawable.ic_cat_meat, Color(0xFFFEE2E2))
            key.contains("powder-milk") || key.contains("baby-food") || key.contains("গুঁড়া দুধ") ->
                CategoryIconSpec(R.drawable.ic_cat_powder_milk, Color(0xFFE0F2FE))
            key.contains("dairy") || key.contains("milk") || key.contains("দুধ") || key.contains("ঘি") ->
                CategoryIconSpec(R.drawable.ic_cat_dairy, Color(0xFFEFF6FF))
            key.contains("rice") || key.contains("lentil") || key.contains("pulse") || key.contains("চাল") || key.contains("ডাল") ->
                CategoryIconSpec(R.drawable.ic_cat_rice, Color(0xFFECFDF5))
            key.contains("flour") || key.contains("ata") || key.contains("moida") || key.contains("suji") || key.contains("আটা") ->
                CategoryIconSpec(R.drawable.ic_cat_flour, Color(0xFFFFFBEB))
            key.contains("oil") || key.contains("তেল") ->
                CategoryIconSpec(R.drawable.ic_cat_oil, Color(0xFFFEF3C7))
            key.contains("masala") || key.contains("spice") || key.contains("cooking") || key.contains("মসলা") ->
                CategoryIconSpec(R.drawable.ic_cat_masala, Color(0xFFFFF7ED))
            key.contains("restaurant") || key.contains("food") || key.contains("burger") || key.contains("রেস্টুরেন্ট") ->
                CategoryIconSpec(R.drawable.ic_cat_restaurant, Color(0xFFFFF7ED))
            key.contains("cake") || key.contains("bakery") || key.contains("কেক") ->
                CategoryIconSpec(R.drawable.ic_cat_cake, Color(0xFFFDF2F8))
            key.contains("sweet") || key.contains("মিষ্টি") ->
                CategoryIconSpec(R.drawable.ic_cat_sweet, Color(0xFFFFFBEB))
            key.contains("chocolate") || key.contains("চকলেট") ->
                CategoryIconSpec(R.drawable.ic_cat_chocolate, Color(0xFFFEF2F2))
            key.contains("tea") || key.contains("coffee") || key.contains("চা") || key.contains("কফি") ->
                CategoryIconSpec(R.drawable.ic_cat_tea_coffee, Color(0xFFFEF3C7))
            key.contains("drink") || key.contains("softdrink") || key.contains("juice") || key.contains("পানীয়") ->
                CategoryIconSpec(R.drawable.ic_cat_drinks, Color(0xFFE0F2FE))
            key.contains("betle") || key.contains("betel") || key.contains("পান") ->
                CategoryIconSpec(R.drawable.ic_cat_betle, Color(0xFFDCFCE7))
            key.contains("detergent") || key.contains("clean") || key.contains("ডিটারজেন্ট") ->
                CategoryIconSpec(R.drawable.ic_cat_cleaning, Color(0xFFE0F2FE))
            key.contains("medicine") || key.contains("pharmacy") || key.contains("ওষুধ") ->
                CategoryIconSpec(R.drawable.ic_cat_medicine, Color(0xFFEFF6FF))
            key.contains("tool") || key.contains("medical") || key.contains("টুলস") ->
                CategoryIconSpec(R.drawable.ic_cat_tools_medical, Color(0xFFCCFBF1))
            key.contains("computer") || key.contains("laptop") || key.contains("electronic") ->
                CategoryIconSpec(R.drawable.ic_cat_computer, Color(0xFFF1F5F9))
            key.contains("watch") || key.contains("gadget") ->
                CategoryIconSpec(R.drawable.ic_cat_watch, Color(0xFFF1F5F9))
            key.contains("baby") || key.contains("বেবি") ->
                CategoryIconSpec(R.drawable.ic_cat_baby, Color(0xFFFDF2F8))
            key.contains("beauty") || key.contains("hair") || key.contains("lotion") || key.contains("cream") || key.contains("personal") ->
                CategoryIconSpec(R.drawable.ic_cat_beauty, Color(0xFFF5F3FF))
            key.contains("clothes") || key.contains("shoe") || key.contains("fashion") ->
                CategoryIconSpec(R.drawable.ic_cat_clothes_shoes, Color(0xFFEEF2FF))
            else ->
                CategoryIconSpec(R.drawable.ic_cat_grocery, Color(0xFFE6F5EC))
        }
    }
}

@Composable
fun HomeCategoryIconChip(
    title: String,
    iconSpec: CategoryIconSpec,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(74.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isSelected) GreenContainer else iconSpec.containerColor,
            shadowElevation = if (isSelected) 3.dp else 1.5.dp,
            border = if (isSelected) {
                BorderStroke(1.8.dp, GreenPrimary)
            } else {
                BorderStroke(0.8.dp, Color(0xFFE2E8F0))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = iconSpec.iconRes),
                    contentDescription = title,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = title,
            color = if (isSelected) GreenPrimary else TextPrimary,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
