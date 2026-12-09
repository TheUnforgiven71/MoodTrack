package com.moodtrack.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

fun resolveTagIcon(iconKey: String): ImageVector = when (iconKey) {
    "fa-house" -> Icons.Default.Home
    "fa-briefcase" -> Icons.Default.Work
    "fa-tree" -> Icons.Default.Park
    "fa-bus" -> Icons.Default.DirectionsBus
    "fa-mug-hot" -> Icons.Default.LocalCafe
    "fa-user" -> Icons.Default.Person
    "fa-people-roof" -> Icons.Default.FamilyRestroom
    "fa-user-group" -> Icons.Default.Group
    "fa-heart" -> Icons.Default.Favorite
    "fa-building-user" -> Icons.Default.Business
    "fa-laptop" -> Icons.Default.Laptop
    "fa-utensils" -> Icons.Default.Restaurant
    "fa-bed" -> Icons.Default.Bed
    "fa-dumbbell" -> Icons.Default.FitnessCenter
    "fa-gamepad" -> Icons.Default.SportsEsports
    "fa-broom" -> Icons.Default.CleaningServices
    "fa-list-check" -> Icons.AutoMirrored.Filled.List
    "fa-person-walking" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "fa-ellipsis" -> Icons.Default.MoreHoriz
    "fa-star" -> Icons.Default.Star
    else -> Icons.AutoMirrored.Filled.Label
}
