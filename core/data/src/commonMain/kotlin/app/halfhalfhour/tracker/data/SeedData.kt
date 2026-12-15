package app.halfhalfhour.tracker.data

/** Starting categories and actions. Users can change or archive all of it. Source: shared/domain-model.md. */
data class SeedData(val categories: List<SeedCategory>) {
    data class SeedCategory(
        val name: String,
        val colorHex: String,
        val description: String,
        val isLeak: Boolean,
        val actions: List<SeedAction>,
    )

    data class SeedAction(val name: String, val isSleep: Boolean = false)

    companion object {
        private fun actions(vararg names: String) = names.map { SeedAction(it) }

        val Default = SeedData(
            listOf(
                SeedCategory(
                    "High-Leverage / Output", "#D1FAE5", "Deep focus, building, career output", false,
                    actions("Deep Work", "Work", "Create sheets", "Build / Code", "Reading", "Sorting info / notes", "Logging stats", "Planning"),
                ),
                SeedCategory(
                    "Health & Recovery", "#DBEAFE", "Sleep, exercise, nutrition, dog walk", false,
                    listOf(SeedAction("Sleep", isSleep = true)) + actions("Gym / Climbing", "Walking/PoGo", "Walk dog", "Meal / Prep"),
                ),
                SeedCategory(
                    "Low-Leverage / Leaks", "#FEE2E2", "Time sinks, distractions, doomscrolling", true,
                    actions("Doomscroll", "Ps5", "Gaming", "Idle / Distracted"),
                ),
                SeedCategory(
                    "Life / Admin", "#FEF3C7", "Errands, social, personal maintenance", false,
                    actions("Errands / Commute", "Social", "Partner / Family", "Friends", "Social events", "Networking", "Cleaning"),
                ),
                SeedCategory(
                    "Education/Upskilling", "#CFFAFE", "Leetcode, focussed learning time", false,
                    actions("Leetcode"),
                ),
            ),
        )
    }
}
