package com.pocketdevstudio.app.ai

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TaskSessionTest {

    private class FakeProvider(private vararg val replies: ProviderReply) : ChatProvider {
        var calls = 0
        override suspend fun complete(messages: List<ChatMessage>): ProviderReply {
            val reply = replies[minOf(calls, replies.size - 1)]
            calls++
            return reply
        }
    }

    private class FakeRunner(private vararg val outcomes: CommandOutcome) : CommandRunner {
        val calls = mutableListOf<String>()
        private var index = 0
        override suspend fun run(command: String): CommandOutcome {
            calls += command
            val outcome = outcomes[minOf(index, outcomes.size - 1)]
            index++
            if (outcome.stdout == "SLOW") delay(10_000)
            return outcome
        }
    }

    private class FakeApplier : FileChangeApplier {
        val applied = mutableListOf<ProposedFileChange>()
        val events = mutableListOf<String>()
        var result = true
        var checkpointResult = true

        override suspend fun checkpoint(changes: List<ProposedFileChange>): Boolean {
            events += "checkpoint:" + changes.joinToString(",") { it.path }
            return checkpointResult
        }

        override suspend fun apply(change: ProposedFileChange): Boolean {
            events += "apply:${change.path}"
            applied += change
            return result
        }
    }

    private fun reply(text: String, prompt: Int = 10, completion: Int = 10) =
        ProviderReply(text, prompt, completion)

    private fun ok(command: String) = CommandOutcome(command, 0, "out", "")

    private fun session(
        provider: ChatProvider,
        runner: CommandRunner = FakeRunner(ok("ls")),
        applier: FileChangeApplier = FakeApplier(),
        maxCommands: Int = 8,
        maxTokens: Int = 200_000,
        timeoutMs: Long = 30_000
    ) = TaskSession(
        provider = provider,
        runner = runner,
        applier = applier,
        maxCommandsPerPlan = maxCommands,
        maxTotalTokens = maxTokens,
        commandTimeoutMs = timeoutMs
    )

    @Test
    fun `approve runs commands then applies changes and records evidence`() = runTest {
        val provider = FakeProvider(
            reply(
                """
                SUMMARY: create file
                COMMAND: ls :: look
                FILE: a.txt :: CREATE
                BEGIN_CONTENT a.txt
                hello
                END_CONTENT
                """.trimIndent()
            )
        )
        val runner = FakeRunner(ok("ls"))
        val applier = FakeApplier()
        val session = session(provider, runner, applier)

        session.submit("make a file")
        assertEquals(TaskSession.Phase.AWAITING_APPROVAL, session.phase)

        val evidence = session.executeApproved()

        assertEquals(TaskSession.Phase.DONE, session.phase)
        assertEquals(listOf("ls"), runner.calls)
        assertEquals(1, evidence.size)
        assertTrue(evidence[0].ok)
        assertEquals(0, evidence[0].exitCode)
        assertEquals(1, applier.applied.size)
        assertEquals("a.txt", applier.applied[0].path)
        assertEquals(1, session.usage().commandsRun)
    }

    @Test
    fun `blocked plan never reaches the runner even after approve`() = runTest {
        val provider = FakeProvider(reply("SUMMARY: evil\nCOMMAND: rm -rf /data/data"))
        val runner = FakeRunner(ok("ls"))
        val session = session(provider, runner)

        session.submit("wipe it")
        assertEquals(TaskSession.Phase.BLOCKED, session.phase)

        try {
            session.executeApproved()
            fail("blocked plan must not execute")
        } catch (e: SessionException) {
            // expected
        }
        assertTrue(runner.calls.isEmpty())
    }

    @Test
    fun `reject stops before execution`() = runTest {
        val provider = FakeProvider(reply("SUMMARY: s\nCOMMAND: mkdir x :: make"))
        val runner = FakeRunner(ok("mkdir x"))
        val session = session(provider, runner)

        session.submit("task")
        session.reject()

        assertEquals(TaskSession.Phase.REJECTED, session.phase)
        try {
            session.executeApproved()
            fail("rejected plan must not execute")
        } catch (e: SessionException) {
            // expected
        }
        assertTrue(runner.calls.isEmpty())
    }

    @Test
    fun `first failing command halts the run and skips file changes`() = runTest {
        val provider = FakeProvider(
            reply(
                """
                SUMMARY: s
                COMMAND: first :: ok
                COMMAND: second :: boom
                COMMAND: third :: never
                FILE: a.txt :: CREATE
                BEGIN_CONTENT a.txt
                x
                END_CONTENT
                """.trimIndent()
            )
        )
        val runner = FakeRunner(ok("first"), CommandOutcome("second", 1, "", "err"))
        val applier = FakeApplier()
        val session = session(provider, runner, applier)

        session.submit("task")
        val evidence = session.executeApproved()

        assertEquals(TaskSession.Phase.ERROR, session.phase)
        assertEquals(2, evidence.size)
        assertEquals(listOf("first", "second"), runner.calls)
        assertTrue(applier.applied.isEmpty())
        assertTrue(session.lastError!!.contains("second"))
    }

    @Test
    fun `command timeout is captured as failing evidence`() = runTest {
        val provider = FakeProvider(reply("SUMMARY: s\nCOMMAND: slow :: wait"))
        val runner = FakeRunner(CommandOutcome("slow", null, "SLOW", ""))
        val session = session(provider, runner, timeoutMs = 50)

        session.submit("task")
        val evidence = session.executeApproved()

        assertEquals(TaskSession.Phase.ERROR, session.phase)
        assertEquals(1, evidence.size)
        assertTrue(!evidence[0].ok)
        assertTrue(evidence[0].stderr.contains("Timed out"))
    }

    @Test
    fun `token budget blocks the next submit`() = runTest {
        val provider = FakeProvider(reply("SUMMARY: s\nCOMMAND: ls :: x", prompt = 60_000, completion = 60_000))
        val session = session(provider, maxTokens = 100_000)

        session.submit("first")   // spends 120k, over budget after
        try {
            session.submit("second")
            fail("budget must stop the second submit")
        } catch (e: SessionException) {
            assertTrue(e.message!!.contains("budget"))
        }
        assertEquals(TaskSession.Phase.ERROR, session.phase)
        assertEquals(1, provider.calls)
    }

    @Test
    fun `plan with too many commands is rejected`() = runTest {
        val provider = FakeProvider(
            reply("SUMMARY: s\nCOMMAND: a\nCOMMAND: b\nCOMMAND: c")
        )
        val session = session(provider, maxCommands = 2)

        try {
            session.submit("task")
            fail("command cap must reject the plan")
        } catch (e: SessionException) {
            assertTrue(e.message!!.contains("exceeds"))
        }
        assertEquals(TaskSession.Phase.ERROR, session.phase)
    }

    @Test
    fun `cancel before execute prevents any run`() = runTest {
        val provider = FakeProvider(reply("SUMMARY: s\nCOMMAND: ls :: x"))
        val runner = FakeRunner(ok("ls"))
        val session = session(provider, runner)

        session.submit("task")
        session.cancel()
        val evidence = session.executeApproved()

        assertEquals(TaskSession.Phase.ERROR, session.phase)
        assertTrue(evidence.isEmpty())
        assertTrue(runner.calls.isEmpty())
        assertEquals("Cancelled", session.lastError)
    }

    @Test
    fun `provider failure surfaces as error phase`() = runTest {
        val provider = object : ChatProvider {
            override suspend fun complete(messages: List<ChatMessage>): ProviderReply {
                throw ProviderException("Provider HTTP 401")
            }
        }
        val session = session(provider)

        try {
            session.submit("task")
            fail("provider failure must throw")
        } catch (e: ProviderException) {
            assertEquals(TaskSession.Phase.ERROR, session.phase)
            assertEquals("Provider HTTP 401", session.lastError)
        }
    }

    @Test
    fun `checkpoint runs before the first write`() = runTest {
        val provider = FakeProvider(
            reply(
                """
                SUMMARY: s
                FILE: a.txt :: CREATE
                BEGIN_CONTENT a.txt
                one
                END_CONTENT
                FILE: b.txt :: CREATE
                BEGIN_CONTENT b.txt
                two
                END_CONTENT
                """.trimIndent()
            )
        )
        val applier = FakeApplier()
        val session = session(provider, applier = applier)

        session.submit("task")
        session.executeApproved()

        assertEquals(
            listOf("checkpoint:a.txt,b.txt", "apply:a.txt", "apply:b.txt"),
            applier.events
        )
        assertEquals(TaskSession.Phase.DONE, session.phase)
    }

    @Test
    fun `failed checkpoint writes nothing`() = runTest {
        val provider = FakeProvider(
            reply(
                """
                SUMMARY: s
                FILE: a.txt :: CREATE
                BEGIN_CONTENT a.txt
                one
                END_CONTENT
                """.trimIndent()
            )
        )
        val applier = FakeApplier().apply { checkpointResult = false }
        val session = session(provider, applier = applier)

        session.submit("task")
        session.executeApproved()

        assertEquals(TaskSession.Phase.ERROR, session.phase)
        assertTrue(applier.applied.isEmpty())
        assertEquals(1, applier.events.size)
    }

    @Test
    fun `malformed plan is quarantined before approval`() = runTest {
        val provider = FakeProvider(
            reply("SUMMARY: s\nFILE: a.txt :: CREATE\nBEGIN_CONTENT a.txt\nno end marker")
        )
        val session = session(provider)

        val plan = session.submit("task")

        assertEquals(TaskSession.Phase.BLOCKED, session.phase)
        assertTrue(plan.problems.isNotEmpty())
        assertTrue(session.lastError!!.contains("Unterminated"))
    }
}
