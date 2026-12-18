# ACE Skill Review Checklist

## Purpose
Use this checklist before returning generated ACE artifacts.

## When to use
Use this checklist after generating or updating ACE artifacts and before finalizing a response.

## Checklist

### Artifact correctness
- The correct artifact type was created.
- The generated files were placed in the correct project type.

### Project metadata — Application projects
When a new Application project is created, **all four of the following files must be present in the output** — not described in prose, actually created:
- `.project` — contains **exactly 2 natures**: `com.ibm.etools.msgbroker.tooling.applicationNature` and `com.ibm.etools.msgbroker.tooling.messageBrokerProjectNature`. Do not add extra natures.
- `.settings/org.eclipse.core.resources.prefs` — **must be created as a file and contain the following exact content verbatim:**
```properties
eclipse.preferences.version=1
encoding/<project>=UTF-8
```
- The `.msgflow` file(s) requested by the user.

### Project metadata — Policy projects
- Any new Policy project contains the required metadata files.

### Message flow nodes
- Every message flow node uses a validated `xmi:type`.
- HTTP Input and HTTP Reply nodes use `ComIbmWSInput.msgnode` and `ComIbmWSReply.msgnode` — **not** `ComIbmHTTPInput` or `ComIbmHTTPReply`.
- If any Compute node reads `InputRoot.XMLNSC.*`, confirm the upstream Input node has `messageDomainProperty` of `XMLNSC`. If it reads `InputRoot.JSON.Data`, confirm `messageDomainProperty` of `JSON`. A missing or mismatched messageDomainProperty causes silent empty-tree failures at runtime.

### Connector-specific
- Connector-specific rules were applied where relevant.
- Required schema files were created where relevant.
- Required policy files were created where relevant.

### ESQL correctness
- No direct cross-domain tree assignment (`SET OutputRoot.JSON.Data = InputRoot.XMLNSC.*`) — this produces duplicate keys for repeated elements.
- A repeatability table was built for every element at every nesting depth before writing code. Every element that can repeat is mapped to a `JSON.Array`, not a scalar.
- Every repeating element is iterated with `DECLARE ... REFERENCE TO [1]` + `WHILE LASTMOVE` + `MOVE ... NEXTSIBLING NAME`, with a `NAMESPACE` clause when the element is namespace-qualified. An existing `FOR ... AS ...[] DO` loop is valid and is not a defect.
- Every JSON array is declared with `CREATE FIELD ... IDENTITY (JSON.Array)` before being populated.
- Every JSON array object is created with `CREATE LASTCHILD ... TYPE Name` before its fields are assigned.
- Every scalar read from the XMLNSC tree uses `FIELDVALUE()`.
- Output domain is initialised with `CREATE LASTCHILD OF OutputRoot DOMAIN 'JSON'` + `CREATE FIELD OutputRoot.JSON.Data` — not `SET OutputRoot.JSON.Data = NULL`.
- `CREATE OUTPUTROOT DOMAIN(...)` does not appear anywhere — it is not valid ACE ESQL syntax.
- There is no such built-in ESQL function named `RANDOM` although there is a built-in function named `RAND`

### Error handling
Always:
- No empty ESQL handler (`DECLARE ... HANDLER ... BEGIN END;`) and no Java `catch` block that swallows an exception.
- No `catch` or `failure` path that ends silently. A path that was added logs the error and then rethrows or delivers it.
- Transaction and error-related node properties keep their defaults unless the user asked to change them.

Only when the user asked for error handling:
- Every input node has a deliberate error strategy: its `catch` terminal is wired to an error handler, or the response states why the node default is acceptable.
- Every catch flow either handles the error (log, deliver, commit) or rethrows it (log, throw, roll back).
- `THROW USER EXCEPTION` uses `SEVERITY 3` and a message number in the user range 2951 to 2999 unless the user provided a custom catalog. A Throw node uses a message number in the range 3001 to 3049.
- MQ input flows state the `BOTHRESH` and `BOQNAME` assumptions, or wire the MQ Input `failure` terminal, so a poison message cannot block the queue.
- MQ flows include an MQSC script that defines every queue named in the flow (input, output, error, backout), with `BOTHRESH` and `BOQNAME` on the input queue.
- MQ nodes connect with `destinationQueueManagerName`, and every MQ property uses a valid lower-case value, for example `persistenceMode` is `automatic`, `yes`, `no` or `asQdef`.
- The MQ error queue receives the original message unchanged, with `errorReference`, `errorCode` and `errorReason` in MQRFH2 `usr` properties, and no HTTP headers. `errorReason` states the actual problem, such as the validation message, not a generic text.
- A Compute node that builds a new body for MQ output copies `Properties` and `MQMD` from the input first, so the output keeps the `MQSTR` format and JMS receivers get a `TextMessage`.
- For non-HTTP input, the common error handler copies both the message and the LocalEnvironment, and parse errors use `INVALID_FORMAT`, not a format-specific code such as `INVALID_JSON`.
- File flows: every File node property uses a valid value (File Input `failedFileAction` is never `noAction`), and failed files reach the error directory unchanged, named `<reference>_<original file name>`.
- The common error handler builds an HTTP reply only for HTTP input, so it can be reused by MQ, File and other flows.
- MQ input flows that must not lose messages use `Transaction mode` `Yes`, not `Automatic` or `No`.
- A Compute node `Transaction` property is `Commit` only when the user asked for database work to survive a flow rollback.
- Every catch path in an HTTP flow ends in an HTTP Reply node with an explicit status code and does not expose internal error details. The status is set in `OutputLocalEnvironment.Destination.HTTP.ReplyStatusCode`, or in `HTTPReplyHeader` created before any body folder (`BIP6062W`).
- Catch paths use the common error handler subflow: an existing `CommonErrorHandling` library is reused, not duplicated.
- The error reference is created before logging, and the same reference appears in the log, the reply and any error message.
- Every handled error is logged with `LOG EVENT` (or a Log node) with the reference, flow name, failing node, error number and root cause text.
- No Trace node is used as the error log. A Trace node added for diagnosis is flagged for removal before production.
- Client error messages are meaningful and safe: 400 with a client-safe text for validation and parse errors, 500 with a generic text otherwise.

### Simplicity
- The flow topology is the minimum required to satisfy the request. Do not add Compute nodes, ESQL files, or transformation logic unless the user explicitly asked for transformation. A direct wire from Input to Reply is correct for a pass-through or echo pattern.

### Final response
- Version-specific assumptions were either confirmed or clearly stated.
- The final response includes a concise summary of what was created.
- If a new Application project was created, include the ACE Toolkit import guidance.

## Related files
- [`skills/shared/ace-projects.md`](ace-projects.md)
- [`skills/shared/policy-projects.md`](policy-projects.md)
- [`skills/shared/message-flow-rules.md`](message-flow-rules.md)
- [`skills/shared/error-handling-rules.md`](error-handling-rules.md)
