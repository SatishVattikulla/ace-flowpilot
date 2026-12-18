# ACE Error Handling Rules: HTTP Input

## Purpose
Rules for error handling in flows that receive HTTP requests. Apply it together with [`skills/shared/error-handling-rules.md`](error-handling-rules.md), which defines the common error handler and the rules for every flow.

## HTTP input flows
- The HTTP Input `failure` terminal receives messages that fail validation. The `catch` terminal receives exceptions thrown downstream. The `HTTP Timeout` terminal is used only when the integration server uses the embedded HTTP listener; the nodes wired to it must include an HTTP Reply node.
- If a downstream exception is not caught and returns to the HTTP Input node, the node returns an error reply built from the exception in the format set by its `Fault format` property (SOAP 1.1 by default; SOAP 1.2, HTML and JSON are also available).
- IBM's terminal description also says that if the `failure` or `catch` terminal is not wired, the message is discarded and the client receives an error when the `Maximum client wait time` expires (180 seconds by default). Whenever no reply is sent within that time, the client receives a timeout fault.
- Therefore wire both the `catch` and the `failure` terminal of the HTTP Input node to the common error handler, and every catch path in an HTTP flow must end in an HTTP Reply node (`ComIbmWSReply.msgnode`) with an explicit status code and a JSON error body.
- Set the status code in `OutputLocalEnvironment.Destination.HTTP.ReplyStatusCode`, for example 500 for a server error or 400 for a validation error. It overrides any status code in the reply headers, and the Compute node `Compute mode` must include LocalEnvironment.
- Fallback only, when the reply cannot be set through LocalEnvironment: set `X-Original-HTTP-Status-Code` in `HTTPReplyHeader`, and create that header before any body folder, as defined in [`skills/ace-esql/SKILL.md`](../ace-esql/SKILL.md). A body folder created first causes `BIP6062W`.
- Do not return ExceptionList text, stack details or internal host names to the client. Return a short message and the error reference, and log the details, as defined in [Common error handler](error-handling-rules.md#common-error-handler).

Source: [HTTPInput node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-httpinput-node), [HTTPReply node](https://www.ibm.com/docs/en/app-connect/13.0.x?topic=nodes-httpreply-node)

### HTTP client reply
When the common error handler receives HTTP input, it builds a safe, meaningful reply:
- For a business or validation error, use status 400 and the `Environment.Error.clientMessage` text that the raising code set, as defined in [ESQL: raising errors](error-handling-rules.md#esql-raising-errors).
- For a `ParserException` in the client request (detect it while walking the ExceptionList with `FIELDNAME(ex) = 'ParserException'`, while `Environment.Error.requestParsed` is not set), use the error code `INVALID_FORMAT`, the message "The request body is not valid" and status 400. A `ParserException` from a backend reply, after the request was read, returns 500, as defined in step 2 of the [Common error handler](error-handling-rules.md#common-error-handler). Do not name a format such as JSON in the code or the message, because the handler is shared by JSON, XML and other inputs.
- Validate numeric input before using it: `CAST(FIELDVALUE(x) AS DECIMAL DEFAULT NULL)`, and raise a validation error when the result is NULL, so a value such as "abc" returns 400, not 500.
- The Compute node in the subflow sets `OutputLocalEnvironment.Destination.HTTP.ReplyStatusCode`, so it must have `computeMode="destinationAndMessage"`. Without it the status code is ignored and the client receives 200.
- Set `OutputRoot.HTTPReplyHeader."Content-Type" = 'application/json'` before creating `OutputRoot.JSON`, whatever the request's content type, so an XML or text request still receives a correctly labelled JSON error. A header created after the body folder causes `BIP6062W`.
- For anything else, use a generic message and status 500.
- Never return ExceptionList text, node names, file paths or host names.

## Review checklist
Check these before finishing, when the user asked for error handling:
- The HTTP Input `catch` and `failure` terminals are both wired, and every catch path in an HTTP flow ends in an HTTP Reply node with an explicit status code and `Content-Type: application/json`, and does not expose internal error details. The status is set in `OutputLocalEnvironment.Destination.HTTP.ReplyStatusCode`.
- Client error messages are meaningful and safe: 400 with a client-safe text for validation errors and parse errors of the request, 500 with a generic text otherwise, including parse errors of a backend reply.
