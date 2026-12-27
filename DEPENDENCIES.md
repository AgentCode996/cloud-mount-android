# 构建工具与依赖
- Google Android API 35: https://dl.google.com/android/repository/platform-35_r02.zip (官方 SDK 清单 SHA-1 0bb560a90a7a2cbd0dd8348224d518b638fe7949)
- Google Build Tools 35.0.0: https://dl.google.com/android/repository/build-tools_r35_linux.zip (官方 SDK 清单 SHA-1 2cfaa0bbb2336e9ec18ed3ecea84fa2e2af607bc)
- Eclipse Temurin JDK 21.0.13.1+2（Eclipse 官方 API） SHA-256 bb8a93f9ae6e7a693b2b721e85dbeff26ae1a77447985a8d7afcdd9c7cf6222e
- Maven Central 官方仓库固定依赖，下载时验证其发布 SHA-1；以下同时记录本次 SHA-256，重构建应核对。
- annotations-13.0.jar: SHA-1 919f0dfe192fb4e063e7dacadee7f8bb9a2672a9, SHA-256 ace2a10dc8e2d5fd34925ecac03e4988b2c0f851650c94b8cef49ba1bd111478
- kotlin-stdlib-1.8.21.jar: SHA-1 43d50ab85bc7587adfe3dda3dbe579e5f8d51265, SHA-256 042a1cd1ac976cdcfe5eb63f1d8e0b0b892c9248e15a69c8cfba495d546ea52a
- kotlin-stdlib-common-1.8.21.jar: SHA-1 d749cd5ae25da36d06e5028785038e24f9d37976, SHA-256 6a44c9ecc9d7754d9e943fb1e3588c74d4a3f1785be51074f49d6c5723682a73
- kotlin-stdlib-jdk7-1.8.21.jar: SHA-1 7473b8cd3c0ef9932345baf569bc398e8a717046, SHA-256 33d148db0e11debd0d90677d28242bced907f9c77730000fd597867089039d86
- kotlin-stdlib-jdk8-1.8.21.jar: SHA-1 67f57e154437cd9e6e9cf368394b95814836ff88, SHA-256 3db752a30074f06ee6c57984aa6f27da44f4d2bbc7f5442651f6988f1cb2b7d7
- okhttp-4.12.0.jar: SHA-1 2f4525d4a200e97e1b87449c2cd9bd2e25b7e8cd, SHA-256 b1050081b14bb7a3a7e55a4d3ef01b5dcfabc453b4573a4fc019767191d5f4e0
- okio-jvm-3.6.0.jar: SHA-1 5600569133b7bdefe1daf9ec7f4abeb6d13e1786, SHA-256 67543f0736fc422ae927ed0e504b98bc5e269fda0d3500579337cb713da28412

APK 的第三方许可证见 assets/LICENSE-APACHE-2.0.txt 和 THIRD_PARTY.txt。

## v1.2.2 第三方版权与 NOTICE 来源（稳定版）
- okhttp-4.12.0-sources.jar: https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/4.12.0/okhttp-4.12.0-sources.jar；SHA-1 ae6ec072a7ddfd4e225a36de1c185e76ebc7348d；SHA-256 d91a769a4140e542cddbac4e67fcf279299614e8bfd53bd23b85e60c2861341c
- okio-jvm-3.6.0-sources.jar: https://repo.maven.apache.org/maven2/com/squareup/okio/okio-jvm/3.6.0/okio-jvm-3.6.0-sources.jar；SHA-1 5b1761b9f5cd934db274cf972582e3dd6b267272；SHA-256 870a42a7b468af8fd24d67b7b62e5861aab398c56f15a80b10642e7001564e2f
- kotlin-stdlib-1.8.21-sources.jar: https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/1.8.21/kotlin-stdlib-1.8.21-sources.jar；SHA-1 6a8d4dfebb88f951bcd9f58636f085bf24ff3e8b；SHA-256 e60342da94ab52368157917916775b7f2f03bbd728aad3c9e86c3f02a93dbeec
- kotlin-stdlib-jdk7-1.8.21-sources.jar: https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib-jdk7/1.8.21/kotlin-stdlib-jdk7-1.8.21-sources.jar；SHA-1 3641d7cb7650db9fe93a5361b1b88cbcefdb01e0；SHA-256 ea10d3e5e6e695d8a5283cbf116321acae6ba42d0bdd3eda50f7c34a26fa25cb
- kotlin-stdlib-jdk8-1.8.21-sources.jar: https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib-jdk8/1.8.21/kotlin-stdlib-jdk8-1.8.21-sources.jar；SHA-1 20739e7aae2a2bfb66c4081b233ffea7b947cf77；SHA-256 40e9a80f6b953d12389623760d438e69914098d0c4d7053f70f90533ec041259
- annotations-13.0-sources.jar: https://repo.maven.apache.org/maven2/org/jetbrains/annotations/13.0/annotations-13.0-sources.jar；SHA-1 5991ca87ef1fb5544943d9abc5a9a37583fabe03；SHA-256 42a5e144b8e81d50d6913d1007b695e62e614705268d8cf9f13dbdc478c2c68e
- Mozilla MPL 2.0 官方全文：https://www.mozilla.org/media/MPL/2.0/index.815ca599c9df.txt；保留 OkHttp 上游 Public Suffix List NOTICE 作参考，APK DEX-only 构建不复制该原始资源。
