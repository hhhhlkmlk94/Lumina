package com.example.lumina.features.profiles

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.lumina.R
import com.example.lumina.core.database.Profile

/**
 * Screen for managing user profiles with unified dark forensic styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    onNavigateBack: () -> Unit,
    profilesViewModel: ProfilesViewModel = hiltViewModel()
) {
    val profiles by profilesViewModel.profiles.collectAsState(initial = emptyList())
    val currentProfileId by profilesViewModel.currentProfileId.collectAsState(initial = null)
    val context = LocalContext.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<Profile?>(null) }
    var profileNameInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.profiles_title),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    profileNameInput = ""
                    showAddDialog = true
                },
                containerColor = Color(0xFFBB86FC),
                contentColor = Color.Black
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_profile))
            }
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            if (showAddDialog) {
                ProfileNameDialog(
                    title = stringResource(R.string.new_profile),
                    confirmLabel = stringResource(R.string.action_create),
                    nameInput = profileNameInput,
                    onNameChange = { profileNameInput = it },
                    onDismiss = { showAddDialog = false },
                    onConfirm = {
                        if (profileNameInput.isNotBlank()) {
                            profilesViewModel.createProfile(profileNameInput)
                            showAddDialog = false
                            profileNameInput = ""
                        }
                    }
                )
            }

            editingProfile?.let { profile ->
                ProfileNameDialog(
                    title = stringResource(R.string.edit_profile),
                    confirmLabel = stringResource(R.string.action_save),
                    nameInput = profileNameInput,
                    onNameChange = { profileNameInput = it },
                    onDismiss = { editingProfile = null },
                    onConfirm = {
                        if (profileNameInput.isNotBlank()) {
                            profilesViewModel.updateProfile(profile.copy(name = profileNameInput.trim()))
                            editingProfile = null
                            profileNameInput = ""
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    ProfileListItem(
                        profile = profile,
                        isCurrent = profile.id == currentProfileId,
                        canDelete = profiles.size > 1,
                        onSwitch = {
                            profilesViewModel.switchProfile(profile.id)
                            onNavigateBack()
                        },
                        onDelete = {
                            profilesViewModel.deleteProfile(profile) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.profile_cannot_delete_last),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onEdit = {
                            profileNameInput = profile.name
                            editingProfile = profile
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    confirmLabel: String,
    nameInput: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = Color.White) },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.profile_name), color = Color.Gray) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFFBB86FC)
                )
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFBB86FC),
                    contentColor = Color.Black
                )
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = Color.White)
            }
        },
        containerColor = Color(0xFF1C1C1E),
        titleContentColor = Color.White,
        textContentColor = Color.White
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileListItem(
    profile: Profile,
    isCurrent: Boolean,
    canDelete: Boolean = true,
    onSwitch: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1C1C1E))
            .combinedClickable(
                onClick = onSwitch,
                onLongClick = onEdit
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = profile.name,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (isCurrent) {
            Text(
                text = stringResource(R.string.profile_current_suffix),
                color = Color(0xFFBB86FC),
                style = MaterialTheme.typography.bodySmall
            )
        }
        IconButton(onClick = onDelete, enabled = canDelete) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringResource(R.string.delete_profile),
                tint = if (canDelete) Color.Gray else Color.DarkGray
            )
        }
    }
}
