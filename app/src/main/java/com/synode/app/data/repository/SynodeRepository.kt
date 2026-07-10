package com.synode.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.synode.app.domain.model.Node
import com.synode.app.domain.model.Task
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SynodeRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    val currentUser: FirebaseUser? get() = auth.currentUser

    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun signUp(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    fun signOut() {
        auth.signOut()
    }

    private fun userNodesRef() = currentUser?.let {
        firestore.collection("users").document(it.uid).collection("nodes")
    }

    private fun userTasksRef() = currentUser?.let {
        firestore.collection("users").document(it.uid).collection("tasks")
    }

    suspend fun saveNodes(nodes: List<Node>) {
        userNodesRef()?.let { ref ->
            nodes.forEach { node ->
                ref.document(node.id).set(node, SetOptions.merge()).await()
            }
        }
    }

    suspend fun saveNode(node: Node) {
        userNodesRef()?.document(node.id)?.set(node, SetOptions.merge())?.await()
    }

    suspend fun deleteNode(nodeId: String) {
        userNodesRef()?.document(nodeId)?.delete()?.await()
    }

    fun listenNodes(): Flow<List<Node>> = callbackFlow {
        val ref = userNodesRef()
        if (ref == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val nodes = snapshot?.documents?.mapNotNull { it.toObject(Node::class.java) } ?: emptyList()
            trySend(nodes)
        }
        awaitClose { registration.remove() }
    }

    suspend fun saveTasks(tasks: List<Task>) {
        userTasksRef()?.let { ref ->
            tasks.forEach { task ->
                ref.document(task.id).set(task, SetOptions.merge()).await()
            }
        }
    }

    suspend fun saveTask(task: Task) {
        userTasksRef()?.document(task.id)?.set(task, SetOptions.merge())?.await()
    }

    suspend fun deleteTask(taskId: String) {
        userTasksRef()?.document(taskId)?.delete()?.await()
    }

    fun listenTasks(): Flow<List<Task>> = callbackFlow {
        val ref = userTasksRef()
        if (ref == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val tasks = snapshot?.documents?.mapNotNull { it.toObject(Task::class.java) } ?: emptyList()
            trySend(tasks)
        }
        awaitClose { registration.remove() }
    }
}
