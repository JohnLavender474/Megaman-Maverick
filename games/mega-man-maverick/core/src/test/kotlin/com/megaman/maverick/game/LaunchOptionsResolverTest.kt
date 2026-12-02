package com.megaman.maverick.game

import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.megaman.constants.MegaHealthTank
import com.megaman.maverick.game.entities.megaman.constants.MegaHeartTank
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.titles.MaverickTitle
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.ViewEdgeRule
import com.megaman.maverick.game.state.ViewEdgeRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import com.megaman.maverick.game.players.CharacterLoadouts
import com.megaman.maverick.game.players.bots.BotKind

class LaunchOptionsResolverTest : DescribeSpec({

    fun resolve(options: LaunchOptions) = resolveLaunchOptions(options, MaverickTitle)

    describe("no option") {
        it("uses the default start") {
            val result = resolve(LaunchOptions())
            result.isValid shouldBe true
            val resolved = result.resolved!!
            resolved.start shouldBe LaunchStart.Default
            resolved.room shouldBe null
            resolved.autoPerf shouldBe true
        }
    }

    describe("--saveFile") {
        it("is null by default, so the game uses the save file of its title") {
            resolve(LaunchOptions()).resolved!!.saveFile shouldBe null
        }

        it("passes a trimmed name through") {
            resolve(LaunchOptions(saveFile = " test-save ")).resolved!!.saveFile shouldBe "test-save"
        }

        it("rejects a blank name") {
            val result = resolve(LaunchOptions(saveFile = "  "))
            result.isValid shouldBe false
            result.errors[0] shouldContain "--saveFile needs a name"
        }
    }

    describe("--players") {
        it("is 1 by default") {
            resolve(LaunchOptions()).resolved!!.players shouldBe 1
        }

        it("accepts 1 and 2") {
            resolve(LaunchOptions(players = "1")).resolved!!.players shouldBe 1
            resolve(LaunchOptions(players = "2")).resolved!!.players shouldBe 2
        }

        it("rejects other values") {
            listOf("0", "3", "-1", "two").forEach {
                val result = resolve(LaunchOptions(players = it))
                result.isValid shouldBe false
                result.errors[0] shouldContain "Invalid --players '$it'"
            }
        }
    }

    describe("--players with --level") {
        it("rejects 2 players on a level with no Megaman") {
            val result = resolve(LaunchOptions(level = "X6_INTRO", players = "2"))
            result.resolved shouldBe null
            result.errors[0] shouldContain "--level X6_INTRO plays only with 1 player"
        }

        it("accepts 2 players on a Megaman level") {
            resolve(LaunchOptions(level = "TEST_1", players = "2")).resolved!!.players shouldBe 2
        }
    }

    describe("--mode") {
        it("is single with 1 player and co-op with 2 players by default") {
            resolve(LaunchOptions()).resolved!!.mode shouldBe GameMode.SINGLE
            resolve(LaunchOptions(players = "2")).resolved!!.mode shouldBe GameMode.COOP
        }

        it("accepts coop and pvp with 2 players") {
            resolve(LaunchOptions(players = "2", mode = "coop")).resolved!!.mode shouldBe GameMode.COOP
            resolve(LaunchOptions(players = "2", mode = "pvp")).resolved!!.mode shouldBe GameMode.PVP
        }

        it("rejects either mode with 1 player") {
            listOf("coop", "pvp").forEach {
                val result = resolve(LaunchOptions(mode = it))
                result.isValid shouldBe false
                result.errors[0] shouldContain "--mode $it needs --players 2"
            }
        }

        it("rejects other values") {
            val result = resolve(LaunchOptions(players = "2", mode = "bad"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "Invalid --mode 'bad'"
        }

        it("ignores case, as the other options do") {
            resolve(LaunchOptions(players = "2", mode = "PVP")).resolved!!.mode shouldBe GameMode.PVP
        }

        it("rejects single, and does not offer it") {
            val result = resolve(LaunchOptions(players = "2", mode = "single"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "Allowed: COOP, PVP"
        }

        it("gives only the --players error when that value is bad") {
            val result = resolve(LaunchOptions(players = "9", mode = "pvp"))
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "Invalid --players '9'"
        }
    }

    describe("--bot") {
        it("gives no bot and 1 slot by default") {
            val resolved = resolve(LaunchOptions()).resolved!!
            resolved.bot shouldBe null
            resolved.slots shouldBe 1
        }

        it("puts a follow bot in slot 1, case-insensitively, with 1 player and 2 slots") {
            val resolved = resolve(LaunchOptions(bot = " FOLLOW ")).resolved!!
            resolved.bot shouldBe BotKind.FOLLOW
            resolved.players shouldBe 1
            resolved.slots shouldBe 2
        }

        it("accepts --players 1") {
            resolve(LaunchOptions(players = "1", bot = "follow")).resolved!!.slots shouldBe 2
        }

        it("uses the co-op mode, also with --mode coop") {
            resolve(LaunchOptions(bot = "follow")).resolved!!.mode shouldBe GameMode.COOP
            resolve(LaunchOptions(bot = "follow", mode = "coop")).resolved!!.mode shouldBe GameMode.COOP
        }

        it("uses the co-op view edges with WARP at the left and right edges") {
            val rules = resolve(LaunchOptions(bot = "follow")).resolved!!.rules
            rules.viewEdges shouldBe
                GameMode.COOP.rules.viewEdges.copy(left = ViewEdgeRule.WARP, right = ViewEdgeRule.WARP)
            rules.slotRespawn shouldBe GameMode.COOP.rules.slotRespawn
        }

        it("lets --viewEdges override the bot view edges") {
            val rules = resolve(LaunchOptions(bot = "follow", viewEdges = "left=WALL")).resolved!!.rules.viewEdges
            rules.left shouldBe ViewEdgeRule.WALL
            rules.right shouldBe ViewEdgeRule.WARP
        }

        it("rejects an unknown kind") {
            val result = resolve(LaunchOptions(bot = "lead"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "Invalid --bot 'lead'"
            result.errors[0] shouldContain "Allowed: FOLLOW, PATH"
        }

        it("rejects --players 2") {
            val result = resolve(LaunchOptions(players = "2", bot = "follow"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "remove --players 2"
        }

        it("rejects --mode pvp") {
            val result = resolve(LaunchOptions(bot = "follow", mode = "pvp"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "--bot plays only in coop"
        }

        it("rejects a level with no Megaman") {
            val result = resolve(LaunchOptions(level = "X6_INTRO", bot = "follow"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "--level X6_INTRO plays only with 1 player"
            result.errors[0] shouldContain "remove --bot"
        }

        it("accepts a Megaman level") {
            resolve(LaunchOptions(level = "TEST_1", bot = "follow")).resolved!!.bot shouldBe BotKind.FOLLOW
        }

        it("puts a path bot in slot 1 with the same rules as the follow bot") {
            val path = resolve(LaunchOptions(bot = "path")).resolved!!
            val follow = resolve(LaunchOptions(bot = "follow")).resolved!!
            path.bot shouldBe BotKind.PATH
            path.players shouldBe 1
            path.slots shouldBe 2
            path.mode shouldBe GameMode.COOP
            path.rules shouldBe follow.rules
        }

        it("accepts a path bot on a Megaman level, also with --players 1 and --mode coop") {
            resolve(LaunchOptions(level = "TEST_1", players = "1", mode = "coop", bot = " Path ")).resolved!!.bot shouldBe
                BotKind.PATH
        }

        it("rejects a path bot with --players 2, --mode pvp or a level with no Megaman") {
            resolve(LaunchOptions(players = "2", bot = "path")).errors.single() shouldContain "remove --players 2"
            resolve(LaunchOptions(bot = "path", mode = "pvp")).errors.single() shouldContain
                "--bot plays only in coop"
            resolve(LaunchOptions(level = "X6_INTRO", bot = "path")).errors[0] shouldContain "remove --bot"
        }
    }

    describe("the rules of each mode") {
        it("has friendly fire only in PvP") {
            GameMode.SINGLE.rules.friendlyFire shouldBe false
            GameMode.COOP.rules.friendlyFire shouldBe false
            GameMode.PVP.rules.friendlyFire shouldBe true
        }
    }

    describe("--viewEdges") {
        it("uses the co-op default rules when not given") {
            val rules = resolve(LaunchOptions(players = "2")).resolved!!.rules.viewEdges
            rules shouldBe GameMode.COOP.rules.viewEdges
            rules.left shouldBe ViewEdgeRule.WALL
            rules.right shouldBe ViewEdgeRule.WALL
            rules.top shouldBe ViewEdgeRule.NONE
            rules.bottom shouldBe ViewEdgeRule.WARP
            rules.delay shouldBe 1f
            rules.damage shouldBe 0
        }

        it("keeps the PvP and single player defaults") {
            GameMode.PVP.rules.viewEdges shouldBe ViewEdgeRules()
            GameMode.SINGLE.rules.viewEdges shouldBe ViewEdgeRules()
            resolve(LaunchOptions(players = "2", mode = "pvp")).resolved!!.rules.viewEdges shouldBe ViewEdgeRules()
        }

        it("turns the co-op bottom warp off and keeps the other co-op values") {
            val rules = resolve(LaunchOptions(players = "2", viewEdges = "bottom=NONE")).resolved!!.rules.viewEdges
            rules shouldBe GameMode.COOP.rules.viewEdges.copy(bottom = ViewEdgeRule.NONE)
            rules.delay shouldBe 1f
        }

        it("overrides only the given keys, case-insensitively") {
            val text = "top=wall, bottom=WARP,delay=1.5,damage=3,cap=2.5"
            val result = resolve(LaunchOptions(players = "2", viewEdges = text))
            result.isValid shouldBe true
            result.resolved!!.rules.viewEdges shouldBe
                ViewEdgeRules(
                    top = ViewEdgeRule.WALL, bottom = ViewEdgeRule.WARP, delay = 1.5f, damage = 3, warpCap = 2.5f
                )
        }

        it("parses each rule on each edge") {
            ViewEdgeRule.entries.forEach { rule ->
                val text = "left=$rule,right=$rule,top=$rule,bottom=$rule"
                val rules = resolve(LaunchOptions(players = "2", viewEdges = text)).resolved!!.rules.viewEdges
                listOf(rules.left, rules.right, rules.top, rules.bottom).forEach { it shouldBe rule }
            }
        }

        it("keeps the mode's other rules") {
            val resolved = resolve(LaunchOptions(players = "2", mode = "pvp", viewEdges = "left=KILL")).resolved!!
            resolved.rules.friendlyFire shouldBe true
            resolved.rules.viewEdges.left shouldBe ViewEdgeRule.KILL
        }

        it("rejects the flag with 1 player") {
            val result = resolve(LaunchOptions(viewEdges = "bottom=WARP"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "--viewEdges needs --players 2"
        }

        it("rejects a bad key, a bad rule and a bad number") {
            listOf("side=WALL", "top", "top=JUMP", "delay=-1", "delay=x", "damage=1.5", "cap=-1", "cap=x").forEach {
                val result = resolve(LaunchOptions(players = "2", viewEdges = it))
                result.isValid shouldBe false
                result.errors.size shouldBe 1
            }
        }
    }

    describe("--level") {
        it("starts the level, case-insensitively") {
            val result = resolve(LaunchOptions(level = "moon_man"))
            result.resolved!!.start shouldBe LaunchStart.StartLevel(MaverickLevels.MOON_MAN)
        }

        it("rejects an unknown level and suggests the nearest name") {
            val result = resolve(LaunchOptions(level = "MOONMAN"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "Invalid --level 'MOONMAN'"
            result.errors[0] shouldContain "Did you mean MOON_MAN?"
            result.errors[0] shouldContain "Allowed:"
        }
    }

    describe("--screen") {
        it("opens a screen, case-insensitively") {
            val result = resolve(LaunchOptions(screen = "main_menu_screen"))
            result.resolved!!.start shouldBe LaunchStart.OpenScreen(ScreenEnum.MAIN_MENU_SCREEN.name, null)
        }

        it("stages the level when the screen is not the level screen") {
            val result = resolve(LaunchOptions(screen = "LEVEL_SELECT_SCREEN", level = "MOON_MAN"))
            result.resolved!!.start shouldBe
                LaunchStart.OpenScreen(ScreenEnum.LEVEL_SELECT_SCREEN.name, MaverickLevels.MOON_MAN)
        }

        it("starts the level when the screen is the level screen") {
            val result = resolve(LaunchOptions(screen = "LEVEL_SCREEN", level = "MOON_MAN"))
            result.resolved!!.start shouldBe LaunchStart.StartLevel(MaverickLevels.MOON_MAN)
        }

        it("rejects the level screen without a level") {
            val result = resolve(LaunchOptions(screen = "LEVEL_SCREEN"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "--screen LEVEL_SCREEN needs --level"
        }

        it("rejects the robot master intro screen without a level") {
            val result = resolve(LaunchOptions(screen = "ROBOT_MASTER_INTRO_SCREEN"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "needs --level"
        }

        it("rejects an unknown screen") {
            val result = resolve(LaunchOptions(screen = "LEVEL_SELECT"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "Did you mean LEVEL_SELECT_SCREEN?"
        }
    }

    describe("--room") {
        it("keeps the room when a level is given") {
            val result = resolve(LaunchOptions(level = "MOON_MAN", room = " room3 "))
            result.resolved!!.room shouldBe "room3"
        }

        it("rejects a room without a level") {
            val result = resolve(LaunchOptions(room = "room3"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "--room 'room3' needs --level"
        }
    }

    describe("--logTags") {
        it("splits and trims the tags") {
            val resolved = resolve(LaunchOptions(logTags = "Megaman, MegaLevelScreen ,")).resolved!!
            resolved.logTags shouldBe setOf("Megaman", "MegaLevelScreen")
            resolved.logAllTags shouldBe false
        }

        it("turns on all tags with 'all'") {
            val resolved = resolve(LaunchOptions(logTags = "ALL")).resolved!!
            resolved.logAllTags shouldBe true
            resolved.logTags shouldBe emptySet()
        }
    }

    describe("--weapons") {
        it("gives no weapon when the option is not given") {
            resolve(LaunchOptions()).resolved!!.weapons.toSet() shouldBe emptySet()
        }

        it("splits, trims and parses the weapons, case-insensitively") {
            val result = resolve(LaunchOptions(weapons = "moon_scythes, RUSH_JET ,"))
            result.isValid shouldBe true
            result.resolved!!.weapons.toSet() shouldBe setOf(MegamanWeapons.MOON_SCYTHES, MegamanWeapons.RUSH_JET)
        }

        it("gives every weapon with 'all'") {
            resolve(LaunchOptions(weapons = "ALL")).resolved!!.weapons.toSet() shouldBe
                CharacterLoadouts.all.flatMap { it.weapons.toList() }.toSet()
        }

        it("rejects an unknown weapon and suggests the nearest name") {
            val result = resolve(LaunchOptions(weapons = "MOON_SCYTHE,RUSH_JET"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "Invalid --weapons 'MOON_SCYTHE'"
            result.errors[0] shouldContain "Did you mean MOON_SCYTHES?"
            result.errors[0] shouldContain "Allowed:"
        }

        it("rejects an unknown weapon also when 'all' is given") {
            resolve(LaunchOptions(weapons = "all,NOPE")).isValid shouldBe false
        }
    }

    describe("--heartTanks") {
        it("gives no heart tank when the option is not given") {
            resolve(LaunchOptions()).resolved!!.heartTanks shouldBe emptySet()
        }

        it("splits, trims and parses the heart tanks, case-insensitively") {
            val result = resolve(LaunchOptions(heartTanks = "a, H ,"))
            result.isValid shouldBe true
            result.resolved!!.heartTanks shouldBe setOf(MegaHeartTank.A, MegaHeartTank.H)
        }

        it("gives every heart tank with 'all'") {
            resolve(LaunchOptions(heartTanks = "All")).resolved!!.heartTanks shouldBe MegaHeartTank.entries.toSet()
        }

        it("rejects an unknown heart tank") {
            val result = resolve(LaunchOptions(heartTanks = "A,Z"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "Invalid --heartTanks 'Z'"
            result.errors[0] shouldContain "Allowed: A, B, C, D, E, F, G, H"
        }
    }

    describe("--healthTanks") {
        it("gives no health tank when the option is not given") {
            resolve(LaunchOptions()).resolved!!.healthTanks shouldBe emptySet()
        }

        it("splits, trims and parses the health tanks, case-insensitively") {
            val result = resolve(LaunchOptions(healthTanks = " b,D"))
            result.isValid shouldBe true
            result.resolved!!.healthTanks shouldBe setOf(MegaHealthTank.B, MegaHealthTank.D)
        }

        it("gives every health tank with 'all'") {
            resolve(LaunchOptions(healthTanks = "all")).resolved!!.healthTanks shouldBe MegaHealthTank.entries.toSet()
        }

        it("rejects an unknown health tank") {
            val result = resolve(LaunchOptions(healthTanks = "E"))
            result.isValid shouldBe false
            result.errors.size shouldBe 1
            result.errors[0] shouldContain "Invalid --healthTanks 'E'"
            result.errors[0] shouldContain "Allowed: A, B, C, D"
        }
    }

    describe("savesAllowed") {
        it("allows a save without tank options, also with --weapons") {
            resolve(LaunchOptions(weapons = "all")).resolved!!.savesAllowed shouldBe true
        }

        it("blocks a save with --heartTanks") {
            resolve(LaunchOptions(heartTanks = "A")).resolved!!.savesAllowed shouldBe false
        }

        it("blocks a save with --healthTanks") {
            resolve(LaunchOptions(healthTanks = "A")).resolved!!.savesAllowed shouldBe false
        }

        it("blocks a save with --difficulty") {
            resolve(LaunchOptions(difficulty = "hard")).resolved!!.savesAllowed shouldBe false
        }
    }

    describe("--difficulty") {
        it("is not set by default") {
            resolve(LaunchOptions()).resolved!!.difficulty shouldBe null
        }

        it("matches the mode name without case") {
            resolve(LaunchOptions(difficulty = "hard")).resolved!!.difficulty shouldBe DifficultyMode.HARD
            resolve(LaunchOptions(difficulty = " Normal ")).resolved!!.difficulty shouldBe DifficultyMode.NORMAL
        }

        it("rejects other values") {
            val result = resolve(LaunchOptions(difficulty = "easy"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "Invalid --difficulty 'easy'"
            result.errors[0] shouldContain "Allowed: NORMAL, HARD"
        }
    }

    describe("--autoPerf") {
        it("passes the value through") {
            resolve(LaunchOptions(autoPerf = false)).resolved!!.autoPerf shouldBe false
        }
    }

    describe("errors") {
        it("lists every error at once") {
            val result = resolve(LaunchOptions(screen = "NOPE", level = "NOPE", room = "room1"))
            result.isValid shouldBe false
            result.errors.size shouldBe 2
        }
    }

    describe("--randSeed") {
        it("is not set by default") {
            resolve(LaunchOptions()).resolved!!.randSeed shouldBe null
        }

        it("reads a whole number, also a negative one") {
            resolve(LaunchOptions(randSeed = " 12345 ")).resolved!!.randSeed shouldBe 12345L
            resolve(LaunchOptions(randSeed = "-7")).resolved!!.randSeed shouldBe -7L
        }

        it("rejects a value that is not a whole number") {
            val result = resolve(LaunchOptions(randSeed = "abc"))
            result.isValid shouldBe false
            result.errors[0] shouldContain "Invalid --randSeed 'abc'"
        }
    }
})
