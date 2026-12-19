package com.calendarweather.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.data.City
import com.calendarweather.app.data.LocationHelper
import com.calendarweather.app.weather.GeoResult
import kotlinx.coroutines.delay

/**
 * برگه پایینی جستجوی شهر: جستجو در هزاران شهر جهان، تشخیص موقعیت با GPS،
 * انتخاب شهر و مدیریت شهرهای علاقه‌مندی.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchSheet(viewModel: MainViewModel, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val results by viewModel.searchResults.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val searching by viewModel.searching.collectAsState()
    val context = LocalContext.current
    var locating by remember { mutableStateOf(false) }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            locating = true
            LocationHelper.fetchCity(context) { found ->
                locating = false
                if (found != null) {
                    viewModel.selectCity(found)
                    onDismiss()
                } else {
                    Toast.makeText(
                        context,
                        "موقعیت پیدا نشد؛ موقعیت‌یاب گوشی را روشن کنید و دوباره تلاش کنید",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        } else {
            Toast.makeText(context, "برای تشخیص خودکار شهر، مجوز موقعیت را بدهید", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(query) {
        if (query.length >= 2) {
            delay(400) // مکث کوتاه برای جلوگیری از جستجوی حرف‌به‌حرف
            viewModel.search(query)
        } else {
            viewModel.clearSearch()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {

            Text(
                text = "انتخاب شهر",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.padding(4.dp))

            // تشخیص خودکار شهر با موقعیت گوشی
            OutlinedButton(
                onClick = {
                    locationPermission.launch(
                        arrayOf(
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                            android.Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                if (locating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                } else {
                    Icon(
                        Icons.Filled.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("موقعیت من (تشخیص خودکار شهر)")
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("نام شهر را بنویسید؛ مثلاً مشهد") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true
            )

            if (favorites.isNotEmpty()) {
                Spacer(modifier = Modifier.padding(6.dp))
                Text(
                    text = "شهرهای علاقه‌مندی",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(modifier = Modifier.heightIn(max = 160.dp)) {
                    itemsIndexed(favorites) { _, cityItem ->
                        CityRow(
                            title = cityItem.name,
                            subtitle = cityItem.subtitle(),
                            isFavorite = true,
                            onClick = {
                                viewModel.selectCity(cityItem)
                                onDismiss()
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(cityItem) }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            }

            Spacer(modifier = Modifier.padding(6.dp))

            Text(
                text = if (query.length < 2) "حداقل دو حرف بنویسید…" else "نتایج جستجو",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (searching) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    itemsIndexed(results) { _, geoResult ->
                        val cityItem = geoResult.toCity()
                        CityRow(
                            title = cityItem.name,
                            subtitle = cityItem.subtitle(),
                            isFavorite = viewModel.isFavorite(cityItem),
                            onClick = {
                                viewModel.selectCity(cityItem)
                                onDismiss()
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(cityItem) }
                        )
                    }
                }
                if (results.isEmpty() && query.length >= 2) {
                    Text(
                        text = "شهری با این نام پیدا نشد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.padding(12.dp))
        }
    }
}

private fun GeoResult.toCity(): City = City(
    name = name ?: "نامشخص",
    country = country,
    admin1 = admin1,
    latitude = latitude,
    longitude = longitude
)

@Composable
private fun CityRow(
    title: String,
    subtitle: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (isFavorite) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها",
                tint = if (isFavorite) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
