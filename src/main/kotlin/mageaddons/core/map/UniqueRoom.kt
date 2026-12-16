package mageaddons.core.map

class UniqueRoom(val room: Room) {
    val name get() = room.data.name
    val type get() = room.data.type
    val tiles = mutableSetOf<Pair<Int, Int>>()
    var hasMimic = false
    var state = RoomState.UNDISCOVERED
        private set

    fun addTile(tile: Room) {
        tiles.add(tile.x to tile.z)
        tile.uniqueRoom = this
        if (tile.state.ordinal < state.ordinal) state = tile.state
    }
}
