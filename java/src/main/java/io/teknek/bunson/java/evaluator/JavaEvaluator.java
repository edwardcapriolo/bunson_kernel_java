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
package io.teknek.bunson.java.evaluator;

import io.teknek.bunson.BunsonClient;
import io.teknek.bunson.TryResult;
import io.teknek.bunson.autocomplete.AutocompleteResult;
import io.teknek.bunson.autocomplete.MagicCommandAutocompletePatterns;
import io.teknek.bunson.evaluator.BaseEvaluator;
import io.teknek.bunson.evaluator.ClasspathScanner;
import io.teknek.bunson.evaluator.JobDescriptor;
import io.teknek.bunson.evaluator.TempFolderFactory;
import io.teknek.bunson.evaluator.TempFolderFactoryImpl;
import io.teknek.bunson.inspect.Inspect;
import io.teknek.bunson.java.JavaBunsonUrlClassLoader;
import io.teknek.bunson.java.autocomplete.JavaAutocomplete;
import io.teknek.bunson.jvm.object.EvaluationObject;
import io.teknek.bunson.jvm.threads.BunsonCellExecutor;
import io.teknek.bunson.jvm.threads.CellExecutor;
import io.teknek.bunson.kernel.EvaluatorParameters;
import io.teknek.bunson.kernel.ExecutionOptions;
import io.teknek.bunson.kernel.ImportPath;
import io.teknek.bunson.kernel.PathToJar;
import jdk.jshell.JShell;
import jdk.jshell.SourceCodeAnalysis;
import jdk.jshell.execution.LoaderDelegate;

import java.net.URLClassLoader;
import java.util.concurrent.Executors;

import static io.teknek.bunson.BunsonClientManager.BUNSON_X_CLIENT_MANAGER;

public class JavaEvaluator extends BaseEvaluator {


  private JavaAutocomplete jac;
  private URLClassLoader loader = null;
  private JShell jshell;
  private SourceCodeAnalysis sourceCodeAnalysis;
  private BunsonLocalExecutionControl executionControl;

  public JavaEvaluator(String id,
                       String sId,
                       EvaluatorParameters evaluatorParameters,
                       BunsonClient bunsonClient,
                       MagicCommandAutocompletePatterns autocompletePatterns,
                       ClasspathScanner classpathScanner,
                       Inspect inspect) {
    this(id,
            sId,
            new BunsonCellExecutor("java`"),
            new TempFolderFactoryImpl(),
            evaluatorParameters,
             bunsonClient,
            autocompletePatterns,
            classpathScanner,
            inspect);
  }

  public JavaEvaluator(String id,
                       String sId,
                       CellExecutor cellExecutor,
                       TempFolderFactory tempFolderFactory,
                       EvaluatorParameters evaluatorParameters,
                       BunsonClient bunsonClient,
                       MagicCommandAutocompletePatterns autocompletePatterns,
                       ClasspathScanner classpathScanner,
                       Inspect inspect) {
    super(id,
            sId,
            cellExecutor,
            tempFolderFactory,
            evaluatorParameters,
             bunsonClient,
            autocompletePatterns,
            classpathScanner,
            inspect);
    JavaBunsonUrlClassLoader javaClassLoader= newClassLoader();
    jac = createJavaAutocomplete();
    this.jshell = newJShell(javaClassLoader);
    this.sourceCodeAnalysis = this.jshell.sourceCodeAnalysis();
  }

  public JShell getJshell() {
    return this.jshell;
  }

  public BunsonLocalExecutionControl getExecutionControl() {
    return executionControl;
  }

  @Override
  public ClassLoader getClassLoaderForImport() {
    return getJavaClassLoader().getJavaURLClassLoader();
  }

  @Override
  protected void doResetEnvironment() {
    JavaBunsonUrlClassLoader javaClassLoader = newClassLoader();
    this.jshell = newJShell(javaClassLoader);
    this.sourceCodeAnalysis = this.jshell.sourceCodeAnalysis();
    jac = createJavaAutocomplete();
    executorService.shutdown();
    executorService = Executors.newSingleThreadExecutor();
  }

  @Override
  protected void addJarToClassLoader(PathToJar pathToJar) {
    this.jshell.addToClasspath(pathToJar.getPath());
    getJavaClassLoader().addJar(pathToJar);
  }

  @Override
  protected void addImportToClassLoader(ImportPath anImport) {
    addImportToClassLoader(anImport.asString(), this.jshell);
  }

  private void addImportToClassLoader(String anImport, JShell jShell) {
    jShell.eval("import " + anImport + ";");
  }

  @Override
  public void exit() {
    super.exit();
    killAllThreads();
    executorService.shutdown();
    executorService = Executors.newSingleThreadExecutor();
  }

  @Override
  public ClassLoader getClassLoader() {
    return loader;
  }

  @Override
  public TryResult evaluate(EvaluationObject seo, String code, ExecutionOptions executionOptions) {
    return evaluate(seo, new JavaWorkerThread(this, new JobDescriptor(code, seo, executionOptions)));
  }

  @Override
  public AutocompleteResult autocomplete(String code, int caretPosition) {
    return jac.find(code, caretPosition, this.sourceCodeAnalysis);
  }

  private JavaAutocomplete createJavaAutocomplete() {
    return new JavaAutocomplete();
  }

  private JavaBunsonUrlClassLoader newClassLoader() {
    JavaBunsonUrlClassLoader loader = new JavaBunsonUrlClassLoader(ClassLoader.getSystemClassLoader(), new PathToJar(outDir));
    loader.addInitPathToJars(getClasspath().getPaths());
    return loader;
  }

  public JavaBunsonUrlClassLoader getJavaClassLoader() {
    return (JavaBunsonUrlClassLoader)loader.getParent();
  }

  private JShell newJShell(JavaBunsonUrlClassLoader loader) {
    BxLoaderDelegate loaderDelegate = new BxLoaderDelegate(loader);
    this.loader = loaderDelegate.getLoader();
    this.executionControl = new BunsonLocalExecutionControl(loaderDelegate);
    JShell shell = JShell.builder()
            .executionEngine(new BunsonLocalExecutionControlProvider(executionControl), null)
            .compilerOptions()
            .build();
    for (ImportPath ip : getImports().getImportPaths()) {
      addImportToClassLoader(ip.asString(), shell);
    }
    shell = configureBunsonObject(shell);
    return shell;
  }

  private JShell configureBunsonObject(JShell jShell) {
    var bunsonObject = "var bunson = " + BUNSON_X_CLIENT_MANAGER + ";";
    jShell.eval(bunsonObject);
    return jShell;
  }

}
