---
name: ace-error-handling
description: Use when the user wants to add, fix or review error handling in IBM App Connect Enterprise message flows, ESQL or JavaCompute code, including Try Catch design, MQ backout and poison messages, HTTP error replies and exception logging.
---

# ACE Error Handling Skill

## Purpose
- Use this skill when the user asks to add, fix or review error handling, exception handling, retries, backout, poison message handling or error logging in ACE artifacts.
- Also use it when the user asks for production-ready flows. For a new flow, start with the minimum strategy: wire each input node's `catch` terminal to the common error handler subflow, plus MQ backout settings or an HTTP error reply. For HTTP Input, also wire the `failure` terminal to the handler, because an unwired `failure` or `catch` terminal leaves the client waiting until `Maximum client wait time` expires (180 seconds by default). Do not add Try Catch nodes or other `failure` wiring unless the user asks for them.
- Without such a request, do not use this skill. The guardrails in [`skills/shared/message-flow-rules.md`](../shared/message-flow-rules.md) still apply.

## When not to use this skill
- If the request is only about message transformation and the user explicitly asks for no error handling, use [`skills/ace-esql/SKILL.md`](../ace-esql/SKILL.md) or [`skills/ace-message-flow/SKILL.md`](../ace-message-flow/SKILL.md) alone.

## Required reading order
1. [`skills/shared/skill-composition.md`](../shared/skill-composition.md)
2. [`skills/shared/error-handling-rules.md`](../shared/error-handling-rules.md)
3. The file for every transport the flow reads from **or writes to**, not only its input node: [`skills/shared/error-handling-mq.md`](../shared/error-handling-mq.md) for MQ Input or MQ Output, [`skills/shared/error-handling-file.md`](../shared/error-handling-file.md) for File Input or File Output, [`skills/shared/error-handling-http.md`](../shared/error-handling-http.md) for HTTP Input. A flow with HTTP Input and MQ Output needs both the HTTP and the MQ file. Do not read the others.
4. [`skills/shared/node-types.md`](../shared/node-types.md)
5. [`skills/shared/review-checklist.md`](../shared/review-checklist.md)

## Critical rules
- [`skills/shared/error-handling-rules.md`](../shared/error-handling-rules.md) is the single source of runtime facts. Do not contradict it, especially that a wired `catch` flow commits the transaction unless it throws.
- Every catch flow must either handle the error (log, deliver, commit) or rethrow it (log, throw, roll back). State which one in the response.
- Every catch path uses the common error handler defined in [`skills/shared/error-handling-rules.md`](../shared/error-handling-rules.md#common-error-handler). Reuse an existing `CommonErrorHandling` library. If none exists, create a shared library only when more than one application will use the handler; otherwise put the handler subflow inside the application. Never use a Trace node as the error log.
- Never generate empty ESQL handlers or Java `catch` blocks that swallow exceptions.
- The common error handler must work for every input type. It builds an HTTP reply only for HTTP input. Before reusing an existing handler, check that it does this, and update it if it does not.
- Apply the transport-specific rules for every transport the flow reads from or writes to, including its node property values and its review checklist. They cover the MQ queue script, backout, error queue and output headers, the File error directory, and the HTTP reply.
- The common error handler copies the LocalEnvironment as well as the message for non-HTTP input, and uses the error code `INVALID_FORMAT` for parse errors in any format.
- User message numbers are 2951 to 2999 for ESQL `THROW` and 3001 to 3049 for the Throw node. Do not invent message catalogs, other message numbers, node properties or terminal names.
- Use [`skills/ace-message-flow/SKILL.md`](../ace-message-flow/SKILL.md) or [`skills/ace-subflow/SKILL.md`](../ace-subflow/SKILL.md) for the `.msgflow` or `.subflow` structure, and [`skills/ace-esql/SKILL.md`](../ace-esql/SKILL.md) or [`skills/ace-java-compute/SKILL.md`](../ace-java-compute/SKILL.md) for the code.

## Output requirements
- Create or update the requested artifacts with the error handling applied.
- Summarize the error strategy in four points:
  1. Where errors are caught: `catch` or `failure` terminals, Try Catch nodes, ESQL handlers.
  2. The transaction outcome of each catch flow: handle and commit, or rethrow and roll back.
  3. Where failed messages go: HTTP status code, error queue, backout queue or dead-letter queue.
  4. What is logged and where: the error record fields, the logging destination (`LOG EVENT` by default, or the target the user named, such as an audit queue or a database) and the reference the client receives.
- State every assumption the user must configure, such as `BOTHRESH`, `BOQNAME` and transaction modes.
- When you create or change an MQ flow, give the MQSC script path and the `runmqsc` command to run before the first deployment. Not needed for a review or an ESQL or JavaCompute change that leaves the queues unchanged.
