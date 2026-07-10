package com.synode.app.ui.viewmodel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.synode.app.data.repository.SynodeRepository
import com.synode.app.domain.model.Node
import com.synode.app.domain.model.Task
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class SynodeTab {
    HOME, LIGHT, ADD, PHOTO, PROFILE
}

@HiltViewModel
class SynodeViewModel @Inject constructor(
    private val repository: SynodeRepository
) : ViewModel() {

    private val _authState = MutableStateFlow(repository.currentUser)
    val authState: StateFlow<com.google.firebase.auth.FirebaseUser?> = _authState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _nodes = MutableStateFlow<List<Node>>(emptyList())
    val nodes: StateFlow<List<Node>> = _nodes.asStateFlow()

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _selectedNodeId = MutableStateFlow<String?>(null)
    val selectedNode = derivedStateOf {
        _nodes.value.find { it.id == _selectedNodeId.value }
    }

    private val _selectedTab = MutableStateFlow(SynodeTab.HOME)
    val selectedTab: StateFlow<SynodeTab> = _selectedTab.asStateFlow()

    init {
        viewModelScope.launch {
            repository.authState().collect { user ->
                _authState.value = user
                if (user != null) {
                    startListening()
                } else {
                    _nodes.value = emptyList()
                    _tasks.value = emptyList()
                }
            }
        }
    }

    private fun startListening() {
        viewModelScope.launch {
            repository.listenNodes().collect { _nodes.value = it }
        }
        viewModelScope.launch {
            repository.listenTasks().collect { _tasks.value = it }
        }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                repository.signIn(email, password)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Sign in failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signUp(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                repository.signUp(email, password)
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Sign up failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun signOut() {
        repository.signOut()
    }

    fun selectTab(tab: SynodeTab) {
        _selectedTab.value = tab
    }

    fun selectNode(node: Node?) {
        _selectedNodeId.value = node?.id
    }

    fun updateNodePosition(nodeId: String, newPosition: Offset) {
        val index = _nodes.value.indexOfFirst { it.id == nodeId }
        if (index != -1) {
            val updated = _nodes.value.toMutableList().apply {
                set(index, _nodes.value[index].copy(position = newPosition))
            }
            _nodes.value = updated
            viewModelScope.launch {
                _nodes.value.find { it.id == nodeId }?.let { repository.saveNode(it) }
            }
        }
    }

    fun addNode(parentId: String?, title: String = "New Category", icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Category) {
        val parentNode = _nodes.value.find { it.id == parentId }
        val position = if (parentNode != null) {
            parentNode.position.copy(y = parentNode.position.y + 300f)
        } else {
            Offset(400f, 200f)
        }
        val node = Node(
            id = java.util.UUID.randomUUID().toString(),
            title = title,
            icon = icon,
            position = position,
            parentId = parentId,
            colorType = "WHITE"
        )
        _nodes.value = _nodes.value + node
        viewModelScope.launch { repository.saveNode(node) }
    }

    fun deleteNode(nodeId: String) {
        val idsToDelete = mutableSetOf(nodeId)
        var lastSize = 0
        while (idsToDelete.size > lastSize) {
            lastSize = idsToDelete.size
            val children = _nodes.value.filter { it.parentId in idsToDelete }.map { it.id }
            idsToDelete.addAll(children)
        }
        _nodes.value = _nodes.value.filter { it.id !in idsToDelete }
        _tasks.value = _tasks.value.filter { it.nodeId !in idsToDelete }
        if (_selectedNodeId.value in idsToDelete) {
            _selectedNodeId.value = null
        }
        viewModelScope.launch {
            idsToDelete.forEach { repository.deleteNode(it) }
            _tasks.value.filter { it.nodeId in idsToDelete }.forEach { repository.deleteTask(it.id) }
        }
    }

    fun duplicateNode(nodeId: String) {
        val nodeToDuplicate = _nodes.value.find { it.id == nodeId }
        if (nodeToDuplicate != null) {
            val newNode = nodeToDuplicate.copy(
                id = java.util.UUID.randomUUID().toString(),
                position = nodeToDuplicate.position + Offset(100f, 100f)
            )
            _nodes.value = _nodes.value + newNode
            viewModelScope.launch { repository.saveNode(newNode) }
        }
    }

    fun updateNodeTitle(nodeId: String, newTitle: String) {
        val index = _nodes.value.indexOfFirst { it.id == nodeId }
        if (index != -1) {
            val updated = _nodes.value.toMutableList().apply {
                set(index, _nodes.value[index].copy(title = newTitle))
            }
            _nodes.value = updated
            viewModelScope.launch { repository.saveNode(_nodes.value[index]) }
        }
    }

    fun updateNodeIcon(nodeId: String, newIcon: androidx.compose.ui.graphics.vector.ImageVector) {
        val index = _nodes.value.indexOfFirst { it.id == nodeId }
        if (index != -1) {
            val updated = _nodes.value.toMutableList().apply {
                set(index, _nodes.value[index].copy(icon = newIcon, emoji = null))
            }
            _nodes.value = updated
            viewModelScope.launch { repository.saveNode(_nodes.value[index]) }
        }
    }

    fun updateNodeEmoji(nodeId: String, newEmoji: String) {
        val index = _nodes.value.indexOfFirst { it.id == nodeId }
        if (index != -1) {
            val updated = _nodes.value.toMutableList().apply {
                set(index, _nodes.value[index].copy(emoji = newEmoji, icon = null))
            }
            _nodes.value = updated
            viewModelScope.launch { repository.saveNode(_nodes.value[index]) }
        }
    }

    fun addTask(nodeId: String, title: String, dueDate: Long? = null) {
        val task = Task(java.util.UUID.randomUUID().toString(), nodeId, title, false, dueDate)
        _tasks.value = _tasks.value + task
        viewModelScope.launch { repository.saveTask(task) }
    }

    fun deleteTask(taskId: String) {
        _tasks.value = _tasks.value.filter { it.id != taskId }
        viewModelScope.launch { repository.deleteTask(taskId) }
    }

    fun toggleTaskCompletion(taskId: String) {
        val index = _tasks.value.indexOfFirst { it.id == taskId }
        if (index != -1) {
            val updated = _tasks.value.toMutableList().apply {
                set(index, _tasks.value[index].copy(isCompleted = !_tasks.value[index].isCompleted))
            }
            _tasks.value = updated
            viewModelScope.launch { repository.saveTask(_tasks.value[index]) }
        }
    }

    fun updateTaskDueDate(taskId: String, date: Long?) {
        val index = _tasks.value.indexOfFirst { it.id == taskId }
        if (index != -1) {
            val updated = _tasks.value.toMutableList().apply {
                set(index, _tasks.value[index].copy(dueDate = date))
            }
            _tasks.value = updated
            viewModelScope.launch { repository.saveTask(_tasks.value[index]) }
        }
    }
}
