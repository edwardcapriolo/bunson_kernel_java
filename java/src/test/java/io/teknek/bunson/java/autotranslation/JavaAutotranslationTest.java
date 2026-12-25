/*
 *  Copyright 2020 TWO SIGMA OPEN SOURCE, LLC
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package io.teknek.bunson.java.autotranslation;

import io.teknek.bunson.AutotranslationServiceTestMock;
import io.teknek.bunson.BunsonCommRepositoryMock;
import io.teknek.bunson.BunsonServerMock;
import io.teknek.bunson.DefaultBunsonJsonSerializer;
import io.teknek.bunson.KernelSetUpFixtureTest;
import io.teknek.bunson.KernelTest;
import io.teknek.bunson.NamespaceClient;
import io.teknek.bunson.RuntimetoolsMock;
import io.teknek.bunson.evaluator.BxInspectMock;
import io.teknek.bunson.evaluator.ClasspathScannerMock;
import io.teknek.bunson.java.evaluator.JavaEvaluator;
import io.teknek.bunson.java.evaluator.MagicCommandConfigurationMock;
import io.teknek.bunson.java.kernel.Java;
import io.teknek.bunson.java.kernel.JavaDefaultVariables;
import io.teknek.bunson.kernel.BxKernelRunner;
import io.teknek.bunson.kernel.CloseKernelAction;
import io.teknek.bunson.kernel.Configuration;
import io.teknek.bunson.kernel.CustomMagicCommandsEmptyImpl;
import io.teknek.bunson.kernel.EvaluatorParameters;
import io.teknek.bunson.kernel.Kernel;
import io.teknek.bunson.kernel.KernelSocketsFactory;
import io.teknek.bunson.kernel.comm.Comm;
import io.teknek.bunson.message.Message;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static io.teknek.bunson.DefaultJVMVariables.IMPORTS;
import static io.teknek.bunson.MessageFactoryTest.getExecuteRequestMessage;
import static io.teknek.bunson.evaluator.EvaluatorResultTestWatcher.waitForIdleMessage;
import static io.teknek.bunson.evaluator.EvaluatorResultTestWatcher.waitForResult;
import static io.teknek.bunson.evaluator.EvaluatorTest.getCacheFolderFactory;
import static io.teknek.bunson.evaluator.EvaluatorTest.getTestTempFolderFactory;
import static io.teknek.bunson.evaluator.TestBunsonCellExecutor.cellExecutor;
import static org.assertj.core.api.Assertions.assertThat;

public class JavaAutotranslationTest extends KernelSetUpFixtureTest {

  private AutotranslationServiceTestMock autotranslationService;

  public JavaAutotranslationTest() {
    super(new BxKernelRunner());
  }

  @Override
  protected Kernel createKernel(String sessionId, KernelSocketsFactory kernelSocketsFactory, CloseKernelAction closeKernelAction) {
    autotranslationService = new AutotranslationServiceTestMock();
    NamespaceClient nc = new NamespaceClient(autotranslationService, new DefaultBunsonJsonSerializer(), new BunsonCommRepositoryMock());
    MagicCommandConfigurationMock magicCommandConfiguration = new MagicCommandConfigurationMock();
    JavaEvaluator evaluator = new JavaEvaluator(
            sessionId,
            sessionId,
            cellExecutor(),
            getTestTempFolderFactory(),
            getKernelParameters(),
            nc,
            magicCommandConfiguration.patterns(),
            new ClasspathScannerMock(),
            new BxInspectMock());
    return new Java(sessionId,
            evaluator,
            new Configuration(
                    kernelSocketsFactory,
                    closeKernelAction,
                    getCacheFolderFactory(),
                    new CustomMagicCommandsEmptyImpl(),
                    new BunsonCommRepositoryMock(),
                    BunsonServerMock.create(),
                    magicCommandConfiguration,
                    new KernelTest.BunsonJsonMock(),
                    new RuntimetoolsMock()));
  }

  private EvaluatorParameters getKernelParameters() {
    HashMap<String, Object> kernelParameters = new HashMap<>();
    kernelParameters.put(IMPORTS, new JavaDefaultVariables().getImports());
    return new EvaluatorParameters(kernelParameters);
  }

  @Test
  public void transformFromJsonToJavaObject() throws Exception {
    //given
    autotranslationService.update("foo", "\"Hello Java 11\"");
    String set = "bunson.set(\"foo\",\"Hello Java 11\");";
    Message messageset = getExecuteRequestMessage(set);
    kernelSocketsService.handleMsg(messageset);
    kernelSocketsService.clear();
    //when
    String get = "bunson.get(\"foo\");";
    Message messageget = getExecuteRequestMessage(get);
    kernelSocketsService.handleMsg(messageget);
    //then
    Optional<Message> idleMessage = waitForIdleMessage(kernelSocketsService.getKernelSockets());
    assertThat(idleMessage).isPresent();
    Optional<Message> result = waitForResult(kernelSocketsService.getKernelSockets());
    verifyJavaObject(result.get());
  }

  private void verifyJavaObject(Message message) {
    Map actual = ((Map) message.getContent().get(Comm.DATA));
    String value = (String) actual.get("text/plain");
    assertThat(value).isNotEmpty();
    assertThat(value).contains("Hello Java 11");
  }

}
