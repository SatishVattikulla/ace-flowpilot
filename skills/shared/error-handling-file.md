# ACE Error Handling Rules: File

## Purpose
Rules for error handling in flows that read files with a File Input node or write them with a File Output node. Apply it together with [`skills/shared/error-handling-rules.md`](error-handling-rules.md), which defines the common error handler and the rules for every flow.

## File input flows
### File node properties
Use these exact values in the `.msgflow` file.
- File Input `failedFileAction`: `moveToBackout` (default), `delete` or `moveToBackoutWithTimestamp`. `noAction` is a File Output value, not a File Input value.
- File Input `processedFileAction`: `delete` (default), `moveToArchive` or `moveToArchiveWithTimestamp`.
- File Input `transactionMode`: `yes` or `no`. File Output has no `transactionMode` property, so do not set one.
- File Output `outputMode`: `createOrReplace` (default), `create`, `append`, `archiveAndReplace` or `archiveAndReplaceWithTimestamp`.

### File error output
- Wire the File Input `catch` terminal to the common error handler, then to a File Output node that writes to the error directory. Use the directory the user names; otherwise state an assumed directory, such as an `error` folder next to the input folder.
- The error file is the original file unchanged, so it can be fixed and dropped into the input folder again. The handler copies the message and the LocalEnvironment, as step 4 of the [Common error handler](error-handling-rules.md#common-error-handler) describes.
- The error file name carries the reference: the handler sets `OutputLocalEnvironment.Destination.File.Name` to `<reference>_<original file name>`, with a fallback such as `COALESCE(InputLocalEnvironment.File.Name, 'unknown')` so the name is never empty, for example `ERR-44fc..._order.xml`, so support can find the matching log entry. Leave the error File Output's `requestNameLocation` at its default, `$LocalEnvironment/Destination/File/Name`.
- Without a file name the File Output node fails (`BIP3325E`), the error path fails, and the input file stays in the `mqsitransitin` folder instead of reaching the error directory.
- The error path **handles and commits**: File Input `catch` to the handler to the error File Output, then the flow ends. The handler does not rethrow for File input, and nothing after the error File Output may throw. A rethrow rolls back, so the file does not reach the error directory: it stays in `mqsitransitin` or File Input moves it to `mqsibackout`.
- Leave the File Input `failure` terminal unwired unless the user asks for it. An error inside the File Input node itself, before the file is propagated, is then handled by the node's `failedFileAction`, so with `moveToBackout` the file goes to the `mqsibackout` folder. Say this in the response, so support knows to check that folder too.

## Review checklist
Check these before finishing, when the user asked for error handling:
- File flows: every File node property uses a valid value (File Input `failedFileAction` is never `noAction`), and failed files reach the error directory unchanged, named `<reference>_<original file name>`. The error path ends after the error File Output without a rethrow.
