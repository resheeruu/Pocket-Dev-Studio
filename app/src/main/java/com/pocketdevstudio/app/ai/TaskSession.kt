package com.pocketdevstudio.app.ai

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/** Result of one shell command as reported by the runtime. */
data class CommandOutcome(
    val command: String,
    val exitCode: Int?,
    val stdout: String,
    val stderr: String,
    val transportError: Boolean = false
) {
    val ok: Boolean get() = !transportError && exitCode == 0
}

/** Seam over Termux RUN_COMMAND (Phase 6, task 11): evidence is real or absent. */
interface CommandRunner {
    suspend fun run(command: String): CommandOutcome
}

/** Seam over the SAF workspace: applies one approved file change. */
interface FileChangeApplier {
    suspend fun apply(change: ProposedFileChange): Boolean

    /**
     * Snapshot the pre-apply state of every target before the first write.
     * Returning false makes [TaskSession] write nothing.
     */
    suspend fun checkpoint(changes: List<ProposedFileChange>): Boolean = true
}

data class Usage(val commandsRun: Int, val promptTokens: Int, val completionTokens: Int)

class SessionException(message: String) : Exception(message)

/**
 * Supervised agent state machine (Phase 6, tasks 3, 7-11, 13-14).
 *
 * submit() asks the provider for a plan, parses it, and judges every
 * item through [PermissionGateway] BEFORE the UI ever sees an Approve
 * button: any BLOCK quarantines the whole plan (phase BLOCKED).
 * executeApproved() then runs commands in order through the runner,
 * records one evidence row per real outcome, and halts on the first
 * failure. File changes apply only after all commands succeeded.
 *
 * Limits: commands per plan, cumulative tokens, per-command timeout,
 * cooperative cancel.
 */
class TaskSession(
    private val provider: ChatProvider,
    private val runner: CommandRunner,
    private val applier: FileChangeApplier,
    private val maxCommandsPerPlan: Int = 8,
    private val maxTotalTokens: Int = 200_000,
    private val commandTimeoutMs: Long = 15 * 60_000L,
    private val nowMs: () -> Long = System::currentTimeMillis
) {
    enum class Phase { IDLE, PLANNING, AWAITING_APPROVAL, EXECUTING, DONE, REJECTED, BLOCKED, ERROR }

    data class Evidence(
        val command: String,
        val exitCode: Int?,
        val stdout: String,
        val stderr: String,
        val ok: Boolean,
        val atMs: Long
    )

    var phase: Phase = Phase.IDLE
        private set
    var plan: AiPlan? = null
        private set
    var lastError: String? = null
        private set

    val evidence = mutableListOf<Evidence>()

    private var promptTokens = 0
    private var completionTokens = 0

    @Volatile
    var cancelled = false
        private set

    fun usage(): Usage = Usage(evidence.size, promptTokens, completionTokens)

    /**
     * Ask the engine for a plan and judge it.
     * @throws ProviderException on transport failure
     * @throws SessionException on budget/format violations
     */
    suspend fun submit(task: String, role: AgentRole = AgentRole.ARCHITECT): AiPlan {
        phase = Phase.PLANNING
        lastError = null
        evidence.clear()

        if (promptTokens + completionTokens >= maxTotalTokens) {
            phase = Phase.ERROR
            lastError = "Token budget exhausted"
            throw SessionException("Token budget exhausted")
        }

        val reply = try {
            provider.complete(
                listOf(
                    ChatMessage("system", AgentRoles.systemPrompt(role)),
                    ChatMessage("user", task)
                )
            )
        } catch (e: ProviderException) {
            phase = Phase.ERROR
            lastError = e.message
            throw e
        }
        promptTokens += reply.promptTokens
        completionTokens += reply.completionTokens

        val parsed = PlanFormat.parse(reply.text)
        if (parsed.commands.size > maxCommandsPerPlan) {
            phase = Phase.ERROR
            lastError = "Plan exceeds $maxCommandsPerPlan commands"
            throw SessionException("Plan exceeds $maxCommandsPerPlan commands")
        }

        // One BLOCK poisons the plan: malicious output never reaches
        // the approval UI as something executable. A structurally
        // malformed plan is quarantined the same way.
        val blocked = parsed.commands.any {
            PermissionGateway.judgeCommand(it.command) == Verdict.BLOCK
        } || parsed.fileChanges.any {
            PermissionGateway.judgeFileChange(it) == Verdict.BLOCK
        }

        plan = parsed
        when {
            parsed.problems.isNotEmpty() -> {
                phase = Phase.BLOCKED
                lastError = "Plan rejected: ${parsed.problems.first()}"
            }
            parsed.isEmpty -> {
                phase = Phase.BLOCKED
                lastError = "Model produced no actionable plan"
            }
            blocked -> {
                phase = Phase.BLOCKED
                lastError = "Plan contains blocked items and was quarantined"
            }
            else -> {
                phase = Phase.AWAITING_APPROVAL
                lastError = null
            }
        }
        return parsed
    }

    fun reject() {
        if (phase == Phase.AWAITING_APPROVAL) {
            phase = Phase.REJECTED
            plan = null
        }
    }

    /**
     * Run approved commands in order, then apply file changes.
     * BLOCK plans are rejected here even if approve() was tapped.
     */
    suspend fun executeApproved(): List<Evidence> {
        val current = plan ?: throw SessionException("No plan")
        if (phase != Phase.AWAITING_APPROVAL) {
            throw SessionException("Nothing to execute in phase $phase")
        }
        phase = Phase.EXECUTING

        for (cmd in current.commands) {
            if (cancelled) {
                phase = Phase.ERROR
                lastError = "Cancelled"
                return evidence
            }
            val outcome = try {
                kotlinx.coroutines.withTimeout(commandTimeoutMs) { runner.run(cmd.command) }
            } catch (e: TimeoutCancellationException) {
                CommandOutcome(
                    command = cmd.command,
                    exitCode = null,
                    stdout = "",
                    stderr = "Timed out after ${commandTimeoutMs}ms",
                    transportError = true
                )
            }
            evidence += Evidence(
                command = cmd.command,
                exitCode = outcome.exitCode,
                stdout = outcome.stdout,
                stderr = outcome.stderr,
                ok = outcome.ok,
                atMs = nowMs()
            )
            if (!outcome.ok) {
                phase = Phase.ERROR
                lastError = "Command failed: ${cmd.command}"
                return evidence
            }
        }

        // Snapshot every existing target before the first write. If any
        // snapshot fails, nothing is modified: a partial apply is worse
        // than no apply.
        if (current.fileChanges.isNotEmpty()) {
            val checkpointed = try {
                applier.checkpoint(current.fileChanges)
            } catch (e: Exception) {
                false
            }
            if (!checkpointed) {
                phase = Phase.ERROR
                lastError = "Checkpoint failed; no files were written"
                return evidence
            }
        }

        for (change in current.fileChanges) {
            if (cancelled) {
                phase = Phase.ERROR
                lastError = "Cancelled"
                return evidence
            }
            val applied = try {
                applier.apply(change)
            } catch (e: Exception) {
                false
            }
            if (!applied) {
                phase = Phase.ERROR
                lastError = "Failed to apply ${change.path}"
                return evidence
            }
        }

        phase = Phase.DONE
        lastError = null
        return evidence
    }

    fun cancel() {
        cancelled = true
    }
}
