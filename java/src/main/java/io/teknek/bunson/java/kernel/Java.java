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
package io.teknek.bunson.java.kernel;

import io.teknek.bunson.BunsonCommRepository;
import io.teknek.bunson.CommRepository;
import io.teknek.bunson.NamespaceClient;
import io.teknek.bunson.evaluator.BxInspect;
import io.teknek.bunson.evaluator.ClasspathScannerImpl;
import io.teknek.bunson.evaluator.Evaluator;
import io.teknek.bunson.handler.KernelHandler;
import io.teknek.bunson.java.comm.JavaCommOpenHandler;
import io.teknek.bunson.java.evaluator.JavaEvaluator;
import io.teknek.bunson.java.handler.JavaKernelInfoHandler;
import io.teknek.bunson.kernel.BunsonJsonConfig;
import io.teknek.bunson.kernel.BxKernelRunner;
import io.teknek.bunson.kernel.Configuration;
import io.teknek.bunson.kernel.CustomMagicCommandsEmptyImpl;
import io.teknek.bunson.kernel.EvaluatorParameters;
import io.teknek.bunson.kernel.Kernel;
import io.teknek.bunson.kernel.KernelConfigurationFile;
import io.teknek.bunson.kernel.KernelSocketsFactoryImpl;
import io.teknek.bunson.kernel.handler.CommOpenHandler;
import io.teknek.bunson.kernel.magic.autocomplete.MagicCommandAutocompletePatternsImpl;
import io.teknek.bunson.kernel.magic.command.FileServiceImpl;
import io.teknek.bunson.kernel.magic.command.MagicCommandConfiguration;
import io.teknek.bunson.kernel.magic.command.MagicCommandConfigurationImpl;
import io.teknek.bunson.kernel.magic.command.MavenJarResolverServiceImpl;
import io.teknek.bunson.kernel.restserver.impl.GetUrlArgHandler;
import io.teknek.bunson.message.Message;

import java.util.HashMap;

import static io.teknek.bunson.DefaultJVMVariables.IMPORTS;
import static io.teknek.bunson.kernel.Utils.uuid;


public class Java extends Kernel {

  public Java(final String sessionId, final Evaluator evaluator, Configuration configuration) {
    super(sessionId, evaluator, configuration);
  }

  @Override
  public CommOpenHandler getCommOpenHandler(Kernel kernel) {
    return new JavaCommOpenHandler(kernel);
  }

  @Override
  public KernelHandler<Message> getKernelInfoHandler(Kernel kernel) {
    return new JavaKernelInfoHandler(kernel);
  }

  public static void main(final String[] args) {
    new BxKernelRunner().run(() -> {
      String id = uuid();
      CommRepository commRepository = new BunsonCommRepository();
      KernelConfigurationFile configurationFile = new KernelConfigurationFile(args);
      KernelSocketsFactoryImpl kernelSocketsFactory = new KernelSocketsFactoryImpl(
              configurationFile);
      NamespaceClient bunsonClient = NamespaceClient.create(id, configurationFile, commRepository);
      MagicCommandConfiguration magicConfiguration = new MagicCommandConfigurationImpl(new FileServiceImpl(), new MavenJarResolverServiceImpl(), new MagicCommandAutocompletePatternsImpl());
      JavaEvaluator e = new JavaEvaluator(id,
              id,
              getKernelParameters(),
              bunsonClient,
              magicConfiguration.patterns(),
              new ClasspathScannerImpl(),
              new BxInspect(BxInspect.getInspectFile()));
      return new Java(id,
              e,
              new Configuration(
                      kernelSocketsFactory,
                      new CustomMagicCommandsEmptyImpl(),
                      commRepository,
                      new JavaBunsonServer(new GetUrlArgHandler(bunsonClient)),
                      magicConfiguration,
                      new BunsonJsonConfig()));
    });
  }

  public static EvaluatorParameters getKernelParameters() {
    HashMap<String, Object> kernelParameters = new HashMap<>();
    kernelParameters.put(IMPORTS, new JavaDefaultVariables().getImports());
    return new EvaluatorParameters(kernelParameters);
  }
}
