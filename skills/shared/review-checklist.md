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

When the user asked for error handling, also apply the review checklist at the end of [`skills/shared/error-handling-rules.md`](error-handling-rules.md) and of the file for every transport the flow reads from or writes to.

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
