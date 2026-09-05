package dev.samandar.propertymanager.ui.screens.dashboard.arxivScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.samandar.propertymanager.R
import dev.samandar.propertymanager.ui.screens.dashboard.components.CustomBackIcon
import dev.samandar.propertymanager.ui.screens.tenant.EmptyState
import dev.samandar.propertymanager.ui.screens.tenant.GroupHeader
import dev.samandar.propertymanager.ui.screens.tenant.TenantSearchBar
import dev.samandar.propertymanager.ui.screens.tenant.tenantItems
import dev.samandar.propertymanager.viewmodel.tenant.TenantDetailsViewModel
import dev.samandar.propertymanager.viewmodel.tenant.TenantListViewModel

/**
 * Arxivdagi (shartnomasi FINISHED bo'lgan) ijarachilar ro'yxati.
 *
 * MUHIM: alohida ViewModel yozilmagan — xuddi [TenantListScreen] ishlatgan
 * [TenantListViewModel] qayta ishlatiladi, chunki u allaqachon `uiState.archived`
 * ro'yxatini (qidiruv filtri bilan birga) hisoblab beradi. Shu bilan ikkala
 * ekranda ham arxiv ro'yxati har doim bir xil, ikkilanmasdan hisoblanadi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArxivScreen(
    viewModel: TenantListViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onTenantClick: (Int) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    navigationIcon = { CustomBackIcon(onClick = onBackClick) },
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                stringResource(R.string.archive_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.archive_subtitle, uiState.archived.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Arxivda ham qidirish foydali — TenantListScreen'dagi bilan
                // bir xil searchQuery/setSearchQuery ishlatiladi.
                TenantSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::setSearchQuery,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> {
                Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            }

            uiState.archived.isEmpty() -> {
                EmptyState(uiState.searchQuery, Modifier.padding(padding))
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        GroupHeader(
                            stringResource(R.string.tenant_group_archived),
                            uiState.archived.size,
                            MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    tenantItems(uiState.archived, onTenantClick, dimmed = true)
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}