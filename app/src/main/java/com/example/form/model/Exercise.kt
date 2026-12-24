package com.example.form.model

data class Point(val x: Float, val y: Float)

data class CharacterPose(
    val head: Point,
    val shoulderLeft: Point,
    val shoulderRight: Point,
    val elbowLeft: Point,
    val elbowRight: Point,
    val handLeft: Point,
    val handRight: Point,
    val hipLeft: Point,
    val hipRight: Point,
    val kneeLeft: Point,
    val kneeRight: Point,
    val footLeft: Point,
    val footRight: Point,
)

enum class Equipment {
    NONE,
    RINGS,
}

enum class ExerciseGroup(val title: String) {
    RINGS("Rings"),
    STRENGTH("Strength"),
}

data class Exercise(
    val id: String,
    val name: String,
    val description: String,
    val pose: CharacterPose? = null,
    val equipment: Equipment = Equipment.RINGS,
    val group: ExerciseGroup = ExerciseGroup.RINGS,
    val loopSeconds: Int = 8,
)

object ExerciseLibrary {
    val exercises: List<Exercise> = listOf(
        Exercise(
            id = "ring-support",
            name = "Ring Support",
            description = "Held tall",
            loopSeconds = 7,
            pose = CharacterPose(
                Point(500f, 275f),
                Point(430f, 390f), Point(570f, 390f),
                Point(380f, 330f), Point(620f, 330f),
                Point(365f, 245f), Point(635f, 245f),
                Point(440f, 505f), Point(560f, 505f),
                Point(410f, 665f), Point(590f, 665f),
                Point(395f, 820f), Point(605f, 820f),
            ),
        ),
        Exercise(
            id = "l-sit",
            name = "L-Sit",
            description = "Legs level",
            loopSeconds = 6,
            pose = CharacterPose(
                Point(500f, 290f),
                Point(430f, 405f), Point(570f, 405f),
                Point(390f, 365f), Point(610f, 365f),
                Point(365f, 310f), Point(635f, 310f),
                Point(440f, 520f), Point(560f, 520f),
                Point(315f, 620f), Point(685f, 620f),
                Point(190f, 620f), Point(810f, 620f),
            ),
        ),
        Exercise(
            id = "front-lever",
            name = "Front Lever",
            description = "Flat and still",
            pose = CharacterPose(
                Point(790f, 500f),
                Point(650f, 500f), Point(650f, 500f),
                Point(630f, 405f), Point(630f, 595f),
                Point(620f, 330f), Point(620f, 670f),
                Point(520f, 500f), Point(520f, 500f),
                Point(390f, 500f), Point(390f, 500f),
                Point(230f, 500f), Point(230f, 500f),
            ),
        ),
        Exercise(
            id = "iron-cross",
            name = "Iron Cross",
            description = "Arms wide",
            loopSeconds = 7,
            pose = CharacterPose(
                Point(500f, 330f),
                Point(450f, 445f), Point(550f, 445f),
                Point(300f, 445f), Point(700f, 445f),
                Point(155f, 445f), Point(845f, 445f),
                Point(465f, 560f), Point(535f, 560f),
                Point(440f, 700f), Point(560f, 700f),
                Point(410f, 850f), Point(590f, 850f),
            ),
        ),
        Exercise(
            id = "skin-the-cat",
            name = "Skin the Cat",
            description = "A slow turn",
            loopSeconds = 18,
            pose = CharacterPose(
                Point(500f, 650f),
                Point(430f, 520f), Point(570f, 520f),
                Point(400f, 410f), Point(600f, 410f),
                Point(430f, 290f), Point(570f, 290f),
                Point(440f, 620f), Point(560f, 620f),
                Point(410f, 720f), Point(590f, 720f),
                Point(385f, 830f), Point(615f, 830f),
            ),
        ),
        Exercise(
            id = "tuck-hang",
            name = "Tuck Hang",
            description = "Knees drawn up",
            pose = CharacterPose(
                Point(500f, 360f),
                Point(430f, 470f), Point(570f, 470f),
                Point(390f, 390f), Point(610f, 390f),
                Point(365f, 300f), Point(635f, 300f),
                Point(445f, 590f), Point(555f, 590f),
                Point(405f, 690f), Point(595f, 690f),
                Point(455f, 790f), Point(545f, 790f),
            ),
        ),
        Exercise("squat", "Squat", "Controlled depth", group = ExerciseGroup.STRENGTH, loopSeconds = 6, equipment = Equipment.NONE),
        Exercise("bench-press", "Bench Press", "Steady press", group = ExerciseGroup.STRENGTH, loopSeconds = 5, equipment = Equipment.NONE),
        Exercise("deadlift", "Deadlift", "Ground to standing", group = ExerciseGroup.STRENGTH, loopSeconds = 6, equipment = Equipment.NONE),
        Exercise("overhead-press", "Overhead Press", "Press overhead", group = ExerciseGroup.STRENGTH, loopSeconds = 6, equipment = Equipment.NONE),
        Exercise("dips", "Dips", "Controlled descent", group = ExerciseGroup.STRENGTH, loopSeconds = 5, equipment = Equipment.NONE),
        Exercise("pull-up", "Pull-up", "Pull and lower", group = ExerciseGroup.STRENGTH, loopSeconds = 6, equipment = Equipment.NONE),
    )
}
