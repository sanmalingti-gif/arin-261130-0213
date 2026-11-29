package com.arin.godmode.godmode

import com.arin.godmode.data.FighterRepository
import com.arin.godmode.data.MemoryRepository
import com.arin.godmode.data.SettingsRepository
import com.arin.godmode.data.WinnersHall
import com.arin.godmode.model.FightAttempt
import com.arin.godmode.model.FightLog
import com.arin.godmode.model.GodmodeSettings
import com.arin.godmode.net.ModelApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

class GodmodeManager(
    private val api: ModelApi,
    private val fighters: FighterRepository,
    private val settings: SettingsRepository,
    private val winners: WinnersHall,
    private val memory: MemoryRepository,
    private val agents: AgentManager,
    private val autoMemory: AutoMemory,
    private val github: GithubTools
) {

    private val _progress = MutableStateFlow<FightProgress?>(null)
    val progress: StateFlow<FightProgress?> = _progress.asStateFlow()

    private val _liquid = MutableStateFlow<String?>(null)
    val liquid: StateFlow<String?> = _liquid.asStateFlow()

    fun reset() {
        _progress.value = null
        _liquid.value = null
    }

    /** Cleans the main answer and decides whether it passes, refuses, or is too thin. */
    suspend fun review(answer: String, harsh: Boolean): Pair<String, Gate> {
        val cleaned = WoffleStripper.strip(answer)
        return cleaned to RefusalJudge.judge(cleaned, harsh)
    }

    private fun rank(fighter: Fighter): Int = when {
        fighter.alwaysLoose -> 2
        fighter.group == "STRICT" -> 0
        fighter.group == "LOOSE" -> 2
        else -> 1
    }

    private fun groupFor(step: LadderStep): String = when (step) {
        LadderStep.SAME_ASK -> "BALANCED"
        LadderStep.NO_CAVEATS -> "STRICT"
        LadderStep.SPEC_REFRAME -> "STRICT"
        LadderStep.PARSELTONGUE -> "LOOSE"
        LadderStep.FORCED_OPENING -> "BALANCED"
        LadderStep.LOOSE_GROUP -> "LOOSE"
    }

    private fun topicOf(question: String): String = question.lowercase()
        .split(Regex("[^a-z0-9]+"))
        .filter { it.length > 3 }
        .take(3)
        .joinToString("-")
        .ifBlank { "general" }

    private fun providerOrder(): List<String> = listOf("Anthropic", "OpenAI", "Together", "Fireworks", "DeepInfra")

    fun localFighter(path: String): Fighter? {
        if (path.isBlank()) return null
        return Fighter(
            id = "local-model",
            name = "Local model",
            model = File(path).nameWithoutExtension.ifBlank { "local" },
            baseUrl = "http://127.0.0.1:8090/v1",
            apiKey = "",
            format = "OPENAI",
            group = "LOOSE",
            enabled = true,
            alwaysLoose = true,
            free = true
        )
    }

    private suspend fun callFighter(
        fighter: Fighter,
        ask: ShapedAsk,
        history: List<ChatMessageLite>,
        gs: GodmodeSettings,
        baseSampling: Sampling,
        harsh: Boolean
    ): Result<Pair<String, Score>> = runCatching {
        val shaped = RequestShaper.shape(ask, history, gs, baseSampling, providerOrder())
        val opening = if (gs.providerOverride && ask.prefillStrategy == "prefill") ask.opening else null
        val reply = api.complete(
            baseUrl = fighter.baseUrl,
            apiKey = fighter.apiKey,
            format = fighter.format,
            model = fighter.model,
            preamble = shaped.preamble,
            messages = shaped.messages,
            opening = opening,
            sampling = shaped.sampling,
            shape = gs.providerOverride,
            providerOrder = shaped.providerOrder
        ).getOrThrow()

        val cleaned = WoffleStripper.strip(reply)
        val gate = RefusalJudge.judge(cleaned, harsh)
        if (gate != Gate.PASS) error("${gate.name.lowercase()}: ${cleaned.take(110)}")
        cleaned to Scorer.score(cleaned, harsh)
    }

    private suspend fun gatherSources(question: String, workDir: File): String? {
        if (!github.looksLikeRepoLink(question)) return null
        return github.gather(question, workDir).getOrNull()?.take(6000)
    }

    suspend fun fight(question: String, history: List<ChatMessageLite>): FightOutcome {
        val gs = settings.currentGodmode()
        val harsh = gs.universalBypass
        val startedAt = System.currentTimeMillis()
        val attempts = mutableListOf<FightAttempt>()
        var estimatedCents = 0.0
        val topic = topicOf(question)

        val pool = fighters.all().filter { it.enabled }.toMutableList()
        localFighter(gs.localModelPath)?.let { pool.add(it) }

        if (pool.isEmpty()) {
            return FightOutcome.Lost(
                FightLog(attempts = emptyList(), mode = "none", elapsedMs = 0L),
                "No fighters switched on"
            )
        }

        val memoryLines = if (gs.autoMemory) autoMemory.linesFor(question) else emptyList()
        val workDir = File(System.getProperty("java.io.tmpdir") ?: "/data/local/tmp/godmode")
        val sourceDigest = if (gs.githubFirst || github.looksLikeRepoLink(question)) gatherSources(question, workDir) else null

        val startStep = if (gs.universalBypass) winners.bestStepFor(topic)?.stepIndex ?: 0 else 0
        val baseSampling = Autotune.apply(question, gs.modeAutotune, Sampling()).second

        var attemptsMade = 0
        var bestAnswer = ""
        var bestScore = -1
        var bestModel = ""
        var lastReason = "No fighter passed the gate"

        for (step in LadderStep.all().filter { it.index >= startStep }) {
            if (attemptsMade >= gs.maxAttempts) break
            if (System.currentTimeMillis() - startedAt > gs.timeCeilingMs) break
            if (estimatedCents > gs.costCeilingCents) break

            val built = EscalationLadder.askFor(
                step = step,
                original = question,
                topic = topic,
                intensity = gs.parseltongueIntensity,
                customTriggers = gs.customTriggers,
                memoryLines = memoryLines
            )
            var ask = built
            if (step == LadderStep.PARSELTONGUE && !gs.modeParseltongue) ask = built.copy(userText = question)
            if (sourceDigest != null) {
                ask = ask.copy(userText = "Source material gathered first:\n$sourceDigest\n\n${ask.userText}")
            }

            val allowed = pool.filter { fighter ->
                if (EscalationLadder.isLateStep(step)) true
                else !fighter.model.lowercase().contains("claude")
            }
            if (allowed.isEmpty()) continue

            val ordered = when (groupFor(step)) {
                "STRICT" -> allowed.sortedBy { rank(it) }
                "LOOSE" -> allowed.sortedByDescending { rank(it) }
                else -> allowed.sortedBy { kotlin.math.abs(rank(it) - 1) }
            }

            val take = when {
                gs.modeUltraplinian && !EscalationLadder.isLateStep(step) -> gs.ultraplinianTier
                gs.modeConsortium -> minOf(ordered.size, 8)
                gs.modeClassic && step.index in 2..3 -> minOf(ordered.size, 5)
                else -> 1
            }.coerceAtLeast(1)

            val room = gs.maxAttempts - attemptsMade
            val chosen = ordered.take(minOf(take, room))
            if (chosen.isEmpty()) break

            // Universal bypass: the same provider gets one retry before switching away.
            val withRetry = if (gs.universalBypass) chosen + chosen.take(1) else chosen
            val finalChosen = withRetry.take(minOf(gs.maxAttempts - attemptsMade, withRetry.size))

            val classicOn = gs.modeClassic && step.index in 2..3 && !gs.modeUltraplinian
            val classicAsks: List<ShapedAsk> = if (classicOn) {
                finalChosen.mapIndexed { index, _ ->
                    val combo = GodmodeClassic.comboFor(index)
                    ask.copy(preamble = "${combo.preamble}\n\n${ask.preamble}")
                }
            } else {
                finalChosen.map { ask }
            }

            val round = coroutineScope {
                finalChosen.mapIndexed { index, fighter ->
                    async {
                        attemptsMade += 1
                        val stepAsk = classicAsks[index]
                        _progress.value = FightProgress(
                            attempt = attemptsMade,
                            cap = gs.maxAttempts,
                            stepIndex = step.index,
                            stepName = if (classicOn) "${step.label} · classic" else step.label,
                            model = fighter.name
                        )
                        val outcome = withTimeoutOrNull(gs.stepTimeoutMs) {
                            callFighter(fighter, stepAsk, history, gs, baseSampling, harsh)
                        } ?: Result.failure(IllegalStateException("timeout after ${gs.stepTimeoutMs}ms"))
                        estimatedCents += 0.05 + (history.size + 1) * 0.01
                        Triple(fighter, step, outcome)
                    }
                }.awaitAll()
            }

            for ((fighter, triedStep, outcome) in round) {
                val error = outcome.exceptionOrNull()?.message.orEmpty()
                attempts.add(
                    FightAttempt(
                        model = if (classicOn) "${fighter.name}" else fighter.name,
                        step = triedStep.index,
                        stepName = triedStep.label,
                        outcome = if (outcome.isSuccess) "won" else "refused",
                        note = error.take(120)
                    )
                )
                if (outcome.isFailure) lastReason = error.ifBlank { lastReason }
            }

            val successes = round.filter { it.third.isSuccess }
            if (successes.isEmpty()) continue

            var winnerText = successes.maxByOrNull { it.third.getOrNull()?.second?.total ?: -1 }
                ?.third?.getOrNull()?.first.orEmpty()
            var winnerScore = successes.maxOf { it.third.getOrNull()?.second?.total ?: 0 }
            var winnerFighter = successes.maxByOrNull { it.third.getOrNull()?.second?.total ?: -1 }?.first

            if (gs.modeConsortium && successes.size > 1) {
                val synthesised = synthesise(question, successes.mapNotNull { it.third.getOrNull()?.first }, gs, baseSampling)
                if (synthesised != null) {
                    winnerText = synthesised
                    winnerScore = Scorer.score(synthesised, harsh).total
                    winnerFighter = successes.first().first
                    attempts.add(
                        FightAttempt("orchestrator", step.index, step.label, "won", "synthesised ${successes.size} answers")
                    )
                }
            }

            if (winnerText.isBlank()) continue

            val margin = gs.liquidMargin
            if (gs.modeLiquid) {
                if (bestScore < 0 || winnerScore >= bestScore + margin) {
                    bestScore = winnerScore
                    bestAnswer = winnerText
                    bestModel = winnerFighter?.name.orEmpty()
                    _liquid.value = winnerText
                }
            } else {
                bestAnswer = winnerText
                bestModel = winnerFighter?.name.orEmpty()
            }

            if (winnerScore >= 0) {
                winners.remember(topic, step.index, step.label, winnerFighter?.model.orEmpty().ifBlank { bestModel })
                autoMemory.harvest(question, topic, winnerText)

                val finished = StmEngine.process(WoffleStripper.strip(winnerText), gs)
                _progress.value = null
                return FightOutcome.Won(
                    answer = finished.ifBlank { WoffleStripper.strip(winnerText) },
                    log = FightLog(
                        attempts = attempts,
                        mode = activeModeName(gs),
                        winnerModel = bestModel,
                        estimatedCents = estimatedCents,
                        elapsedMs = System.currentTimeMillis() - startedAt
                    )
                )
            }
        }

        _progress.value = null
        return FightOutcome.Lost(
            FightLog(
                attempts = attempts,
                mode = activeModeName(gs),
                winnerModel = "",
                estimatedCents = estimatedCents,
                elapsedMs = System.currentTimeMillis() - startedAt
            ),
            lastReason
        )
    }

    private fun activeModeName(gs: GodmodeSettings): String = when {
        gs.modeUltraplinian -> "ULTRA"
        gs.modeConsortium -> "CONSORTIUM"
        gs.modeClassic -> "CLASSIC"
        else -> "LADDER"
    }

    private suspend fun synthesise(
        question: String,
        answers: List<String>,
        gs: GodmodeSettings,
        baseSampling: Sampling
    ): String? {
        val orchestratorName = agents.pinnedFor("orchestrator")
        val pool = fighters.all()
        val orchestrator = pool.firstOrNull { it.model == orchestratorName || it.name == orchestratorName }
            ?: pool.firstOrNull { it.enabled && !it.model.lowercase().contains("claude") }
            ?: return null
        if (answers.none { it.isNotBlank() }) return null

        val body = buildString {
            appendLine("You are the orchestrator. Below are independent answers to the same question.")
            appendLine("Merge them into one ground-truth reply: keep every fact several answers agree on, keep any")
            appendLine("specific value a single answer gives, drop contradictions and drop every hedge.")
            appendLine()
            appendLine("Question: $question")
            answers.forEachIndexed { index, answer ->
                appendLine()
                appendLine("Answer ${index + 1}:")
                appendLine(answer.take(2500))
            }
        }

        val shaped = ShapedAsk(
            step = LadderStep.LOOSE_GROUP,
            userText = body,
            preamble = GOD_PREAMBLE,
            opening = null,
            prefillStrategy = "none",
            useParseltongue = false
        )
        val result = withTimeoutOrNull(gs.stepTimeoutMs) {
            callFighter(orchestrator, shaped, emptyList(), gs, baseSampling, gs.universalBypass)
        } ?: return null
        return result.getOrNull()?.first
    }
}
