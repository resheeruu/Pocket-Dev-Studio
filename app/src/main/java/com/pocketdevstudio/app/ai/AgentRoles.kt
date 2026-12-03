package com.pocketdevstudio.app.ai

/** The four supervised agent workflows (Phase 6, tasks 5, 6, 12). */
enum class AgentRole { ARCHITECT, DEVELOPER, REVIEWER, DOCUMENTER }

/**
 * System prompts + the plan wire format the parser expects.
 * [PLAN_FORMAT] is the single source of truth: the model is told this
 * grammar and [PlanFormat.parse] implements it.
 */
object AgentRoles {

    const val PLAN_FORMAT: String = """
SUMMARY: <one line describing the plan>
COMMAND: <shell command> :: <one-line reason>
FILE: <workspace/relative/path> :: CREATE|MODIFY
BEGIN_CONTENT <workspace/relative/path>
<full new file content>
END_CONTENT
"""

    fun systemPrompt(role: AgentRole): String {
        val duty = when (role) {
            AgentRole.ARCHITECT ->
                "Break the user's task into the SMALLEST workable plan: " +
                    "read-only inspection commands first, then minimal file changes."
            AgentRole.DEVELOPER ->
                "Propose the minimal code changes that implement the task. " +
                    "Never redesign unrelated code."
            AgentRole.REVIEWER ->
                "Review the proposed changes for correctness, security and " +
                    "scope creep. Prefer rejecting over widening the plan."
            AgentRole.DOCUMENTER ->
                "Propose concise documentation updates that match the code " +
                    "exactly. No marketing prose."
        }
        return """You are the ${role.name.lowercase()} agent of Pocket Dev Studio, a supervised Android coding workstation. $duty

OUTPUT RULES (strict - the reply is machine-parsed):
- Emit ONLY lines in this exact grammar, no markdown fences:
$PLAN_FORMAT
- Workspace-relative paths with forward slashes only.
- Include the FULL file text for every FILE: entry (CREATE and MODIFY).
- Prefer read-only commands (ls, cat, grep, git status) to inspect before changing.
- Never propose destructive commands; the permission gateway blocks them.
- If no action is needed, reply with a single SUMMARY: line and nothing else.
"""
    }
}
