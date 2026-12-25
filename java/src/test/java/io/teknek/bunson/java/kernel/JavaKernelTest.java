/*
 *  Copyright 2017 TWO SIGMA OPEN SOURCE, LLC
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
package io.teknek.bunson.java.kernel;

import io.teknek.bunson.BunsonCommRepositoryMock;
import io.teknek.bunson.BunsonServerMock;
import io.teknek.bunson.KernelExecutionTest;
import io.teknek.bunson.KernelTest;
import io.teknek.bunson.RuntimetoolsMock;
import io.teknek.bunson.evaluator.BxInspectMock;
import io.teknek.bunson.evaluator.ClasspathScannerMock;
import io.teknek.bunson.evaluator.EvaluatorTest;
import io.teknek.bunson.java.evaluator.EvaluationObjectFactoryMock;
import io.teknek.bunson.java.evaluator.JavaEvaluator;
import io.teknek.bunson.java.evaluator.MagicCommandConfigurationMock;
import io.teknek.bunson.kernel.BxKernelRunner;
import io.teknek.bunson.kernel.CloseKernelAction;
import io.teknek.bunson.kernel.Configuration;
import io.teknek.bunson.kernel.CustomMagicCommandsEmptyImpl;
import io.teknek.bunson.kernel.Kernel;
import io.teknek.bunson.kernel.KernelSocketsFactory;
import io.teknek.bunson.kernel.msg.MessageCreator;

import static io.teknek.bunson.evaluator.EvaluatorTest.KERNEL_PARAMETERS;
import static io.teknek.bunson.evaluator.EvaluatorTest.getCacheFolderFactory;
import static io.teknek.bunson.evaluator.EvaluatorTest.getTestTempFolderFactory;
import static io.teknek.bunson.evaluator.TestBunsonCellExecutor.cellExecutor;

public class JavaKernelTest extends KernelExecutionTest {

  public JavaKernelTest() {
    super(new BxKernelRunner(), MessageCreator.get(), new EvaluationObjectFactoryMock());
  }

  @Override
  protected Kernel createKernel(String sessionId, KernelSocketsFactory kernelSocketsFactory, CloseKernelAction closeKernelAction) {
    MagicCommandConfigurationMock magicCommandConfiguration = new MagicCommandConfigurationMock();
    JavaEvaluator evaluator = new JavaEvaluator(sessionId,
            sessionId,
            cellExecutor(),
            getTestTempFolderFactory(),
            KERNEL_PARAMETERS,
            new EvaluatorTest.BeakexClientTestImpl(),
            magicCommandConfiguration.patterns(),
            new ClasspathScannerMock(),
            new BxInspectMock()
    );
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

  @Override
  protected String codeFor16Divide2() {
    return "16/2";
  }


  @Override
  protected String codeForVerifyingAddedDemoJar() {
    return "import com.example.Demo;\n" +
            "new Demo().getObjectTest();";
  }

  @Override
  protected String getObjectTestMethodFromAddedDemoJar() {
    return "new Demo().getObjectTest();";
  }

  @Override
  protected String unimportErrorMessage() {
    return "cannot find symbol";
  }
}
