#!/bin/sh
#
# Copyright (c) 2010-2026 Osman Shoukry
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
# or implied.
#
# See the License for the specific language governing permissions and
# limitations under the License.

function switch_jdk() {
         local wanted_java_version=$1
         export JAVA_HOME=`/usr/libexec/java_home -F -v ${wanted_java_version} -a x86_64 -d64`
        
         # cleaned PATH
         export PATH=$(echo $PATH | sed -E "s,(/System)?/Library/Java/JavaVirtualMachines/[a-zA-Z0-9._]+/Contents/Home/bin:,,g")
        
         # prepend wanted JAVA_HOME
         export PATH=${JAVA_HOME}/bin:$PATH
        
         echo "Now using : "
         java -version
        }

switch_jdk 1.6

COUNTER=10;

echo "INFO: Running ${COUNTER} tests back to back"

pushd ../

while [ ${COUNTER} -gt 0 ]; do
  printf "INFO: ${COUNTER} more to go ..."
  COUNTER=`expr ${COUNTER} - 1`
  mvn clean package > run.${COUNTER}

  ISSUCCESSFUL=`cat run.${COUNTER} |grep "BUILD SUCCESS" |wc -l`

  if [ ${ISSUCCESSFUL} -gt 0 ]; then
    echo "PASSED!!"
    rm -rf run.${COUNTER}
  else
    echo "FAILED!! Failure detected in run.${COUNTER}, file not removed."
  fi

done

popd
