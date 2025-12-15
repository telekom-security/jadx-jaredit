# Jar Edit

A [jadx](https://github.com/skylot/jadx) plugin to edit decompiled `.java` files and compile to a new `.jar` file. 

**Features:**
- edit decompiled `.java` files in jadx
- single and multi-jar support
- edits are saved in project
- compile edited `.java` files and replace corresponding `.class` files in an updated `.jar`
- integrated jdk swap option to compile with
- setting to disable jadx' tab-interception

## Download 
- from GitHub [releases](https://github.com/telekom-security/jadx-jaredit/releases)
- or clone this project and build it with the gradle `dist` task

## Installation
In jadx, go to `Plugins > Manage plugins > Install plugin` and select the plugin `.jar`

## Usage
<p align="left">
  <img src="./src/main/resources/icons/edit-light.svg" width="24" alt="icon" />
  <img src="./src/main/resources/icons/save-light.svg" width="24" alt="icon" />
  <img src="./src/main/resources/icons/block-light.svg" width="24" alt="icon" />
  <img src="./src/main/resources/icons/compile-light.svg" width="24" alt="icon" />
  <img src="./src/main/resources/icons/folder-light.svg" width="24" alt="icon" />
</p>

### From left to right:
- **Edit** - enables edit mode for a java code area
- **Save** - saves edits in the jaredit folder generated next to the `.jadx` project file (alternative: Ctrl + S)
- **Exclude** - excludes the selected tab from the compile step
- **Compile** - compiles all files found in the `<project-path>-jaredit` directory that are not excluded and replaces them in an updated `.jar`
- **Add JDK** - opens a directory selection window, where the `bin` folder of the desired JDK to compile with should be selected. The JDK can be changed in `Preferences > Plugins > Jar Edit > JDKs`

### Requirements:
**JarEdit** requires [jadx](https://github.com/skylot/jadx) version 1.5.2 or newer to function properly. \
To be able to use the plugin, opened files have to be **saved as a project** first.

## APK Scripts

> [!WARNING]
> Please note, that this feature is currently under development. Due to the [outdated dx tool](https://android-developers.googleblog.com/2020/02/the-path-to-dx-deprecation.html), that dex2jar makes use of and the generally lossy conversion from `.dex` to `.jar` files, it is likely that the resulting `.apk` won't function as intended.

The build scripts require a keystore that can be generated with the following command:
```sh
keytool -genkey -v -keystore <my-release-key.keystore> -alias <alias_name> -keyalg RSA -keysize 2048 -validity 10000
```

In the `apkedit` scripts, the path to you [dex2jar](https://github.com/pxb1988/dex2jar) folder has to be adjusted.

In the `apkbuild` scripts, the paths to your desired android sdk build-tools and platform folders have to be adjusted. Additionally, the options required for the apksigner to work (specifically the previously generated key and keystore) have to be modified.


### Usage:
`<script> <apk-file>`

## Authors
Thanks to **Jakob Bille** and **Martin Tkatchev**.


-----------------------------------
*Licensed under the Apache 2.0 License*
