# ACE Test Cases

## Purpose
This document defines ACE-focused guidance for creating and refining ACE Test Cases which are saved in ACE Test Projects and can be executed using the ACE Unit Testing framework

## When to use
Use this document when generating or reviewing ACE Test Cases. ACE Test Cases can be used for different purposes. This skill uses the following terminology:
1. A Unit Test is an ACE Test Case which aims to test ONE message flow node (Compute, JavaCompute, Mapping, Filter, Route etc.).  Unit Tests will not require external systems to be available in order to execute. They will include stubs, test doubles or mocks in place of external systems.
2. A Component Test is an ACE Test Case which aims to test more than one message flow node. Component tests will typically involve testing a whole subflow or a sequence of several message flow nodes within a message flow. Component Tests will not require external systems to be available in order to execute. They will include stubs, test doubles or mocks in place of external systems.
3. A Integration Test aims to test more than one message flow node and can even involve multiple message flows acting together. Integration Tests may require external systems to be available in order to execute. Integration Tests may not be appropriate for running as an ACE Test Case in an ACE Test Project, executed using the ACE Unit Testing framework.

## Inputs you must read first

When generating a new ACE Unit Test or Component Test, you must first: read 
1. Locate the relevant ACE Project (most likely an Application project, a REST API project or an Integration Service project) which contains the flow source which needs to be tested and is defined in the `.msgflow` / `.subflow` file
2. Read the `.msgflow` / `.subflow` source files. Use this to find out message flow node names, terminal names and subflow nesting. Never derive an expected value from the code under test.
3. Read the `.esql` / `.java` / `.map` files which are invoked as part of the message flow's execution.

## Where the tests live

- ACE Test Cases are saved in ACE Test Projects.
- ACE Test Project name should be `<Application>_Test`, where `<Application>` is the name of the Application project which contains the message flow which needs to be tested. 
- If the project does not already exist, create it using the guidance in [`skills/shared/test-projects.md`](test-projects.md).
- The `.java` source file containing one or more ACE Test Cases should be located at `<Application>_Test/src/main/java/<package path>/<Application>_<MessageFlow>_<Node>_Tests.java`
- If the message flow which needs to be tested includes a subflow, then the `.java` source file containing one or more ACE Test Cases should be located at `<Application>_Test/src/main/java/<package path>/<Application>_<MessageFlow>_<SubflowNode>_<Node>_Tests.java`
- The `.java` source file represents a single public class and should contain all the ACE Test Cases for testing a single message flow node.
- Within the class, there should be one `@Test` method per behaviour of a message flow node that you wish to test. This method is the ACE Test Case. ACE Test Cases 
- Each ACE Test Case should have its own unique name. A standard convention is to use a four digit suffix to number each ACE Test Case which is testing a given message flow node. This provides for plenty of expansion space as it allows for up to 9999 separate Test Cases for a single message flow node. You can group together multiple ACE Test Cases in a single java file and you do not need to create a separate Java file for every message flow node's test cases.

## How to address a message flow node in an ACE Test Case

- Build a `SpyObjectReference` using the names in the message flow source `.msgflow` file:
```java
SpyObjectReference ref = new SpyObjectReference()
    .application("<Application>")
    .messageFlow("<MessageFlow>")
    .subflowNode("<SubflowNode>")   // repeat for each nesting level, omit if none
    .node("<Node>");
NodeSpy spy = new NodeSpy(ref);
```
- Names are the node LABELS in the flow, including spaces. Read them from the `.msgflow` / `.subflow` XML source file. Do not guess.
- Terminal names (such as `in`, `out`, `out1`, `failure`, ...) also come from the flow XML. When creating ACE Test Cases for a message flow node, you can extract the input and output terminal names from the `<connections>` elements of the .msgflow. Tests should asset on every wired output terminal, and the terminal names must come only from the msgflow xml.



## How to define the input and output data for an ACE Test Case

Use a recorded message assembly file (with the `.mxml` extension) when:
  - A suitable message assembly file is explicitly mentioned or provided by the user
  - A suitable message assembly file already exists in `src/main/resources` (you can inspect the checkpoint/source and checkpoint/target elements within the `.mxml` file to determine which message flow node they relate to).
  - A suitable message assembly file has been generated (recorded) as a result of the user previously using the Flow Exerciser in the ACE Toolkit
  - A suitable message assembly file has been captured as a result of the user previously pushing data through a message flow which has been deployed to an integration server which has configuration in its server.conf.yaml file to turn on the recording of messages. An example of how to configure the server.conf.yaml file is:

```
ResourceManagers:
  RecordedMessageManager:
    recordedMessagePath: 'C:\temp\MyRecordedMessages'         # Set the directory to store recorded messages
    recordAllMessages: true        # Set to 'true' to enabling recording of messages from all message flows  
```

Here is an example for generating an expected output message for an ACE Test Case using a recorded message assembly file (with `.mxml` extension):
```java
		// Create the input message from a recorded message assembly file with the name inputRecordedMessageAssemblyFile.mxml
		TestMessageAssembly inputMessageAssembly = new TestMessageAssembly();
		try {
			String inputRecordedMessageAssemblyFilePath = "/inputRecordedMessageAssemblyFile.mxml";
			InputStream inputMessageStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(inputRecordedMessageAssemblyFilePath);
			if (expectedMessageStream == null) {
				throw new TestException("Unable to locate message assembly file: " + inputRecordedMessageAssemblyFilePath);
			}
			inputMessageAssembly.buildFromRecordedMessageAssembly(inputMessageStream);
		} catch (Exception ex) {
			throw new TestException("Failed to load input message", ex);
		}
		
		// Create the output message from a recorded message assembly file with the name outputRecordedMessageAssemblyFile.mxml
		TestMessageAssembly expectedMessageAssembly = new TestMessageAssembly();
		try {
			String outputRecordedMessageAssemblyFilePath = "/outputRecordedMessageAssemblyFile.mxml";
			InputStream expectedMessageStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(outputRecordedMessageAssemblyFilePath);
			if (expectedMessageStream == null) {
				throw new TestException("Unable to locate message assembly file: " + outputRecordedMessageAssemblyFilePath);
			}
			expectedMessageAssembly.buildFromRecordedMessageAssembly(expectedMessageStream);
		} catch (Exception ex) {
			throw new TestException("Failed to load output message", ex);
		}

		// Call the message flow node with the Message Assembly
		nodeSpy.evaluate(inputMessageAssembly, true, "in");

		try {
			TestMessageAssembly actualMessageAssembly = null;
			actualMessageAssembly = nodeSpy.propagatedMessageAssembly("out", 1);						
			// Assert that the actual message tree matches the expected message tree
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly).ignoreTimeStamps());
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}
```

If there is no suitable message assembly file available, the ACE Test Case itself can use Java code to build up an input or an expected output logical tree structure field by field.
  - Here is an example for generating the input and expected output messages from scratch for JSON as part of a unit test:
```java
		// Define the SpyObjectReference
		SpyObjectReference nodeReference = new SpyObjectReference().application("ExampleApplication").messageFlow("ExampleJSON").node("Compute");

		// Initialise a NodeSpy
		NodeSpy nodeSpy = new NodeSpy(nodeReference);

		// Create an empty JSON input message from scratch
		TestMessageAssembly inputMessageAssembly = new TestMessageAssembly();
		inputMessageAssembly.buildJSONMessage("{}");
		
		// Create an output JSON message from scratch and set the fields and values that are expected to be returned from the node
		TestMessageAssembly expectedMessageAssembly = new TestMessageAssembly();
		// To correctly create the output parser, the next line is needed when operating with the JSON domain
		expectedMessageAssembly.buildJSONMessage("{}");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleBinaryField").setValue(new byte[] {0x68, 0x65, 0x6C, 0x6c, 0x6f});
		expectedMessageAssembly.messagePath("JSON.Data.ExampleBooleanField").setValue("TRUE", "BOOLEAN");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleCharacterField").setValue("hello");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleDatetimeField").setValue("2026-11-30 16:28:27.499001", "TIMESTAMP");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleDecimalField").setValue("0.1234", "DECIMAL");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleFloatField").setValue(Double.valueOf(3.14159));
		expectedMessageAssembly.messagePath("JSON.Data.ExampleIntegerField").setValue(Long.valueOf(123));
		
		// Call the message flow node with the Message Assembly		
		nodeSpy.evaluate(inputMessageAssembly, true, "in");
		
		try {
			TestMessageAssembly actualMessageAssembly = null;
			actualMessageAssembly = nodeSpy.propagatedMessageAssembly("out", 1);						
			// Assert that the actual message tree matches the expected message tree
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly).ignoreTimeStamps());
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}
```
  - The above example could be used to test the expected output from Compute node ESQL like this:
```
		SET OutputRoot.Properties = InputRoot.Properties;
		CREATE LASTCHILD OF OutputRoot DOMAIN('JSON');
		-- JSON does not have the concept of a binary type
		-- So ExampleBinaryField becomes a string when serialized
		SET OutputRoot.JSON.Data.ExampleBinaryField = X'68656C6C6F';
		SET OutputRoot.JSON.Data.ExampleBooleanField = TRUE;			
		SET OutputRoot.JSON.Data.ExampleCharacterField = 'hello';
		-- JSON does not have the concept of a datetime type
		-- So ExampleDatetimeField becomes a string when serialized
		DECLARE myTimestamp TIMESTAMP '2026-11-30 16:28:27.499001';
		SET OutputRoot.JSON.Data.ExampleDatetimeField = myTimestamp;
		-- JSON does not have the concept of different numeric types, 
		-- So ExampleDecimalField, ExampleFloatField and ExampleIntegerField each become a number when serialized
		DECLARE myDecimal DECIMAL 0.1234;		
		SET OutputRoot.JSON.Data.ExampleDecimalField = myDecimal;
		DECLARE myFloat FLOAT 3.14159;
		SET OutputRoot.JSON.Data.ExampleFloatField = myFloat;
		SET OutputRoot.JSON.Data.ExampleIntegerField = 123;
```
  - Here is an example for generating the input and expected output messages from scratch for XML as part of a unit test:    
```java
		// Define the SpyObjectReference
		SpyObjectReference nodeReference = new SpyObjectReference().application("ExampleApplication").messageFlow("ExampleXML").node("Compute");

		// Initialise a NodeSpy
		NodeSpy nodeSpy = new NodeSpy(nodeReference);

		// Create an empty XML input message from scratch
		TestMessageAssembly inputMessageAssembly = new TestMessageAssembly();
		inputMessageAssembly.buildXMLMessage("<Input></Input>");
		
		// Create an output XML message from scratch and set the fields and values that are expected to be returned from the node
		TestMessageAssembly expectedMessageAssembly = new TestMessageAssembly();
		expectedMessageAssembly.buildXMLMessage("<Message></Message>");
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleBinaryField").setValue(new byte[] {0x68, 0x65, 0x6C, 0x6c, 0x6f});		
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleBooleanField").setValue("TRUE", "BOOLEAN");
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleCharacterField").setValue("hello");
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleDatetimeField").setValue("2026-11-30 16:28:27.499001", "TIMESTAMP");
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleDecimalField").setValue("0.1234", "DECIMAL");
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleFloatField").setValue(Double.valueOf(3.14159));
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleIntegerField").setValue(Long.valueOf(123));
		
		nodeSpy.evaluate(inputMessageAssembly, true, "in");
		
		try {
			TestMessageAssembly actualMessageAssembly = null;
			actualMessageAssembly = nodeSpy.propagatedMessageAssembly("out", 1);						
			// Assert that the actual message tree matches the expected message tree
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly).ignoreTimeStamps());
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}
```
  - The above example could be used to test the expected output from Compute node ESQL like this:
```
		SET OutputRoot.Properties = InputRoot.Properties;
		CREATE LASTCHILD OF OutputRoot DOMAIN('XMLNSC');		
		SET OutputRoot.XMLNSC.Message.ExampleBinaryField = X'68656C6C6F';
		SET OutputRoot.XMLNSC.Message.ExampleBooleanField = TRUE;			
		SET OutputRoot.XMLNSC.Message.ExampleCharacterField = 'hello';
		DECLARE myTimestamp TIMESTAMP '2026-11-30 16:28:27.499001';
		SET OutputRoot.XMLNSC.Message.ExampleDatetimeField = myTimestamp;
		DECLARE myDecimal DECIMAL 0.1234;		
		SET OutputRoot.XMLNSC.Message.ExampleDecimalField = myDecimal;
		DECLARE myFloat FLOAT 3.14159;
		SET OutputRoot.XMLNSC.Message.ExampleFloatField = myFloat;
		SET OutputRoot.XMLNSC.Message.ExampleIntegerField = 123;
```
  - Here is an example for generating the input and expected output messages from scratch for BLOB as part of a unit test:
```java
		// Define the SpyObjectReference
		SpyObjectReference nodeReference = new SpyObjectReference().application("ExampleApplication").messageFlow("ExampleBLOB").node("Compute");

		// Initialise a NodeSpy
		NodeSpy nodeSpy = new NodeSpy(nodeReference);
		
		// Create an input BLOB message from scratch
		TestMessageAssembly inputMessageAssembly = new TestMessageAssembly();
		inputMessageAssembly.buildBLOBMessage(new byte[] {0x68, 0x65, 0x6c, 0x6c, 0x6f}); // hello is 0x48454c4c4f in hex
		
		// Create an output BLOB message from scratch and set the output that is expected to be returned from the node
		TestMessageAssembly expectedMessageAssembly = new TestMessageAssembly();		
		expectedMessageAssembly.messagePath("Properties.MessageSet").setValue("");	
		expectedMessageAssembly.messagePath("Properties.MessageType").setValue("");
		expectedMessageAssembly.messagePath("Properties.MessageFormat").setValue("");
		expectedMessageAssembly.messagePath("Properties.Encoding").setValue("546","INTEGER");
		expectedMessageAssembly.messagePath("Properties.CodedCharSetId").setValue("1208","INTEGER");
		expectedMessageAssembly.messagePath("Properties.Transactional").setValue("FALSE", "BOOLEAN");
		expectedMessageAssembly.messagePath("Properties.Persistence").setValue("FALSE", "BOOLEAN");
		expectedMessageAssembly.messagePath("Properties.CreationTime").setValue("2026-12-04 19:00:00.000000", "GMTTIMESTAMP");
		expectedMessageAssembly.messagePath("Properties.ExpirationTime").setValue("-1", "INTEGER");
		expectedMessageAssembly.messagePath("Properties.Priority").setValue("0", "INTEGER");
		expectedMessageAssembly.messagePath("Properties.ReplyIdentifier").setValue(new byte[] { 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00 });
		expectedMessageAssembly.messagePath("Properties.ReplyProtocol").setValue("UNKNOWN");	
		expectedMessageAssembly.messagePath("Properties.Topic").setValue(new String());
		expectedMessageAssembly.messagePath("Properties.ContentType").setValue("text/plain; charset=utf-8");
		expectedMessageAssembly.messagePath("Properties.IdentitySourceType").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentitySourceToken").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentitySourcePassword").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentitySourceIssuedBy").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentityMappedType").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentityMappedToken").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentityMappedPassword").setValue("");
		expectedMessageAssembly.messagePath("Properties.IdentityMappedIssuedBy").setValue("");
		expectedMessageAssembly.messagePath("BLOB.BLOB").setValue(new byte[] {0x48, 0x45, 0x4c, 0x4c, 0x4f}); // HELLO is 0x48454c4c4f in hex
		
		nodeSpy.evaluate(inputMessageAssembly, true, "in");
		
		try {
			TestMessageAssembly actualMessageAssembly = null;
			actualMessageAssembly = nodeSpy.propagatedMessageAssembly("out", 1);						
			// Assert that the actual message tree matches the expected message tree			
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly).ignoreTimeStamps());
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}
```
  - The above example could be used to test the expected output from Compute node ESQL like this:
```
		SET OutputRoot.Properties = InputRoot.Properties;
		CREATE LASTCHILD OF OutputRoot DOMAIN('BLOB');
		SET OutputRoot.BLOB.BLOB = CAST(UPPER(CAST(InputRoot.BLOB.BLOB AS CHAR CCSID 1208)) AS BLOB CCSID 1208);
```
  - Here is an example for generating the input and expected output messages from scratch including Properties folder as part of a unit test:
```java
		// Define the SpyObjectReference
		SpyObjectReference nodeReference = new SpyObjectReference().application("ExampleApplication").messageFlow("ExamplePropertiesFolder").node("Compute");

		// Initialise a NodeSpy
		NodeSpy nodeSpy = new NodeSpy(nodeReference);
		
		// Create an input BLOB message from scratch including the Properties folder
		TestMessageAssembly inputMessageAssembly = new TestMessageAssembly();
		inputMessageAssembly.messagePath("Properties.MessageSet").setValue("");	
		inputMessageAssembly.messagePath("Properties.MessageType").setValue("");
		inputMessageAssembly.messagePath("Properties.MessageFormat").setValue("");
		inputMessageAssembly.messagePath("Properties.Encoding").setValue("546","INTEGER");
		inputMessageAssembly.messagePath("Properties.CodedCharSetId").setValue("1208","INTEGER");
		inputMessageAssembly.messagePath("Properties.Transactional").setValue("FALSE", "BOOLEAN");
		inputMessageAssembly.messagePath("Properties.Persistence").setValue("FALSE", "BOOLEAN");
		inputMessageAssembly.messagePath("Properties.CreationTime").setValue("2026-12-04 19:00:00.000000", "GMTTIMESTAMP");
		inputMessageAssembly.messagePath("Properties.ExpirationTime").setValue("-1", "INTEGER");
		inputMessageAssembly.messagePath("Properties.Priority").setValue("0", "INTEGER");
		inputMessageAssembly.messagePath("Properties.ReplyIdentifier").setValue(new byte[] { 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00 });
		inputMessageAssembly.messagePath("Properties.ReplyProtocol").setValue("UNKNOWN");	
		inputMessageAssembly.messagePath("Properties.Topic").setValue(new String());
		inputMessageAssembly.messagePath("Properties.ContentType").setValue("text/plain; charset=utf-8");
		inputMessageAssembly.messagePath("Properties.IdentitySourceType").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentitySourceToken").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentitySourcePassword").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentitySourceIssuedBy").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentityMappedType").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentityMappedToken").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentityMappedPassword").setValue("");
		inputMessageAssembly.messagePath("Properties.IdentityMappedIssuedBy").setValue("");
		inputMessageAssembly.messagePath("BLOB.BLOB").setValue(new byte[] {0x48, 0x45, 0x4c, 0x4c, 0x4f}); // hello is 0x48454c4c4f in hex
		
		// Create the expected output message field-by-field by copying values from the inputMessageAssembly
		TestMessageAssembly expectedMessageAssembly = new TestMessageAssembly();							
		expectedMessageAssembly.messagePath("Properties.MessageSet").setValue(inputMessageAssembly.messagePath("Properties.MessageSet").getStringValue());
		expectedMessageAssembly.messagePath("Properties.MessageType").setValue(inputMessageAssembly.messagePath("Properties.MessageType").getStringValue());
		expectedMessageAssembly.messagePath("Properties.MessageFormat").setValue(inputMessageAssembly.messagePath("Properties.MessageFormat").getStringValue());
		expectedMessageAssembly.messagePath("Properties.Encoding").setValue(inputMessageAssembly.messagePath("Properties.Encoding").getLongValue());
		expectedMessageAssembly.messagePath("Properties.CodedCharSetId").setValue(inputMessageAssembly.messagePath("Properties.CodedCharSetId").getLongValue());
		expectedMessageAssembly.messagePath("Properties.Transactional").setValue(inputMessageAssembly.messagePath("Properties.Transactional").getValueAsString(),"BOOLEAN");
		expectedMessageAssembly.messagePath("Properties.Persistence").setValue(inputMessageAssembly.messagePath("Properties.Persistence").getValueAsString(),"BOOLEAN");
		expectedMessageAssembly.messagePath("Properties.CreationTime").setValue(inputMessageAssembly.messagePath("Properties.CreationTime").getValueAsString(),"GMTTIMESTAMP");
		expectedMessageAssembly.messagePath("Properties.ExpirationTime").setValue(inputMessageAssembly.messagePath("Properties.ExpirationTime").getLongValue());
		expectedMessageAssembly.messagePath("Properties.Priority").setValue(inputMessageAssembly.messagePath("Properties.Priority").getLongValue());
		expectedMessageAssembly.messagePath("Properties.ReplyIdentifier").setValue(inputMessageAssembly.messagePath("Properties.ReplyIdentifier").getByteArrayValue());
		expectedMessageAssembly.messagePath("Properties.ReplyProtocol").setValue(inputMessageAssembly.messagePath("Properties.ReplyProtocol").getStringValue());;		
		expectedMessageAssembly.messagePath("Properties.Topic").setValue(inputMessageAssembly.messagePath("Properties.Topic").getValueAsString(),"CHARACTER");
		expectedMessageAssembly.messagePath("Properties.ContentType").setValue(inputMessageAssembly.messagePath("Properties.ContentType").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentitySourceType").setValue(inputMessageAssembly.messagePath("Properties.IdentitySourceType").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentitySourceToken").setValue(inputMessageAssembly.messagePath("Properties.IdentitySourceToken").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentitySourcePassword").setValue(inputMessageAssembly.messagePath("Properties.IdentitySourcePassword").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentitySourceIssuedBy").setValue(inputMessageAssembly.messagePath("Properties.IdentitySourceIssuedBy").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentityMappedType").setValue(inputMessageAssembly.messagePath("Properties.IdentityMappedType").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentityMappedToken").setValue(inputMessageAssembly.messagePath("Properties.IdentityMappedToken").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentityMappedPassword").setValue(inputMessageAssembly.messagePath("Properties.IdentityMappedPassword").getStringValue());
		expectedMessageAssembly.messagePath("Properties.IdentityMappedIssuedBy").setValue(inputMessageAssembly.messagePath("Properties.IdentityMappedIssuedBy").getStringValue());
		expectedMessageAssembly.messagePath("BLOB.BLOB").setValue(inputMessageAssembly.messagePath("BLOB.BLOB").getByteArrayValue());
						
		nodeSpy.evaluate(inputMessageAssembly, true, "in");
		
		try {
			TestMessageAssembly actualMessageAssembly = null;
			actualMessageAssembly = nodeSpy.propagatedMessageAssembly("out", 1);						
			// Assert that the actual message tree matches the expected message tree
			// This example does not need the ignoreTimeStamps() method because timestamps have been copied from the input!
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly));
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}
```
  - The above example could be used to test the expected output from Compute node ESQL like this:
```
		SET OutputRoot.Properties = InputRoot.Properties;
		SET OutputRoot.BLOB.BLOB = InputRoot.BLOB.BLOB;
```

## ACE Test Case Rules

1. Never delete, disable or weaken an existing test to make a build pass.
2. Never independently change an expected value unless the requirement or mapping changed. Say which line changed in your summary. Only change expected values if explicitly directed to do so by the user.
3. If the definition of a message flow and its test disagree, do not adjust the test. Report a flow defect.
4. You should not include credentials, host names or environment-specific values in ACE Test Cases.
5. Do not create unit tests for input message flow nodes (which have names like `ComIbm*Input` where the `*` should be interpreted as a wildcard) unless the user explicitly asks for this to be done. In order to meaningfully test the behaviour of an input node, you must send data in to the input node across an external protocol (for example HTTP to drive an HTTP Input node or a file input to drive the File Input) and this is much harder to achieve using the unit testing framework in isolation without writing test injection helpers that would make the testing more brittle and environment sensitive than would be expected from a unit testing framework. If a user explicitly asks for a unit test for an input message flow node then you should note that the evaluate method cannot be called on an input node. Instead you could send input data across a transport and then use the setStopAtOutputTerminal method to stop output propagations from the input node being passed downstream. Also note that typically when using the IntegrationServer.exe process to execute unit tests the parameter `--start-msgflows false` would typically be set. If you are wanting to test an input node explicitly you would need to use `--start-msgflows true` (or omit the parameter which would default its value to true.
6. Do not create Unit Tests for a Label node. You can create Component Tests (using the ACE Unit Test framework) which test Label nodes (the test of the Label node would be triggered due to a prior node in the message flow being triggered, causing a propagation out of the Label node to be generated).
7. A test should assert on message content or terminal behaviour. A call-count-only test is not sufficient.

## How to execute an ACE Test Case

- ACE Test Cases can be executed on computers on which you have installed IBM App Connect Enterprise
- Test Case execution requires the IntegrationServer.exe command but before doing so, the ibmint command should be used to prepare the relevant resources in a work directory for the ACE runtime ACE integration server process. Runtime components and commands that administer ACE runtime components must be run from a command environment. You must initialize this environment by running the mqsiprofile command. Further instructions on setting up an ACE command environment are available here: https://www.ibm.com/docs/en/app-connect/13.0.x?topic=tasks-setting-up-command-environment
- If there are multiple installations of IBM App Connect Enterprise on the same computer, make sure that you are running the command environment from the build of the IBM App Connect Enterprise installation that you want to administer and test.
- On Linux systems, locate and run the mqsiprofile.sh script in the server/bin sub-directory of the ACE installation
- On Windows systems, locate and run the mqsiprofile.cmd script in the server/bin sub-directory of the ACE installation
- For example the location within the default install location on Windows is `C:\Program Files\IBM\ACE\13.0.M.F\server\bin` where M represents the ACE Modification release number and F represents the ACE Fixpack release number such as `13.0.9.1` In general pick the latest available release, and therefore the directory which first of all has the highest available number M, and from within that choice, the highest available number F. So for example 13.0.9.1 would be picked in preference to 13.0.8.2
- For example the location within the default install location on Linux is `/opt/IBM/ace-13.0.M.F/server/bin` where M represents the ACE Modification release number and F represents the ACE Fixpack release number such as `13.0.9.1` In general pick the latest available release, and therefore the directory which first of all has the highest available number M, and from within that choice, the highest available number F. So for example 13.0.9.1 would be picked in preference to 13.0.8.2
- For example the location within the default install location on MacOS is `/Applications/IBM App Connect Enterprise 13.0.M.F/server/bin` where M represents the ACE Modification release number and F represents the ACE Fixpack release number such as `13.0.9.1` In general pick the latest available release, and therefore the directory which first of all has the highest available number M, and from within that choice, the highest available number F. So for example 13.0.9.1 would be picked in preference to 13.0.8.2
- Once you have a command environment available, execute commands like the following examples to deploy and test (:
```
ibmint deploy --input-path <Toolkit workspace dir containing project source> --project ExampleApplication --project ExampleApplication_Test --output-work-directory <Chosen runtime test working directory>
integrationserver --work-dir <Chosen runtime test working directory> --test-project ExampleApplication_Test --start-msgflows false
```
