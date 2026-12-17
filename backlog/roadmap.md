# Roadmap

*Generalised restructure of the skill*
 * Restructure of ace-bob skill: [https://github.com/ot4i/ace-bob/pull/1]
 * Complete restructuring clean-up: [https://github.com/ot4i/ace-bob/pull/8]

*Add required updates to make the basics for all Discovery Connectors work*
 * Add Udita DocuSign contribution to fit restructuring: [https://github.com/ot4i/ace-bob/pull/3]
 * Add Amazon discovery connectors: [https://github.com/ot4i/ace-bob/pull/4]
 * Add discovery connectors from anaplan to cmis: [https://github.com/ot4i/ace-bob/pull/5]
 * Add discovery connectors from confluence to front: [https://github.com/ot4i/ace-bob/pull/6]
 * Add discovery connectors gmail and google connectors: [https://github.com/ot4i/ace-bob/pull/7]
 * Add discovery connectors from greenhouse to ibmzosconnect: [https://github.com/ot4i/ace-bob/pull/10]
 * Add discovery connectors from infobip to marketo:  [https://github.com/ot4i/ace-bob/pull/13]
 * Add Microsoft discovery connectors:  [https://github.com/ot4i/ace-bob/pull/14]
 * Add discovery connectors from milvus to salesforce:  [https://github.com/ot4i/ace-bob/pull/17]
 * Add discovery connectors from salesloft to twilio:  [https://github.com/ot4i/ace-bob/pull/15]
 * Add discovery connectors from UKG to zohorecruit:  [https://github.com/ot4i/ace-bob/pull/16]

*Add improvements around the structure of the message flow file*
 * Add direct guidance about subflow nodes and their correct xmi:type including library qualified references:  [https://github.com/ot4i/ace-bob/pull/18]
 * Add direct guidance about the composition element wrapper:  [https://github.com/ot4i/ace-bob/pull/20]
 * Add direct guidance about node terminal naming (issue around capitalisation of in and out terminals?): BLOCKED until I find examples that do not work
 * Add direct guidance about eflow namespace URI:  [https://github.com/ot4i/ace-bob/pull/20]
 * Add direct guidance about eSuperTypes URI:  [https://github.com/ot4i/ace-bob/pull/20]
 * Add direct guidance about platform specific paths for Windows / xLinux / MacOS: DECIDED NOT NEEDED (after analysis of attached PIs from Windows,Linux and MacOS
 * Embed an example .msgflow to avoid recurrent behaviour of seeking ping_mq.msgflow: [https://github.com/ot4i/ace-bob/pull/9]
 * Add direct guidance about nodeLayoutStyle of RECTANGLE:  [https://github.com/ot4i/ace-bob/pull/20]
 * Add direct guidance about unknown message flow node properties:  [https://github.com/ot4i/ace-bob/pull/24]
 * Add validation of AI generated .msgflow files: [https://github.com/ot4i/ace-flowpilot/pull/21]
 * Add guidance for meaningful .msgflow comparisons (which attributes to highlight and which to ignore): [https://github.com/ot4i/ace-flowpilot/pull/32]
 * Add direct guidance for REST node families
 * Add direct guidance for SOAP node families
 * Add direct guidance for TCPIP node families

*Add specifics to create well-structured REST APIs*
 * Add examples and rules for Swagger and OpenAPI and operation to subflow mapping: [https://github.com/ot4i/ace-bob/pull/9]

*Add specifics to support shared library and static library projects* 
 * Add rules for metadata needed for libraries including library.descriptor and .project:  [https://github.com/ot4i/ace-bob/pull/11]
 * Add rules for linking one project to another through project references: [https://github.com/ot4i/ace-bob/pull/19]

*Add improvements for ESQL handling*
 * Add rules for BROKER SCHEMA to match with subdirectory locations of ESQL files: [https://github.com/ot4i/ace-bob/pull/12]
 * Add rules for Compute and Filter module properties: [https://github.com/ot4i/ace-flowpilot/pull/3]
 * Add rules about usage of templates for CopyMessageHeaders() and CopyEntireMessage(): [https://github.com/ot4i/ace-flowpilot/pull/26]
 * Provide guidance on when to use SHARED and EXTERNAL variables: [https://github.com/ot4i/ace-flowpilot/pull/22] and [https://github.com/ot4i/ace-flowpilot/pull/23]
 * Provide guidance on using COALESCE() function when reading potential nulls: [https://github.com/ot4i/ace-flowpilot/pull/18]
 * Provide guidance on using PROPAGATE and RETURN FALSE/TRUE depending on desire to suppress default propagation: [https://github.com/ot4i/ace-flowpilot/pull/25]
 * Provide guidance on standard practice for using Environment.Variables: [https://github.com/ot4i/ace-flowpilot/pull/24]
 * Provide guidance for message flow naming conventions: [https://github.com/ot4i/ace-flowpilot/pull/27]
 * Provide guidance to avoid unconnected nodes (incorporating allowance for Input nodes and Label nodes): [https://github.com/ot4i/ace-flowpilot/pull/21]
 * Add validation of AI generated ESQL code into the Flow Pilot skill: [https://github.com/ot4i/ace-flowpilot/pull/28]

*Add improvements for Map handling*
 * Add dedicated shared guidance for Maps and `.map` file generation.

*Add improvements for Unit Testing*
 * Add capability to create Test Projects (compliant for use with the ACE Unit Testing framework): [https://github.com/ot4i/ace-flowpilot/pull/11]
 * Add capability to create ACE Unit Tests inside Test Projects: [https://github.com/ot4i/ace-flowpilot/pull/12]
 * Add capability to provide deeper examples for XML, JSON and BLOB payloads and the Properties Folder structure: [https://github.com/ot4i/ace-flowpilot/pull/34]
 * Add capability to execute Test Projects: [https://github.com/ot4i/ace-flowpilot/pull/34]