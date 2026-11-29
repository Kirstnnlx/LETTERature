package com.example.letterature

import java.io.Serializable

data class StickerState(
    val filename: String,
    val centerX: Float,
    val centerY: Float,
    val size: Float,
    val rotation: Float
) : Serializable

data class EditorState(
    val message: String,
    val template: String?,
    val paperColor: Int?,
    val paperTintOpacity: Int,
    val textColor: Int,
    val textColorChosen: Boolean,
    val fontId: String,
    val fontSize: Int,
    val bold: Boolean,
    val italic: Boolean,
    val underline: Boolean,
    val alignment: Int,
    val stickers: List<StickerState> = emptyList()
) : Serializable

class EditorHistory(
    private val maxHistorySize: Int = 50
) {

    private val undoStack = mutableListOf<EditorState>()
    private val redoStack = mutableListOf<EditorState>()

    private var currentState: EditorState? = null

    init {
        require(maxHistorySize > 0)
    }

    fun initialize(state: EditorState) {
        undoStack.clear()
        redoStack.clear()
        currentState = state
    }

    fun record(state: EditorState) {

        val previousState = currentState

        if (previousState == null) {
            initialize(state)
            return
        }

        if (previousState == state) return

        undoStack.add(previousState)

        if (undoStack.size > maxHistorySize) {
            undoStack.removeAt(0)
        }

        currentState = state
        redoStack.clear()
    }

    fun undo(): EditorState? {

        if (!canUndo()) return null

        currentState?.let {
            redoStack.add(it)
        }

        currentState = undoStack.removeAt(
            undoStack.lastIndex
        )

        return currentState
    }

    fun redo(): EditorState? {

        if (!canRedo()) return null

        currentState?.let {
            undoStack.add(it)
        }

        currentState = redoStack.removeAt(
            redoStack.lastIndex
        )

        return currentState
    }

    fun canUndo(): Boolean {
        return undoStack.isNotEmpty()
    }

    fun canRedo(): Boolean {
        return redoStack.isNotEmpty()
    }
}