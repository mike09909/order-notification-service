@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    https://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM ----------------------------------------------------------------------------
@REM Apache Maven Wrapper startup batch script, version 3.2.0
@REM ----------------------------------------------------------------------------

@IF "%__MVNW_ARG0_NAME__%"=="" (SET __MVNW_ARG0_NAME__=%~nx0)
@SET __MVNW_CMD__=
@SET __MVNW_ERROR__=
@SET __MVNW_PSMODULEP_SAVE__=%PSModulePath%
@SET PSModulePath=
@FOR /F "usebackq tokens=1* delims==" %%A IN (`powershell -noprofile "& {$scriptDir='%~dp0telerikWrappers'; $env:PSModulePath=''; Get-Content '%~dp0.mvn\wrapper\maven-wrapper.properties' -ErrorAction Stop | ForEach-Object { if($_ -match '^(wrapperUrl|distributionUrl)=(.*)') { \"$($Matches[1])=$($Matches[2])\" }  }}"`) DO (
    @IF "%%A"=="wrapperUrl" SET __MVNW_WRAPPER_URL__=%%B
    @IF "%%A"=="distributionUrl" SET __MVNW_DISTRO_URL__=%%B
)
@SET PSModulePath=%__MVNW_PSMODULEP_SAVE__%

@SET JAVA_EXE=java.exe
@IF DEFINED JAVA_HOME (
  @SET JAVA_EXE="%JAVA_HOME%\bin\java.exe"
)

@SET WRAPPER_JAR="%~dp0.mvn\wrapper\maven-wrapper.jar"
@IF NOT EXIST %WRAPPER_JAR% (
  @FOR /F %%G IN ('powershell -noprofile "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; (New-Object Net.WebClient).DownloadFile('%__MVNW_WRAPPER_URL__%', '%WRAPPER_JAR%'); echo done"') DO (
    @IF "%%G" NEQ "done" @ECHO Error downloading wrapper & @GOTO error
  )
)

%JAVA_EXE% %MVNW_OPTS% -jar %WRAPPER_JAR% %*
@IF ERRORLEVEL 1 @GOTO error
@GOTO end

:error
@SET ERROR_CODE=1

:end
@ENDLOCAL & @SET ERROR_CODE=%ERROR_CODE%
@IF NOT "%MVNW_TERMINATE_CMD%"=="" @EXIT %ERROR_CODE%
@EXIT /B %ERROR_CODE%
