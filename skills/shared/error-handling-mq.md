# ACE Error Handling Rules: MQ

## Purpose
Rules for error handling in flows that read from or write to IBM MQ. Apply it together with [`skills/shared/error-handling-rules.md`](error-handling-rules.md), which defines the common error handler and the rules for every flow.

## MQ input flows: retries, backout and poison messages
- The MQ Input node `Transaction mode` values are `Automatic`, `Yes` (default) and `No`. Keep `Yes` when a message must not be lost.
- With `Automatic`, only persistent messages are received under sync point. Non-persistent messages (and every message with `No`) are received outside sync point, so a rollback cannot return them to the queue and backout processing does not apply. Do not use `Automatic` or `No` for business-critical messages unless the user accepts that risk.
- Retries are controlled by the input queue attributes `BOTHRESH` (backout threshold) and `BOQNAME` (backout queue). The MQ Input node has no retry count property. Ask the user for both values, or state the assumption, and define them in the MQSC script described in [MQ queue definitions](#mq-queue-definitions).
- When a transactional flow rolls back, the message returns to the input queue and is retried until it succeeds or the backout threshold is reached. MQ tracks the number of backouts in `MQMD.BackoutCount`, and increments it only for a message that was received under sync point and then rolled back. When the threshold is reached:
  1. If the MQ Input node `failure` terminal is wired, the message is propagated there.
  2. Otherwise it is put to the `BOQNAME` queue, if defined.
  3. Otherwise it is put to the queue manager dead-letter queue, if defined.
  4. Otherwise the message keeps looping through the node until the problem is resolved. This is a **poison message** that blocks the queue.
- If the backout threshold is reached a second time in the fail flow, the node tries the backout queue and then the dead-letter queue. Handle the error in the fail flow; do not rely on this fallback.
- A `BOTHRESH` of 0 behaves as 1, which means no retry. Use 2 for one retry.
- Always define `BOQNAME` (or wire the MQ Input `failure` terminal to an error queue) so a poison message cannot block the queue.
- Separate retryable errors from non-retryable ones. Retry transient errors, such as a database or backend that is unavailable, by rethrowing so MQ backout applies. Handle non-retryable errors, such as a validation or parse failure, the first time: log them, put the message to the error queue and let the transaction commit, because a retry cannot fix them. When the catch flow cannot tell which kind it has, rethrow.
- To keep an error record even when the flow rolls back, set the error queue MQ Output node `Transaction mode` to `No`. A `No` put is committed immediately. Verify this on a test queue, because it changes delivery guarantees.

### MQ node properties
Use these exact property names and values in the `.msgflow` file. A wrong name or value stops the flow from starting.
- Connect to the queue manager with `destinationQueueManagerName` on both MQ Input and MQ Output nodes. For a local queue manager, keep `connection="SERVER"` (the default).
- `queueManagerName` on an MQ Output node is not the connection. It names the queue manager that owns a remote target queue. Leave it empty for a local queue. Setting it instead of `destinationQueueManagerName` makes the node look for an MQEndpoint policy named `Default`, and the flow does not start (`BIP1361E`).
- MQ Output `persistenceMode` values are `automatic` (default), `yes`, `no` and `asQdef`. Use `yes` for a message that must not be lost. Any other value, such as `Persistent`, stops the flow (`BIP2211E`).
- `transactionMode` values are `automatic`, `yes` and `no`. The default is `yes` on MQ Input and `automatic` on MQ Output.
- Property values in the `.msgflow` file are lower case, even where the Toolkit shows them capitalized.

### MQ output message headers
- When a Compute node builds a new body for an MQ Output node, first copy the headers: `SET OutputRoot.Properties = InputRoot.Properties;` and `SET OutputRoot.MQMD = InputRoot.MQMD;`, or call `CopyMessageHeaders()` (see [ESQL considerations for use of CopyMessageHeaders()](esql-guidelines.md#esql-considerations-for-use-of-copymessageheaders-and-copyentiremessage)). Then create the body.
- Without an MQMD the output message has no `MQSTR` format. A JMS application then receives a `BytesMessage`, and `((TextMessage) msg).getText()` fails with `ClassCastException`. Receivers that ask MQ to convert the message also get unconverted bytes.

### MQ queue definitions
- When you create or change an MQ flow, include an MQSC script in the application project, named `mqsc/<application name>.mqsc`. It defines every queue that any node in the flow reads or writes: input, output, error and backout queues. The queue names must match the node properties exactly.
- Define the input queue with `BOTHRESH` and `BOQNAME`. Use the values the user gives. Otherwise use `BOTHRESH(2)` and `BOQNAME('<input queue>.BACKOUT')`, and state the assumption.
- In the response, give the script path and tell the user to run it with `runmqsc <queue manager> < <script>` before the first deployment. A flow that writes to a queue that does not exist rolls back, and the message ends up on the backout or dead-letter queue.

### MQ error queue message
- The message put to the error queue is the **original message, unchanged**, so it can be fixed and replayed. Never replace the body with an error JSON.
- Put the error details in message properties, in the MQRFH2 `usr` folder: at least `errorReference`, `errorCode` and `errorReason`. `errorReason` says what is wrong with the message in plain words: for a validation or parse error, use the same client-safe text an HTTP reply would use, such as "parcels must be a positive whole number."; otherwise use the root cause text. Never use a generic text such as "User generated exception". If the message has no MQRFH2 header, create it after the MQMD with `CREATE NEXTSIBLING OF OutputRoot.MQMD DOMAIN 'MQRFH2';`.
- Never add HTTP headers or an HTTP status code to an MQ message.

Source: [MQInput node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-mqinput-node), [MQOutput node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-mqoutput-node), [Handling MQInput node errors](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=flows-handling-mqinput-node-errors)

## Review checklist
Check these before finishing, when the user asked for error handling:
- MQ input flows state the `BOTHRESH` and `BOQNAME` assumptions, or wire the MQ Input `failure` terminal, so a poison message cannot block the queue.
- MQ flows include an MQSC script that defines every queue named in the flow (input, output, error, backout), with `BOTHRESH` and `BOQNAME` on the input queue.
- MQ nodes connect with `destinationQueueManagerName`, and every MQ property uses a valid lower-case value, for example `persistenceMode` is `automatic`, `yes`, `no` or `asQdef`.
- The MQ error queue receives the original message unchanged, with `errorReference`, `errorCode` and `errorReason` in MQRFH2 `usr` properties, and no HTTP headers. `errorReason` states the actual problem, such as the validation message, not a generic text.
- A Compute node that builds a new body for MQ output copies `Properties` and `MQMD` from the input first, so the output keeps the `MQSTR` format and JMS receivers get a `TextMessage`.
- MQ input flows that must not lose messages use `Transaction mode` `Yes`, not `Automatic` or `No`.
