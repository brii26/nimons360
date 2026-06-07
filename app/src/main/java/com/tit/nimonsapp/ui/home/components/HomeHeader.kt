package com.tit.nimonsapp.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.CircleCropTransformation
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import androidx.compose.ui.unit.Dp

@Composable
fun homeHeader(
    onGoToProfile: () -> Unit,
    profileInitial: String,
    profileImageUrl: String? = null,
    isCompact: Boolean = false,
    avatarSize: Dp = 40.dp,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colorResource(R.color.white)),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isCompact) 4.dp else 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Nimons360",
                style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                fontSize = if (isCompact) 18.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Surface(
                onClick = onGoToProfile,
                shape = CircleShape,
                color = if (profileImageUrl != null) Color.Transparent else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(avatarSize),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    if (profileImageUrl != null) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        AsyncImage(
                            model =
                                ImageRequest
                                    .Builder(context)
                                    .data(Api.getFullUrl(profileImageUrl) + "?t=${System.currentTimeMillis()}")
                                    .transformations(CircleCropTransformation())
                                    .crossfade(true)
                                    .build(),
                            contentDescription = "Profile Photo",
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = profileInitial,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFBDBDBD)),
        )
    }
}
