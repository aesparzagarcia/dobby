package com.ares.ewe.presentation.ui.main.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ares.ewe.domain.model.FeaturedPlace
import com.ares.ewe.presentation.components.ClearFocusOnDrag
import com.ares.ewe.presentation.components.PinnedSearchHeader
import com.ares.ewe.presentation.components.TopEdgeFade
import com.ares.ewe.presentation.components.rememberCollapsingHeaderState
import com.ares.ewe.presentation.viewmodel.main.home.FeaturedPlacesViewModel
import kotlinx.coroutines.flow.drop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeaturedPlacesScreen(
    onBack: () -> Unit,
    onPlaceClick: (FeaturedPlace) -> Unit = {},
    viewModel: FeaturedPlacesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val filteredPlaces = remember(uiState.places, uiState.searchQuery, uiState.selectedCategory) {
        uiState.filteredPlaces
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        when {
            uiState.isLoading && uiState.places.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            uiState.errorMessage != null && uiState.places.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadFeaturedPlaces() }) {
                            Text("Reintentar")
                        }
                    }
                }
            }
            else -> {
                // Al cambiar de categoría la lista empieza desde arriba, con el encabezado visible.
                val listState = key(uiState.selectedCategory) { rememberLazyListState() }
                val headerState = rememberCollapsingHeaderState(listState)
                ClearFocusOnDrag(listState.interactionSource)
                // Al escribir, la lista regresa al primer resultado. `drop` conserva la posición al volver a la pantalla.
                LaunchedEffect(listState) {
                    snapshotFlow { uiState.searchQuery }
                        .drop(1)
                        .collect { listState.scrollToItem(0) }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    FeaturedPlacesBackRow(onBack = onBack)

                    PinnedSearchHeader(
                        state = headerState,
                        color = Color.White,
                        title = { FeaturedPlacesTitle() },
                        search = {
                            ShopDetailSearchBar(
                                query = uiState.searchQuery,
                                onQueryChange = viewModel::onSearchQueryChange,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        },
                        categories = {
                            HomeCategoryRow(
                                selected = uiState.selectedCategory,
                                onCategorySelected = viewModel::onCategorySelected,
                                modifier = Modifier.padding(bottom = 4.dp),
                                scale = 0.9f,
                                spreadToEdges = true,
                            )
                        },
                    )

                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { viewModel.refresh() },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .nestedScroll(headerState.nestedScrollConnection),
                    ) {
                        key(uiState.selectedCategory) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 24.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                if (filteredPlaces.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 48.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = when {
                                                    uiState.searchQuery.isNotBlank() ->
                                                        "Ningún lugar coincide con la búsqueda"
                                                    uiState.selectedCategory != HomeQuickCategory.All ->
                                                        "No hay lugares en esta categoría"
                                                    else -> "No hay restaurantes ni servicios disponibles"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 24.dp),
                                            )
                                        }
                                    }
                                } else {
                                    items(filteredPlaces, key = { it.id }) { place ->
                                        HomeFeaturedPlaceCard(
                                            place = place,
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = { onPlaceClick(place) },
                                            cardScale = 1f,
                                        )
                                    }
                                }
                            }
                            TopEdgeFade(scrollState = listState, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
