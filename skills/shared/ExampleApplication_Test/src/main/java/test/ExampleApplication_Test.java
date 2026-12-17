package test;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.ibm.integration.test.v1.NodeSpy;
import com.ibm.integration.test.v1.SpyObjectReference;
import com.ibm.integration.test.v1.TestMessageAssembly;
import com.ibm.integration.test.v1.TestSetup;
import com.ibm.integration.test.v1.exception.TestException;

import static com.ibm.integration.test.v1.Matchers.*;
import static org.hamcrest.MatcherAssert.assertThat;

import java.io.InputStream;

public class ExampleApplication_Test {

	@AfterEach
	public void cleanupTest() throws TestException {
		// Ensure any mocks created by a test are cleared after the test runs 
		TestSetup.restoreAllMocks();
	}

	
	@Test
	public void ExampleApplication_TestCase_001() throws TestException {	
	
		// Create the input message from a recorded message assembly file with the name inputRecordedMessageAssemblyFile.mxml
		TestMessageAssembly inputMessageAssembly = new TestMessageAssembly();
		try {
			String inputRecordedMessageAssemblyFilePath = "/inputRecordedMessageAssemblyFile.mxml";
			InputStream inputMessageStream = Thread.currentThread().getContextClassLoader().getResourceAsStream(inputRecordedMessageAssemblyFilePath);
			if (inputMessageStream == null) {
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

		// Define the SpyObjectReference
		SpyObjectReference nodeReference = new SpyObjectReference().application("ExampleApplication").messageFlow("Example").node("Compute");

		// Initialise a NodeSpy
		NodeSpy nodeSpy = new NodeSpy(nodeReference);
				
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
}	
	
	@Test
	public void ExampleApplication_TestCase_002() throws TestException {

		// Shows test of JSON input and JSON output built from scratch
		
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
		expectedMessageAssembly.messagePath("JSON.Data.ExampleBinaryField").setValue(new byte[] {0x68, 0x65, 0x6c, 0x6c, 0x6f});
		expectedMessageAssembly.messagePath("JSON.Data.ExampleBooleanField").setValue("TRUE", "BOOLEAN");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleCharacterField").setValue("hello");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleDatetimeField").setValue("2026-11-30 16:28:27.499001", "TIMESTAMP");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleDecimalField").setValue("0.1234", "DECIMAL");
		expectedMessageAssembly.messagePath("JSON.Data.ExampleFloatField").setValue(Double.valueOf(3.14159));
		expectedMessageAssembly.messagePath("JSON.Data.ExampleIntegerField").setValue(Long.valueOf(123));
		
		nodeSpy.evaluate(inputMessageAssembly, true, "in");
		
		try {
			TestMessageAssembly actualMessageAssembly = null;
			actualMessageAssembly = nodeSpy.propagatedMessageAssembly("out", 1);						
			// Assert that the actual message tree matches the expected message tree
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly));
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}		

	}

	@Test
	public void ExampleApplication_TestCase_003() throws TestException {
		
		// Shows test of XML input and XML output built from scratch
				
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
		expectedMessageAssembly.messagePath("XMLNSC.Message.ExampleBinaryField").setValue(new byte[] {0x68, 0x65, 0x6c, 0x6c, 0x6f});		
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
			assertThat(actualMessageAssembly, equalsMessage(expectedMessageAssembly));
		} catch (Exception ex) {
			throw new TestException("Failed to compare with expected message", ex);
		}

	}

	@Test
	public void ExampleApplication_TestCase_004() throws TestException {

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
	}

	@Test
	public void ExampleApplication_TestCase_005() throws TestException {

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
				
	}

}
