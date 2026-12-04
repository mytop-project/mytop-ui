package dev.mytop.gaming

/** Dispatches a game through the host's launcher and returns the host's launch outcome. */
fun interface GameLauncher<in Game, out Outcome> {
    suspend fun launch(game: Game): Outcome
}
