package com.example.facenavi.core.dwell

enum class DwellState {
    IDLE,       // Not hovering
    HOVERING,   // Cursor is within radius and counting down
    TRIGGERED   // Dwell time reached, click triggered
}
