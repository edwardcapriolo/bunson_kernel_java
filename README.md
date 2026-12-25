<!--
    Copyright 2020 TWO SIGMA OPEN SOURCE, LLC

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

           http://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.
-->

<img width="900" alt="banner" src="https://user-images.githubusercontent.com/963093/34594978-31d70312-f1a2-11e7-861c-705a9e932c3c.png">

# Bunson: JVM kernel for Jupyter - Java

Bunson is a collection of JVM kernels and interactive widgets for
plotting, tables, autotranslation, and other extensions to Jupyter
Notebook.

This repository contains the Bunson kernel for Java.

See the [Bunson project page](https://openj.ai/bunson.html) for more information.


### Build and Install (linux and mac)

```
./gradlew build
```

### Browser Acceptance Test

Install the kernel into a Python environment, then run the headless Chromium
test:

```bash
python3 -m venv .venv
source .venv/bin/activate
python -m pip install --upgrade pip setuptools
python -m pip install jupyterlab jupyter-console
python -m pip install --no-deps --no-build-isolation -e java-dist
bunson_kernel_java install
DISPLAY=:99 ./gradlew :java:serenityTest
```

The test starts JupyterLab, opens a Java notebook, enters `6 * 7`, executes the
cell, and checks that the visible result is `42`.

### Kernel Install (linux and mac)

```
cd ./java-dist
pip install -e .
bunson_kernel_java install
cd ..
```
