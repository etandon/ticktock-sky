package com.ticktocksky.app.data

import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest

/**
 * Curated daily routine story quests for Pip the Owl across all 5 Montessori stages.
 * Roughly 75% constructive SET_CLOCK (active hand rotation) + 25% tactile READ_CLOCK checks.
 */
object QuestRepository {

    val allQuests: List<StoryQuest> = listOf(
        // ==================== STAGE 1: HOUR EXPLORERS (Hour-Hand Only!) ====================
        StoryQuest(
            id = "s1_wake",
            stage = SkillStage.STAGE_1_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 7f * 60f,
            startTotalMinutes = 5f * 60f,
            title = "Wake Up Pip!",
            prompt = "Set 7 o'clock for sunrise!",
            spokenPrompt = "Good morning! Move the short arrow to 7 o'clock.",
            celebrationText = "Good morning, Pip!",
            emoji = "☀️"
        ),
        StoryQuest(
            id = "s1_pancakes",
            stage = SkillStage.STAGE_1_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 8f * 60f,
            startTotalMinutes = 6f * 60f,
            title = "Pancake Breakfast",
            prompt = "Set 8 o'clock for warm pancakes!",
            spokenPrompt = "Pancake time! Slide the short arrow to 8 o'clock.",
            celebrationText = "Pancakes are ready!",
            emoji = "🥞"
        ),
        StoryQuest(
            id = "s1_picnic",
            stage = SkillStage.STAGE_1_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 12f * 60f,
            startTotalMinutes = 9f * 60f,
            title = "Treehouse Picnic",
            prompt = "Set 12 o'clock for lunch!",
            spokenPrompt = "For lunch, point the short arrow up to 12.",
            celebrationText = "Picnic blanket out!",
            emoji = "🥪"
        ),
        StoryQuest(
            id = "s1_read_swing",
            stage = SkillStage.STAGE_1_HOURS,
            type = QuestType.READ_CLOCK,
            targetTotalMinutes = 15f * 60f,
            startTotalMinutes = 15f * 60f,
            title = "Park Swing Check",
            prompt = "What o'clock is Pip's swing time?",
            spokenPrompt = "Look at the short arrow. What hour does it show?",
            celebrationText = "3 o'clock swing time!",
            emoji = "🌳"
        ),
        StoryQuest(
            id = "s1_story",
            stage = SkillStage.STAGE_1_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 18f * 60f,
            startTotalMinutes = 15f * 60f,
            title = "Sunset Soup",
            prompt = "Set 6 o'clock for cozy soup!",
            spokenPrompt = "For dinner, move the short arrow to 6 o'clock.",
            celebrationText = "Cozy soup time!",
            emoji = "🍲"
        ),
        StoryQuest(
            id = "s1_bedtime",
            stage = SkillStage.STAGE_1_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 20f * 60f,
            startTotalMinutes = 18f * 60f,
            title = "Firefly Bedtime",
            prompt = "Set 8 o'clock for sleepy stars!",
            spokenPrompt = "Bedtime! Move the short arrow to 8 o'clock.",
            celebrationText = "Sweet dreams, Pip!",
            emoji = "🌙"
        ),

        // ==================== STAGE 2: HALF-PAST HEROES ====================
        StoryQuest(
            id = "s2_stretch",
            stage = SkillStage.STAGE_2_HALF_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 7f * 60f + 30f,
            startTotalMinutes = 7f * 60f,
            title = "Wing Stretch",
            prompt = "Set half past 7 (7:30)!",
            spokenPrompt = "For half past 7, move the star hand to 6.",
            celebrationText = "Big fluffy stretch!",
            emoji = "🌅"
        ),
        StoryQuest(
            id = "s2_berries",
            stage = SkillStage.STAGE_2_HALF_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 9f * 60f + 30f,
            startTotalMinutes = 8f * 60f,
            title = "Berry Basket",
            prompt = "Set 9:30 to pick berries!",
            spokenPrompt = "Berry time! Set the clock to half past 9.",
            celebrationText = "Basket full of berries!",
            emoji = "🫐"
        ),
        StoryQuest(
            id = "s2_train",
            stage = SkillStage.STAGE_2_HALF_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 15f * 60f + 30f,
            startTotalMinutes = 14f * 60f,
            title = "Firefly Train",
            prompt = "Set 3:30 to catch the train!",
            spokenPrompt = "Set the clock to 3 30. That's half past 3.",
            celebrationText = "Choo-choo! All aboard!",
            emoji = "🚂"
        ),
        StoryQuest(
            id = "s2_read_bath",
            stage = SkillStage.STAGE_2_HALF_HOURS,
            type = QuestType.READ_CLOCK,
            targetTotalMinutes = 18f * 60f + 30f,
            startTotalMinutes = 18f * 60f + 30f,
            title = "Bubble Splash",
            prompt = "What time is Pip's bubble bath?",
            spokenPrompt = "It's bath time! What time does the clock show?",
            celebrationText = "Half past 6 bubbles!",
            emoji = "🫧"
        ),
        StoryQuest(
            id = "s2_lullaby",
            stage = SkillStage.STAGE_2_HALF_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 20f * 60f + 30f,
            startTotalMinutes = 19f * 60f + 30f,
            title = "Moon Lullaby",
            prompt = "Set 8:30 for bedtime story!",
            spokenPrompt = "Set the clock to half past 8 for bed.",
            celebrationText = "Cozy story time!",
            emoji = "📖"
        ),

        // ==================== STAGE 3: QUARTER CREW ====================
        StoryQuest(
            id = "s3_bus",
            stage = SkillStage.STAGE_3_QUARTERS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 8f * 60f + 15f,
            startTotalMinutes = 8f * 60f,
            title = "Treehouse Express",
            prompt = "Set quarter past 8 (8:15)!",
            spokenPrompt = "Set the clock to 8 15. That's quarter past 8.",
            celebrationText = "Glider taking off!",
            emoji = "🚌"
        ),
        StoryQuest(
            id = "s3_music",
            stage = SkillStage.STAGE_3_QUARTERS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 10f * 60f + 45f,
            startTotalMinutes = 10f * 60f,
            title = "Marimba Jam",
            prompt = "Set quarter to 11 (10:45)!",
            spokenPrompt = "Set the clock to 10 45. That's quarter to 11.",
            celebrationText = "Ding-dong marimba time!",
            emoji = "🎵"
        ),
        StoryQuest(
            id = "s3_kite",
            stage = SkillStage.STAGE_3_QUARTERS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 14f * 60f + 15f,
            startTotalMinutes = 13f * 60f + 30f,
            title = "Windy Kite Hill",
            prompt = "Set quarter past 2 (2:15)!",
            spokenPrompt = "Let's fly a kite! Set the clock to quarter past 2.",
            celebrationText = "Up, up in the sky!",
            emoji = "🪁"
        ),
        StoryQuest(
            id = "s3_read_pie",
            stage = SkillStage.STAGE_3_QUARTERS,
            type = QuestType.READ_CLOCK,
            targetTotalMinutes = 16f * 60f + 45f,
            startTotalMinutes = 16f * 60f + 45f,
            title = "Grandma's Pie Timer",
            prompt = "What time is berry pie done?",
            spokenPrompt = "Look at the short arrow. What time does the clock show?",
            celebrationText = "4:45 — warm berry pie!",
            emoji = "🥧"
        ),
        StoryQuest(
            id = "s3_stars",
            stage = SkillStage.STAGE_3_QUARTERS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 19f * 60f + 45f,
            startTotalMinutes = 19f * 60f,
            title = "Telescope Sky",
            prompt = "Set 7:45 for stargazing!",
            spokenPrompt = "Set the clock to 7 45. That's quarter to 8.",
            celebrationText = "Look at that shooting star!",
            emoji = "🔭"
        ),

        // ==================== STAGE 4: FIVE-MINUTE FLYERS ====================
        StoryQuest(
            id = "s4_mail",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 9f * 60f + 5f,
            startTotalMinutes = 9f * 60f,
            title = "Acorn Mail",
            prompt = "Set 9:05 for the mail bird!",
            spokenPrompt = "Mail time! Set the clock to 9 oh 5.",
            celebrationText = "Special delivery!",
            emoji = "✉️"
        ),
        StoryQuest(
            id = "s4_soccer",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 13f * 60f + 20f,
            startTotalMinutes = 13f * 60f,
            title = "Meadow Kickoff",
            prompt = "Set 1:20 for kickoff!",
            spokenPrompt = "Set the clock to 1 20 for soccer.",
            celebrationText = "Goal for Team Pip!",
            emoji = "⚽"
        ),
        StoryQuest(
            id = "s4_icecream",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 15f * 60f + 40f,
            startTotalMinutes = 15f * 60f + 10f,
            title = "Cloud Cone Bell",
            prompt = "Set 3:40 for icy treats!",
            spokenPrompt = "Ice cream time! Set the clock to 3 40.",
            celebrationText = "Double scoop hooray!",
            emoji = "🍦"
        ),
        StoryQuest(
            id = "s4_read_sunset",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.READ_CLOCK,
            targetTotalMinutes = 16f * 60f + 55f,
            startTotalMinutes = 16f * 60f + 55f,
            title = "Tricky Hour-Yard!",
            prompt = "Careful! What time is shown?",
            spokenPrompt = "Has the short arrow crossed the next hour? What time is it?",
            celebrationText = "4:55! Master detective!",
            emoji = "🔍"
        ),
        StoryQuest(
            id = "s4_rocket",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 18f * 60f + 50f,
            startTotalMinutes = 18f * 60f + 15f,
            title = "Firefly Rocket",
            prompt = "Set 6:50 for sky lanterns!",
            spokenPrompt = "Set the clock to 6 50 for the lanterns.",
            celebrationText = "Lanterns floating high!",
            emoji = "🏮"
        ),

        // ==================== STAGE 5: MINUTE MASTERS ====================
        StoryQuest(
            id = "s5_birdsong",
            stage = SkillStage.STAGE_5_EXACT_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 7f * 60f + 12f,
            startTotalMinutes = 7f * 60f + 5f,
            title = "Secret Birdsong",
            prompt = "Set exact time 7:12!",
            spokenPrompt = "The robin sings at 7 12. Can you set the clock?",
            celebrationText = "Sweet robin melody!",
            emoji = "🐦"
        ),
        StoryQuest(
            id = "s5_treasure",
            stage = SkillStage.STAGE_5_EXACT_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 14f * 60f + 37f,
            startTotalMinutes = 14f * 60f + 30f,
            title = "Sunbeam Map",
            prompt = "Set exact time 2:37!",
            spokenPrompt = "Set the clock to 2 37 to find the treasure.",
            celebrationText = "Golden acorn found!",
            emoji = "🗺️"
        ),
        StoryQuest(
            id = "s5_read_firefly",
            stage = SkillStage.STAGE_5_EXACT_MINUTES,
            type = QuestType.READ_CLOCK,
            targetTotalMinutes = 20f * 60f + 48f,
            startTotalMinutes = 20f * 60f + 48f,
            title = "Firefly Code",
            prompt = "Read the exact time!",
            spokenPrompt = "Count the tiny ticks. What time does the clock show?",
            celebrationText = "8:48 — Time Wizard!",
            emoji = "✨"
        ),
        StoryQuest(
            id = "s5_comet",
            stage = SkillStage.STAGE_5_EXACT_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 21f * 60f + 23f,
            startTotalMinutes = 21f * 60f + 10f,
            title = "Comet Tail",
            prompt = "Set exact time 9:23!",
            spokenPrompt = "Set the clock to 9 23 to see the comet.",
            celebrationText = "Comet spotted!",
            emoji = "☄️"
        ),
        StoryQuest(
            id = "s5_wish",
            stage = SkillStage.STAGE_5_EXACT_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 16f * 60f + 58f,
            startTotalMinutes = 16f * 60f + 45f,
            title = "Master Clockmaker",
            prompt = "Set exact time 4:58!",
            spokenPrompt = "Set the clock to 4 58. Two ticks before 5!",
            celebrationText = "You are a Minute Master!",
            emoji = "👑"
        )
    )

    fun questsForStage(stage: SkillStage): List<StoryQuest> =
        allQuests.filter { it.stage == stage }
}
