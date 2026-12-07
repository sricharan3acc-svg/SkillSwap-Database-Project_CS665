package edu.wsu.skillswap

object DevFlags {
    // false = fixed save (plain UPDATE).
    // true  = the original save using Room's REPLACE strategy, which deletes a post's
    //         availability days when you edit only the level or status.
    // Flip to true to reproduce the Check-in 3 abstraction roadblock.
    const val USE_REPLACE_SAVE = false
}
