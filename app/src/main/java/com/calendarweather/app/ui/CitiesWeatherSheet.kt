package com.calendarweather.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.data.City

/**
 * برگه «شهرهای من»: مقایسه سریع وضعیت هوا در همه شهرهای علاقه‌مندی
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitiesWeatherSheet(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val favorites by viewModel.favorites.collectAsState()
    val citiesState by viewModel.citiesWeather.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshCitiesWeather() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "شهرهای من",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "مقایسه سریع آب‌وهوای شهرهای علاقه‌مندی",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.padding(6.dp))

            if (favorites.isEmpty()) {
                Text(
                    text = "هنوز شهری به علاقه‌مندی‌ها اضافه نکرده‌اید. از دکمه جستجوی شهر، شهر را پیدا کنید و روی ستاره بزنید.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    itemsIndexed(favorites) { _, cityItem ->
                        val info = citiesState.firstOrNull {
                            it.city.name == cityItem.name &&
                                it.city.latitude == cityItem.latitude &&
                                it.city.longitude == cityItem.longitude
                        }
                        CityWeatherRow(
                            city = cityItem,
                            temp = info?.temp,
                            code = info?.code,
                            isDay = info?.isDay ?: true,
                            onSelect = {
                                viewModel.selectCity(cityItem)
                                onDismiss()
                            },
                            onRemove = { viewModel.toggleFavorite(cityItem) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun CityWeatherRow(
    city: City,
    temp: Double?,
    code: Int?,
    isDay: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onSelect() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = city.subtitle()
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (temp != null) {
                val info = com.calendarweather.app.weather.WeatherCodes.info(code, isDay)
                Icon(
                    info.icon,
                    contentDescription = null,
                    tint = info.color,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = com.calendarweather.app.calendar.PersianDate.faTemp(temp),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = "حذف از علاقه‌مندی‌ها",
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}
