package com.tit.nimonsapp.ui.home

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.common.sectionTitle
import com.tit.nimonsapp.ui.home.components.discoverFamiliesCard
import com.tit.nimonsapp.ui.home.components.discoverFamilyRow
import com.tit.nimonsapp.ui.home.components.emptyCard
import com.tit.nimonsapp.ui.home.components.homeHeader
import com.tit.nimonsapp.ui.home.components.myFamilyCard

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun homeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onGoToProfile: () -> Unit,
    onGoToCreateFamily: () -> Unit,
    onGoToFamilyDetail: (Int) -> Unit,
    onJoinFamily: (Int) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val avatarSize = if (isLandscape) 56.dp else 40.dp

    LaunchedEffect(state.meta.errorMessage) {
        state.meta.errorMessage?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val pullRefreshState =
        rememberPullRefreshState(
            refreshing = state.isRefreshing,
            onRefresh = onRefresh,
        )

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        homeHeader(
            onGoToProfile = onGoToProfile,
            profileInitial = state.me?.fullName?.firstProfileInitial() ?: "?",
            profileImageUrl = state.me?.profileImageUrl,
            isCompact = isLandscape,
            avatarSize = avatarSize,
        )

        Box(modifier = Modifier.weight(1f).pullRefresh(pullRefreshState)) {
            if (isLandscape) {
                Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    // Left Column: My Families
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        sectionTitle("My Families")
                        Spacer(modifier = Modifier.height(4.dp))

                        if (state.myFamilies.isEmpty() && state.meta.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(160.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator() }
                        } else if (state.myFamilies.isEmpty()) {
                            emptyCard("You are not in any family yet.")
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(state.myFamilies) { myFamilyCard(family = it, onClick = { onGoToFamilyDetail(it.id) }) }
                                item { Spacer(modifier = Modifier.height(16.dp)) }
                            }
                        }
                    }

                    // Right Column: Discover Families
                    Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        sectionTitle("Discover Families")
                        Spacer(modifier = Modifier.height(4.dp))

                        if (state.discoverFamilies.isEmpty() && state.meta.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator() }
                        } else if (state.discoverFamilies.isEmpty()) {
                            emptyCard("No families to discover right now.")
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(state.discoverFamilies) { family ->
                                    val shape = RoundedCornerShape(16.dp)
                                    Card(
                                        modifier = Modifier.fillMaxWidth().shadow(elevation = 1.dp, shape = shape),
                                        shape = shape,
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                    ) {
                                        discoverFamilyRow(family = family, onFamilyClick = onGoToFamilyDetail, onJoinClick = onJoinFamily)
                                    }
                                }
                                item { Spacer(modifier = Modifier.height(16.dp)) }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item { Spacer(modifier = Modifier.height(4.dp)) }

                    item { sectionTitle("My Families") }

                    item {
                        if (state.myFamilies.isEmpty() && state.meta.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(160.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator() }
                        } else if (state.myFamilies.isEmpty()) {
                            emptyCard("You are not in any family yet.")
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(state.myFamilies) { myFamilyCard(family = it, onClick = { onGoToFamilyDetail(it.id) }) }
                            }
                        }
                    }

                    item { sectionTitle("Discover Families") }

                    item {
                        if (state.discoverFamilies.isEmpty() && state.meta.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(220.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator() }
                        } else if (state.discoverFamilies.isEmpty()) {
                            emptyCard("No families to discover right now.")
                        } else {
                            discoverFamiliesCard(
                                families = state.discoverFamilies,
                                onFamilyClick = onGoToFamilyDetail,
                                onJoinClick = onJoinFamily,
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(96.dp)) }
                }
            }

            PullRefreshIndicator(
                refreshing = state.isRefreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
            )

            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 24.dp, bottom = 24.dp)
                        .size(42.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onGoToCreateFamily),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = "Create family",
                    tint = colorResource(R.color.nimons_green),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun String.firstProfileInitial(): String = trim().firstOrNull()?.uppercase() ?: "?"
