# ACE Error Handling Rules

## Purpose
This document defines how to design and review error handling in IBM App Connect Enterprise (ACE) message flows, ESQL and JavaCompute code.

## When to use
Use this document when the user asks for error handling, exception handling, retries, backout, poison message handling, error logging or production-ready flows, or asks to review error handling, in a message flow, subflow, Compute node or JavaCompute node. ESQL or Java code that already throws or handles errors also uses it, as `ace-esql` and `ace-java-compute` describe.

## How errors move through a flow
Apply these runtime facts when designing or reviewing a flow. Do not contradict them.

- A node's `failure` terminal receives errors that occur **inside that node**. The message on the failure path is the message as it was before the node ran.
- If a node's `failure` terminal is not wired, the failure is turned into an exception and control returns to the **closest upstream node that can process it**: a Try Catch node, an AggregateReply node or the input node. It does not go to the `failure` terminal of an upstream node.
- A `catch` terminal only receives exceptions thrown by nodes **downstream** of it.
- If an input node's `catch` terminal is wired and the catch flow completes without throwing, the transaction is **not** rolled back. It is committed. Rollback happens only when the catch flow throws.
- If neither `failure` nor `catch` is wired on an input node, the node applies its own default processing, which differs by node type (see the MQ and HTTP files).
- When an exception returns control to a catch flow, the Root (message) tree and LocalEnvironment are restored to what they were at that node. Environment changes are kept, so Environment is the place to carry error context (for example a business key) into a catch flow. See the Environment guidance in [`skills/shared/esql-guidelines.md`](esql-guidelines.md).
- On a Try Catch node `catch` path, the message tree is the one the Try Catch node originally received. Changes made in the try flow are not present.
- Database updates made in the try flow are committed or rolled back according to the node's transaction setting, not by the Try Catch node. If they were committed, the catch flow must undo them when that matters.
- A Compute node with `Transaction` set to `Commit` (the default is `Automatic`) commits its database work regardless of whether the flow succeeds, so a later rollback cannot undo it. Use `Automatic` unless the user asks otherwise.
- A subflow is inlined into its parent flow and runs in the parent flow's transaction.
- By default, MQ and database work in a flow are not coordinated (two-phase). If the user needs both committed or rolled back together, say that the flow's coordinated transaction setting and a local queue manager are required; do not claim this happens by default.

Source: [Handling errors in message flows](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=flows-handling-errors-in-message), [TryCatch node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-trycatch-node), [Compute node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-compute-node)

## Flow design rules
- Every input node must have a deliberate error strategy. Wire its `catch` terminal to an error handler, or state in the response why the node default is acceptable.
- Use **one common error handler** for every flow, as defined in [Common error handler](#common-error-handler), instead of building logging and error replies separately in each flow or wiring every node's `failure` terminal individually.
- Use a Try Catch node around a sequence of nodes that needs local recovery, such as a backend call that should return a fallback reply instead of failing the whole flow.
- Wire a node's `failure` terminal only when that node needs specific handling.
- Input nodes use `Parse timing` `On Demand` by default, which delays parsing of the message body. A malformed body is then usually detected by the first node that reads it, not by the input node, and it reaches the nearest catch. If unparseable messages must be diverted at the input node, set `Parse timing` to `Complete` (or validate the message) and state this in the response.
- Every catch flow must end in exactly one of these outcomes, and the response must say which one:
  1. **Handle**: log the error, deliver it (error queue, error reply), and let the transaction commit.
  2. **Rethrow**: log the error, then throw (a Throw node, or ESQL `THROW`) so the transaction rolls back and the message is retried or backed out. `RESIGNAL` is valid only inside an ESQL handler, not as a general catch flow statement.
- Never let a catch flow end silently with no log, no reply and no error message. That loses the message.
- Keep the catch flow simple. An exception inside the catch flow causes a rollback, so it must not call the same backend that just failed.
- Use a Throw node (`ComIbmThrow.msgnode`) to raise a business error from flow logic without code. Its default message number is 3001, and 3001 to 3049 are reserved for user messages in the default catalog. Source: [Throw node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-throw-node)

## Transport-specific rules
Read the file for every transport the flow reads from **or writes to**, not only its input node. For example, a flow with an HTTP Input node and an MQ Output node needs both the HTTP and the MQ file. Do not read the others. Each file ends with its own review checklist.
- MQ (MQ Input or MQ Output nodes): [`skills/shared/error-handling-mq.md`](error-handling-mq.md)
- File (File Input or File Output nodes): [`skills/shared/error-handling-file.md`](error-handling-file.md)
- HTTP (HTTP Input and HTTP Reply nodes): [`skills/shared/error-handling-http.md`](error-handling-http.md)

## ESQL: raising errors
- Use `THROW USER EXCEPTION` for business and validation errors. The clause order is `SEVERITY`, `CATALOG`, `MESSAGE`, `VALUES`.
- Include `SEVERITY 3`. The default is 1, and IBM requires 3 on Windows so the event log reports the error correctly.
- Use a `MESSAGE` number from 2951 to 2999, the range reserved for users in the default catalog. Omit `CATALOG` to use the current version catalog (`BIPmsgs`).
- `VALUES` supplies the message inserts. The supplied messages cater for eight inserts. Use short, readable values, because they appear in logs and in the ExceptionList.
- In the ExceptionList, find your values by content, not by position: do not assume your first `VALUES` entry is `Insert[1]`.
- Do not invent other catalogs or message numbers outside the user range unless the user provides a custom catalog.
- For a business or validation error, set `Environment.Error.clientMessage` to a client-safe reason, such as "orderId is required.", before `THROW USER EXCEPTION`, for every input type. Environment survives the exception, so the common error handler uses this text in the HTTP reply, the MQ `errorReason` and the log.

```esql
IF COALESCE(FIELDVALUE(InputRoot.JSON.Data.orderId), '') = '' THEN
    SET Environment.Error.clientMessage = 'orderId is required.';
    THROW USER EXCEPTION SEVERITY 3 MESSAGE 2951 VALUES('Validation failed', 'orderId is missing');
END IF;
```

Source: [THROW statement](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=statements-throw-statement), [Creating message catalogs](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=extension-creating-message-catalogs)

## ESQL: handlers and database errors
- `DECLARE {CONTINUE | EXIT} HANDLER FOR SQLSTATE ...` declarations must be together at the top of their scope, before any other statements. `EXIT` resumes after the scope; `CONTINUE` resumes after the failing statement.
- A handler **absorbs** the exception, so the transaction commits. A handler must therefore log the error and then either recover deliberately or rethrow with `RESIGNAL;` (valid only inside a handler) or `THROW`.
- **Never generate an empty handler** such as `DECLARE CONTINUE HANDLER FOR SQLSTATE LIKE '%' BEGIN END;`. It silently swallows every error.
- `SQLSTATE` starts with `D` for database errors. Integration node errors use fixed values such as `S22012` (divide by zero). For user exceptions the state comes from the `THROW` inserts, so test it before routing a handler on it. Handlers are searched in declaration order, so declare specific handlers first and any `LIKE '%'` handler last.
- Keep the Compute node property `Throw exception on database error` selected (the default). If the user turns it off, the ESQL must check `SQLCODE` and `SQLSTATE` after every database statement and `THROW` on failure; otherwise database errors are ignored.

```esql
CREATE FUNCTION Main() RETURNS BOOLEAN
BEGIN
    DECLARE EXIT HANDLER FOR SQLSTATE LIKE 'D%'
    BEGIN
        -- Add context, then rethrow so the flow's catch strategy applies
        THROW USER EXCEPTION SEVERITY 3 MESSAGE 2952
            VALUES('Database insert failed', SQLSTATE, SQLCODE, SQLERRORTEXT);
    END;

    INSERT INTO Database.DATASOURCE_NAME.SCHEMA.ORDERS (ORDER_ID) VALUES (FIELDVALUE(InputRoot.JSON.Data.orderId));
    CALL CopyEntireMessage();
    RETURN TRUE;
END;
```

Source: [DECLARE HANDLER statement](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=statements-declare-handler-statement), [RESIGNAL statement](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=statements-resignal-statement), [SQLSTATE function](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=functions-sqlstate-function), [Compute node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-compute-node)

## ESQL: reading the ExceptionList in a catch flow
- In a Compute node, read the exception tree through `InputExceptionList`.
- Each exception (for example `RecoverableException`, `ParserException`, `DatabaseException`, `UserException`) can contain `Number`, `Severity`, `Catalog`, `Label` (the node that raised it), an optional `Text` and zero or more `Insert` elements (`Type`, `Text`). A nested exception, if present, is the last child of its parent.
- The **innermost** exception is closest to the root cause. Walk down with `MOVE ... LASTCHILD` until the move fails, and keep the values of the last element that has a `Number`.
- Make routing decisions on `Number` (and `Catalog`). IBM states that `File`, `Line`, `Function` and `Text` must not be used for decision making; log them only.

```esql
DECLARE ex REFERENCE TO InputExceptionList.*[1];
DECLARE errNumber INTEGER 0;
DECLARE errText CHARACTER '';
DECLARE errNode CHARACTER '';
WHILE LASTMOVE(ex) DO
    IF FIELDVALUE(ex.Number) IS NOT NULL THEN
        SET errNumber = FIELDVALUE(ex.Number);
        SET errNode = COALESCE(FIELDVALUE(ex.Label), errNode);
        SET errText = COALESCE(FIELDVALUE(ex.Text), '');
        FOR ins AS ex.Insert[] DO
            SET errText = errText || ' | ' || COALESCE(FIELDVALUE(ins.Text), '');
        END FOR;
    END IF;
    MOVE ex LASTCHILD;
END WHILE;
```

Source: [Exception list tree](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=assembly-exception-list-tree), [Accessing the ExceptionList tree using ESQL](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=tree-accessing-exceptionlist-using-esql)

## JavaCompute exceptions
- `evaluate()` throws `MbException`. Let `MbException` propagate unchanged; do not catch it and continue.
- Catch checked or runtime exceptions only to add context, then rethrow as `MbUserException`, the subclass with a public constructor:

```java
} catch (NumberFormatException e) {
    throw new MbUserException(this, "evaluate()", "", "", e.toString(), null);
}
```

- Never write `catch (Exception e) { }` or log and return without propagating. That bypasses the flow's catch strategy and commits a broken message.
- Read the exception tree with `inAssembly.getExceptionList()`.

Source: [JavaCompute node exception handling](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=java-javacompute-node-exception-handling), [Accessing the ExceptionList tree using Java](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=node-accessing-exceptionlist-tree-using-java)

## Common error handler
Every catch path uses one reusable error handler, so all flows log and report errors the same way.

- **Reuse first.** If the workspace already has a `CommonErrorHandling` shared library with a `CommonErrorHandler.subflow`, reference it and do not create another one.
- **Check before you reuse.** Read the existing handler's ESQL. It must support the new flow's input type, as step 4 describes. If it always builds an HTTP reply, for example because it was created for an HTTP flow, update the shared handler so it branches on the input type. Keep its HTTP behaviour unchanged, and do not create a second handler.
- **One handler, every transport.** The handler is shared by every flow that references it, so its full contract is listed here, even when you only read one transport file:
  - Every input: the reference, the error record, the `LOG EVENT` entry and `INVALID_FORMAT` for parse errors of the incoming message only (steps 1 to 3).
  - HTTP input: build the client reply, as defined in [HTTP client reply](error-handling-http.md#http-client-reply).
  - Any other input: copy the message and the LocalEnvironment unchanged. MQ adds `errorReference`, `errorCode` and `errorReason` in MQRFH2 `usr` properties, as defined in [MQ error queue message](error-handling-mq.md#mq-error-queue-message). File sets the error file name to `<reference>_<original file name>`, as defined in [File error output](error-handling-file.md#file-error-output).
  - When you change the handler for one transport, never remove or change the branch of another transport. Say in the response that the shared handler changed, and that every flow that references it must be redeployed and retested.
- **Otherwise create it once:**
  - Put it in a shared library project named `CommonErrorHandling` when more than one application will use it. Otherwise put it inside the application. Even for a single flow, the catch path goes to this subflow, never to a one-off Compute node.
  - Place the subflow in a named broker schema, for example `common/error`, never in the default schema. A subflow in a shared library must not be in the default schema.
  - Add the library reference to the application's `.project` and `application.descriptor` as defined in [`skills/shared/ace-projects.md`](ace-projects.md).
  - A shared library must be deployed with or before the applications that reference it, so tell the user to include it in the same BAR file.
- **What the subflow does, in this order:**
  1. **Creates the error reference first.** Use a business key carried in Environment if there is one, otherwise `UUIDASCHAR`. The log, the reply and any error message must all carry this same reference.
  2. **Builds the error record** in `Environment.Error`: the reference, flow name (the `MessageFlowLabel` broker property, written in ESQL as `SET vFlowName = MessageFlowLabel;`, never a hardcoded name; in the shared subflow it returns the calling flow's name, while `InputProperties.MessageFlowLabel` is empty), failing node (`Label`), error `Number`, root cause text with inserts (read as described in the ExceptionList section), a timestamp and a `retryable` flag (see the MQ rules).
     - A parse error of the incoming message (a `ParserException` in the ExceptionList) uses the error code `INVALID_FORMAT` for every input type. Do not name a format such as JSON in the code or the message, because the handler is shared by JSON, XML and other inputs.
     - A `ParserException` raised after the incoming message was read, for example while parsing a reply from an HTTP Request or MQ Get node, is a server error, not a client error: use the generic error, status 500 for HTTP, and treat it as retryable. Message bodies are parsed only when first read, so the failing node in the ExceptionList cannot tell the two apart. Instead, the main flow sets `Environment.Error.requestParsed = TRUE` once it has read and validated the incoming message, and the handler treats a `ParserException` as `INVALID_FORMAT` only when that flag is not set.
  3. **Logs the record** with `LOG EVENT SEVERITY 3 MESSAGE 2951 VALUES(...)`, which writes to the integration server's event log, where operations and monitoring tools collect it. Put the reference in the first insert, and log the client-safe reason as well as the root cause text, for example `VALUES(reference, flow name, error code, reason, failing node, root cause)`. For a validation error the root cause text is only "User generated exception", and for an input with no reply and no message properties, such as File, the log entry is the only place the reason is recorded. The supplied messages 2951 to 2999 cater for up to ten inserts. A Log node (activity log) can be added when the user asks for it.
  4. **Builds the output for the input type.** The handler must work for every input node, so it must not assume HTTP. Check `EXISTS(InputRoot.HTTPInputHeader[])`:
     - **HTTP input:** build the client reply, as defined in [HTTP client reply](error-handling-http.md#http-client-reply).
     - **Any other input, such as MQ or File:** do not build a reply. Copy the original message unchanged with `SET OutputRoot = InputRoot;`, and copy the LocalEnvironment with `SET OutputLocalEnvironment = InputLocalEnvironment;`, because it carries values the output node needs, such as the input file name. Then add the error details for the transport: for MQ as message properties, as defined in [MQ error queue message](error-handling-mq.md#mq-error-queue-message); for File in the error file name, as defined in [File error output](error-handling-file.md#file-error-output). Do not set a status code or HTTP headers.
  5. **Ends at its Output terminal.** The parent flow decides the outcome:
     - HTTP: wire it to an HTTP Reply node that returns the status code and a JSON body with `status`, `errorCode`, `message` and `reference`.
     - MQ, non-retryable: wire it to the error queue MQ Output node, then commit. Use the error queue the user names; otherwise state an assumed name such as `<input queue>.ERROR`, and define it in the MQSC script described in [MQ queue definitions](error-handling-mq.md#mq-queue-definitions). Never put errors on the business output queue.
     - File: wire it to the error File Output node, as defined in [File error output](error-handling-file.md#file-error-output).
     - MQ, retryable: wire it to a Throw node, so the transaction rolls back and backout applies.
- **Optional central sink.** If the user names one, also send the error record to an error queue, a topic or a central error service. Do not invent a destination.
- Do not log full payloads that may contain personal or confidential data unless the user asks for it. For MQ, put the original message unchanged on the error queue, as defined in [MQ error queue message](error-handling-mq.md#mq-error-queue-message), so it can be replayed after the fix.
- **Never use a Trace node or Trace file as the error log.** IBM advises removing Trace nodes or switching them off (destination `None`) once the flow is tested. Use a Trace node only when the user asks for a temporary diagnostic aid, and say it must be removed before production.
- For diagnosis only, the integration server exception log can be enabled in the `ExceptionLog` settings of `server.conf.yaml`. It is a rolling set of 4 files that overwrite the oldest data, so it is not the flow's error log.

Source: [LOG statement](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=statements-log-statement), [Shared libraries](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=libraries-shared), [Log node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-log-node), [Trace node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-trace-node), [Enabling the exception log](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=flows-enabling-exception-log)

## Review checklist
Check these before finishing, when the user asked for error handling. Then check the list in the file for each transport the flow uses.
- Every input node has a deliberate error strategy: its `catch` terminal is wired to an error handler, or the response states why the node default is acceptable.
- Every catch flow either handles the error (log, deliver, commit) or rethrows it (log, throw, roll back).
- `THROW USER EXCEPTION` uses `SEVERITY 3` and a message number in the user range 2951 to 2999 unless the user provided a custom catalog. A Throw node uses a message number in the range 3001 to 3049.
- For non-HTTP input, the common error handler copies both the message and the LocalEnvironment, and parse errors of the incoming message use `INVALID_FORMAT`, not a format-specific code such as `INVALID_JSON`. A parse error after `Environment.Error.requestParsed` is set is a server error.
- The common error handler builds an HTTP reply only for HTTP input, so it can be reused by MQ, File and other flows.
- A Compute node `Transaction` property is `Commit` only when the user asked for database work to survive a flow rollback.
- Catch paths use the common error handler subflow: an existing `CommonErrorHandling` library is reused, not duplicated.
- The error reference is created before logging, and the same reference appears in the log, the reply and any error message.
- Every handled error is logged with `LOG EVENT` (or a Log node) with the reference, flow name (from `MessageFlowLabel`, never empty), failing node, error number, client-safe reason and root cause text.
- No Trace node is used as the error log. A Trace node added for diagnosis is flagged for removal before production.

## Related files
- [`skills/ace-error-handling/SKILL.md`](../ace-error-handling/SKILL.md)
- [`skills/shared/message-flow-rules.md`](message-flow-rules.md)
- [`skills/shared/esql-guidelines.md`](esql-guidelines.md)
- [`skills/shared/java-guidelines.md`](java-guidelines.md)
- [`skills/shared/node-types.md`](node-types.md)
- [`skills/shared/review-checklist.md`](review-checklist.md)
- [`skills/shared/error-handling-mq.md`](error-handling-mq.md)
- [`skills/shared/error-handling-file.md`](error-handling-file.md)
- [`skills/shared/error-handling-http.md`](error-handling-http.md)
