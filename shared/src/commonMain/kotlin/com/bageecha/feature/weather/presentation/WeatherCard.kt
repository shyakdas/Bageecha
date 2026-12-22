package com.bageecha.feature.weather.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bageecha.feature.weather.domain.Weather
import com.bageecha.feature.weather.domain.WeatherPlace
import com.bageecha.feature.weather.domain.WeatherTip
import com.bageecha.resources.Res
import com.bageecha.resources.weather_add_town
import com.bageecha.resources.weather_line
import com.bageecha.resources.weather_loading
import com.bageecha.resources.weather_nothing_found
import com.bageecha.resources.weather_search
import com.bageecha.resources.weather_search_failed
import com.bageecha.resources.weather_search_hint
import com.bageecha.resources.weather_sheet_body
import com.bageecha.resources.weather_sheet_title
import com.bageecha.resources.weather_source
import com.bageecha.resources.weather_tip_dry
import com.bageecha.resources.weather_tip_hot
import com.bageecha.resources.weather_tip_mild
import com.bageecha.resources.weather_tip_rain
import com.bageecha.resources.weather_your_area
import com.bageecha.ui.accessibility.asHeading
import com.bageecha.ui.components.PrimaryButton
import com.bageecha.ui.location.rememberLocationPermission
import com.bageecha.ui.theme.Card
import com.bageecha.ui.theme.CareInk
import com.bageecha.ui.theme.CareWash
import com.bageecha.ui.theme.Danger
import com.bageecha.ui.theme.Dimens
import com.bageecha.ui.theme.Forest
import com.bageecha.ui.theme.InkMuted
import com.bageecha.ui.theme.InkSoft
import com.bageecha.ui.theme.Leaf
import com.bageecha.ui.theme.Outline
import com.bageecha.ui.theme.Paper
import com.bageecha.ui.theme.Shapes
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Today's weather line for the phone's rough location or the owner's town, or an offer to add the
 * town. Tapping it changes the town. With no town and no location permission, it asks for location
 * (a short note first, then the phone's own prompt or Settings).
 */
@Composable
fun WeatherCard(
    modifier: Modifier = Modifier,
    viewModel: WeatherViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val permission = rememberLocationPermission()
    LaunchedEffect(permission.isGranted) { viewModel.onLocationAccess(permission.isGranted) }
    WeatherChip(state, onClick = viewModel::onOpenSheet, modifier = modifier)
    if (state.askLocation) {
        LocationAskDialog(
            phoneCanAsk = permission.canAskPhone,
            onAllow = {
                viewModel.onLocationAskAnswered()
                if (permission.canAskPhone) permission.request() else permission.openSettings()
            },
            onNotNow = viewModel::onLocationAskAnswered,
        )
    }
    if (state.showSheet) {
        TownSheet(
            search = state.search,
            onQueryChanged = viewModel::onQueryChanged,
            onSearch = viewModel::onSearch,
            onPick = viewModel::onPlacePicked,
            onDismiss = viewModel::onCloseSheet,
        )
    }
}

@Composable
fun WeatherChip(
    state: WeatherUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weather = state.weather
    val (icon, text) = when {
        weather != null -> weather.tip.icon to weatherLine(weather)
        state.hasPlace || state.isLocating -> Icons.Rounded.Thermostat to stringResource(Res.string.weather_loading)
        else -> Icons.Rounded.LocationOn to stringResource(Res.string.weather_add_town)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(CareWash, Shapes.Tile)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap10),
    ) {
        Icon(icon, contentDescription = null, tint = CareInk, modifier = Modifier.size(Dimens.Icon))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = CareInk)
    }
}

@Composable
private fun weatherLine(weather: Weather): String {
    val tip = stringResource(weather.tip.text)
    // A place from the phone's location that couldn't be named.
    val place = weather.place.name.ifBlank { stringResource(Res.string.weather_your_area) }
    return stringResource(Res.string.weather_line, weather.temperatureCelsius, place, tip)
}

private val WeatherTip.text: StringResource
    get() = when (this) {
        WeatherTip.Rain -> Res.string.weather_tip_rain
        WeatherTip.Hot -> Res.string.weather_tip_hot
        WeatherTip.Dry -> Res.string.weather_tip_dry
        WeatherTip.Mild -> Res.string.weather_tip_mild
    }

private val WeatherTip.icon: ImageVector
    get() = when (this) {
        WeatherTip.Rain -> Icons.Rounded.Umbrella
        WeatherTip.Hot -> Icons.Rounded.WbSunny
        WeatherTip.Dry -> Icons.Rounded.WaterDrop
        WeatherTip.Mild -> Icons.Rounded.WbSunny
    }

/** Type a town, search, pick one of the matches. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TownSheet(
    search: TownSearch,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onPick: (WeatherPlace) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = Shapes.Sheet,
        containerColor = Paper,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = Dimens.Gap20),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap12),
        ) {
            Text(
                stringResource(Res.string.weather_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Forest,
                modifier = Modifier.asHeading(),
            )
            Text(
                stringResource(Res.string.weather_sheet_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSoft,
            )
            TownField(search.query, onQueryChanged, onSearch)
            PrimaryButton(onClick = onSearch, enabled = !search.isSearching, modifier = Modifier.fillMaxWidth()) {
                if (search.isSearching) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(Dimens.IconSmall))
                } else {
                    Text(stringResource(Res.string.weather_search))
                }
            }
            when {
                search.searchFailed -> Notice(stringResource(Res.string.weather_search_failed), Danger)
                search.nothingFound -> Notice(stringResource(Res.string.weather_nothing_found), InkSoft)
            }
            search.results.forEach { place -> PlaceRow(place, onClick = { onPick(place) }) }
            Text(
                stringResource(Res.string.weather_source),
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }
    }
}

@Composable
private fun Notice(
    text: String,
    color: Color,
) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}

@Composable
private fun PlaceRow(
    place: WeatherPlace,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Card, Shapes.Tile)
            .border(1.dp, Outline, Shapes.Tile)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.Gap16, vertical = Dimens.Gap12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap12),
    ) {
        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Leaf)
        Column(Modifier.weight(1f)) {
            Text(place.name, style = MaterialTheme.typography.titleMedium, color = Forest)
            place.region?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = InkSoft) }
        }
    }
}

@Composable
private fun TownField(
    query: String,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChanged,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(stringResource(Res.string.weather_search_hint), color = InkMuted) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSoft) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        shape = Shapes.Tile,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Card,
            unfocusedContainerColor = Card,
            focusedBorderColor = Leaf,
            unfocusedBorderColor = Outline,
            cursorColor = Leaf,
        ),
    )
}
