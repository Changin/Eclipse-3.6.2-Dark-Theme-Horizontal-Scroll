Minimal java.lang stand-ins for the Java test project of scripts\run-editor-test.ps1 -JavaProject.
JDT 3.6 cannot read the class library of Java 21, so without these java.lang.Object does not
resolve, the editor gets no bindings and shows no semantic highlighting (fields, static method
calls, deprecated members). The script compiles them with tools\ecj (Java 5 class files) into
jre-stub.jar in the test project. Test use only; never shipped.
