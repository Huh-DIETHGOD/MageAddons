package mageaddons.features.dungeon

object RunInformation {
    private val clearedLine = Regex("""(?i)Cleared:\s*(\d+)%\s*(?:\((\d+)\))?""")
    private val scoreLine = Regex("""(?i)^(?:Dungeon |Total )?Score:\s*(\d+)""")
    private val secretLine = Regex("""(?i)Secrets Found:\s*(\d+(?:\.\d+)?)(%)?(?:\s*/\s*(\d+))?""")
    private val cryptLine = Regex("""(?i)Crypts:\s*(\d+)""")
    private val deathLine = Regex("""(?i)Deaths:\s*\(?(\d+)""")
    private val puzzleLine = Regex("""(?i)Puzzles:\s*\(?(\d+)""")
    private val done = Regex("""\[\s*[✔✓]\s*]""")
    var score: Int? = null
    var cleared: Int? = null
    var secrets: Int? = null
    var totalSecrets: Int? = null
    var secretPercent: Double? = null
    var crypts = 0
    var deaths = 0
    var missingPuzzles = 0

    fun update(lines: List<String>) {
        // A score is authoritative only for the current sidebar/tab snapshot.
        score = null
        var count = 0
        var completed = 0
        for (line in lines) {
            clearedLine.find(line)?.let {
                cleared = it.groupValues[1].toIntOrNull()?.coerceIn(0, 100)
                it.groupValues[2].toIntOrNull()?.let { value -> score = value }
            }
            scoreLine.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let { score = it }
            secretLine.find(line)?.let {
                if (it.groupValues[2] == "%") secretPercent = it.groupValues[1].toDoubleOrNull()
                else {
                    secrets = it.groupValues[1].toIntOrNull()
                    it.groupValues[3].toIntOrNull()?.let { value -> totalSecrets = value }
                }
            }
            cryptLine.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let { crypts = it }
            deathLine.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let { deaths = it }
            puzzleLine.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let { count = it }
            if (done.containsMatchIn(line)) completed++
        }
        missingPuzzles = (count - completed).coerceAtLeast(0)
    }

    fun reset() {
        score = null
        cleared = null
        secrets = null
        totalSecrets = null
        secretPercent = null
        crypts = 0
        deaths = 0
        missingPuzzles = 0
    }
}
