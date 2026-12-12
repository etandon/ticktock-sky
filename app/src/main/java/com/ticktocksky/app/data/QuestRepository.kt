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
            spokenPrompt = "Good morning! Slide the short arrow to 7 o'clock so Pip wakes up with the sun!",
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
            spokenPrompt = "Yum! Pip smells berry pancakes. Slide the short arrow to 8 o'clock!",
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
            spokenPrompt = "Pip's tummy is rumbling! Point the short arrow straight up to 12 o'clock for picnic lunch!",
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
            spokenPrompt = "Look at the short arrow! What o'clock is it for Pip's park swings?",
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
            spokenPrompt = "The sky is turning orange! Slide the short arrow straight down to 6 o'clock for dinner!",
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
            spokenPrompt = "Twinkle stars are coming out! Move the short arrow to 8 o'clock so Pip puts on his nightcap.",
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
            spokenPrompt = "Meet the Star hand! Glide the long star halfway down to 6 for half past 7!",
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
            spokenPrompt = "Time to pick forest berries! Set the clock to half past 9.",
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
            spokenPrompt = "All aboard! Pip's Firefly Train arrives at half past 3. Wind the clock to 3:30!",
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
            spokenPrompt = "Splish splash! Tell Pip what time the clock shows for bubble bath!",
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
            spokenPrompt = "Snuggle up! Set the clock to half past 8 for Pip's moon lullaby.",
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
            spokenPrompt = "Pip's school glider leaves at quarter past 8. Glide the star hand to 3!",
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
            spokenPrompt = "Music class starts at quarter to 11—that's 10:45! Keep the short arrow in 10's yard!",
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
            spokenPrompt = "Whoosh! Let's fly Pip's star kite at quarter past 2!",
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
            spokenPrompt = "Smells delicious! Look closely at 4's yard—what time does the clock show?",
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
            spokenPrompt = "Time for the telescope! Set the clock to quarter to 8—that's 7:45!",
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
            spokenPrompt = "Tweet tweet! Acorn mail arrives at 9 oh 5. Count one 5-minute jump to 1!",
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
            spokenPrompt = "Skip count by fives: 5, 10, 15, 20! Set the clock to 1:20 for soccer!",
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
            spokenPrompt = "Ding-a-ling! Set the clock to 3:40 for berry ice cream cones!",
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
            spokenPrompt = "Ooh, a super detective puzzle! Has the short arrow crossed 5 yet? Tell Pip the exact time!",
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
            spokenPrompt = "Sky lanterns float up at 6:50! Keep the short arrow in 6's yard and count by fives to 50!",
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
            spokenPrompt = "Listen closely! The robin sings at 7:12. Count 5, 10, then 2 tiny ticks!",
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
            spokenPrompt = "A sunbeam points to the secret treasure at 2:37! Count to 35, then 2 tiny ticks!",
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
            spokenPrompt = "Count by fives and add the tiny minute ticks! What exact time is on Pip's clock?",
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
            spokenPrompt = "A bright comet zooms by at 9:23! Count to 20, then 3 tiny minute ticks!",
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
            spokenPrompt = "Final challenge! Set 4:58—just two tiny ticks before 5 o'clock!",
            celebrationText = "You are a Minute Master!",
            emoji = "👑"
        )
    )

    fun questsForStage(stage: SkillStage): List<StoryQuest> =
        allQuests.filter { it.stage == stage }
}
