# CloudMount Android 云盘挂载 v2.0.0（多账户开发候选）

正式公开源码：[AgentCode996/cloud-mount-android](https://github.com/AgentCode996/cloud-mount-android)；问题反馈：[Issues](https://github.com/AgentCode996/cloud-mount-android/issues)。公开源码仓库并非自动更新服务，默认更新源仍未配置。
Android 8.0 及以上，使用系统 SAF 文档提供者将已获授权的 HTTPS WebDAV 显示为系统文件选择器中的云盘来源。**这是 Android 文件选择器接入，不是 root、系统级盘符、内核挂载或后台常驻网络磁盘。** 默认只读；仅在用户明确开启当前账号的读写授权后，支持标准 WebDAV 文件操作。

## 2.0.0 新手使用：选择云盘、多账号、系统文件位置

1. 打开「新增云盘」选择服务。OpenList 聚合、坚果云、通用 WebDAV 已实现；自动生成账号名，无需输入内部别名。坚果云地址自动设置为官方 HTTPS WebDAV，使用官方生成的第三方应用密码。
2. OpenList：在自己控制且已经合法授权的 **HTTPS** OpenList 网关上添加云存储、设置专用 WebDAV 读取权限，App 自动补全 `/dav/`。可通过 App 官方说明打开 [OpenList Mobile](https://doc.oplist.org/ecosystem/official_mobile) 或官方部署文档；OpenList 是独立 AGPL-3.0 应用，不嵌入或自动安装。在手机上不能访问 Windows 的 `127.0.0.1`，不自动将管理端口暴露公网。请使用合法、证书可信的 HTTPS 网关。
3. 输入授权凭据，先核对连接成功再保存；同时支持最多100个独立账号。所有凭据、选中账户及各账号的写入授权均使用原 Android Keystore AES-GCM 加密保存在本机，旧1.x单账号数据兼容迁移；新账号默认只读。切换或移除其中一个不影响其他账户。修改账户连接将撤销旧文档ID及写权限，失败编辑暂存仍可导出。
4. 点「浏览云盘文件」，从 Android 原生 SAF 文件选择器选择该账号根；所有已配置账号各自显示为独立系统文档来源。无需Root、不提供Windows盘符或系统级文件系统挂载。
5. 明确开启当前账号读写后，上传文件需要选择本地文件和目标云盘目录，新建目录也由系统目录选择器选位置；编辑、重命名、删除保留条件冲突保护及确认。若后端不支持强 ETag 或所需条件，拒绝覆盖/删除；OpenList 不同存储可能能力不同，不宣称全支持。SAF 编辑失败保留本机暂存，可导出或按原账号、原版本明确重试。

### 官方直接授权状态（未开通不冒充）
- [Microsoft OneDrive Android](https://learn.microsoft.com/en-us/entra/identity-platform/quickstart-mobile-app-android-sign-in) 需要本应用的 Microsoft Entra client ID、包名/签名回调与申请的合法 Graph 权限。
- [Google Drive Android](https://developers.google.com/workspace/guides/create-credentials) 需要 Android OAuth client ID、签名 SHA1 及相应 [Drive 权限审核](https://developers.google.com/workspace/drive/api/guides/api-specific-auth)。桌面 rclone 的客户端或其他应用 ID 不可直接复用。
- [Dropbox OAuth](https://developers.dropbox.com/oauth-guide) 需要本应用 App Key、受支持的 PKCE/回调及对应数据访问权限。
- 光鸭官方合作仍待开通；夸克、迅雷、UC、百度均未直接实现。只能连接用户自己合法授权的 OpenList HTTPS 网关或服务商正式 WebDAV。应用不抓 Cookie、不发伪授权请求、不使用他人应用密钥。上述专用直接授权选项明确显示「待开通」，非已支持直连。

### 验收状态
已完成实际 Android API35 资源/Java/DEX及 APK构建和签名检查，26项新账户、HTTPS预设、文档 epoch 与独立写授权测试，17项原路径检查、21项真实回环 TLS WebDAV 读写冲突、20项主题对比度，共84项。未接入真实云账号；无 Android 真机/模拟器，实际 Keystore 旧数据升级、系统 SAF 目录选择、手机界面、更新入口待实机验收。


## 公开源码与许可

项目自有代码、原创图标和文档版权：SimpleAI / AgentCode996（2026）。本公共源码采用未经修改的 [PolyForm Noncommercial License 1.0.0](LICENSE)，并附 [Required Notice](NOTICE)。这是限制商业用途的源码可见许可证，**不是 OSI 认可的开源许可证**。符合许可证的非商业用途可免费使用、修改和分发；个人无预期商业应用的使用以及教育、慈善、公益等组织的使用，具体以官方 LICENSE 原文的许可范围为准。

超出该许可的商业使用须另行征得权利人授权。请通过 [CloudMount Android 正式公开仓库](https://github.com/AgentCode996/cloud-mount-android) 联系并安排私下沟通；不要在公开问题区提交商业敏感资料或账户凭据。第三方文件继续受各自原许可约束，项目许可证不取代第三方许可证。本段只作说明，许可权利和条件以 LICENSE 原文为准。

本仓库是基于 v1.2.2 稳定维护版本重新整理的独立公共源码快照。原私有开发历史及光鸭官方接入实验候选均不包含在本公共稳定版；不支持上述国内网盘直接登录，只提供已授权 HTTPS WebDAV。

## 安装与使用
1. 获取可信发布包 `CloudMount-Android-v2.0.0.apk`，核对发行 SHA-256，通过 Android 系统安装流程安装；不需要 root，不获取全部文件访问权限。
2. 「添加 / 修改 WebDAV 账号」填写服务商正式提供的 HTTPS 地址、显示名称、用户名和密码（有些服务不需要用户名）。设置凭据经过 Android Keystore AES-GCM 加密，不备份至系统云端，不写入日志，无 CloudMount 服务器。
3. 点击「测试连接」。通过系统文件选择器进入 CloudMount 文档来源，浏览并选择文件。在 app 内可交给兼容的其他应用打开，也可选择下载至指定文件位置。
4. 在 Android 系统文件选择器支持 SAF 的其他应用中，可以选择 CloudMount 云盘来源。对方应用必须支持 SAF；读取为流式，写入为本机暂存并条件提交，不是持续双向同步。
5. v1.2.0 将首页改为云盘连接卡片、突出浏览云盘操作、并列上传／下载及文件管理、设置分组。可切换浅色、深色、跟随系统主题；可查看手册、版本信息和检查更新。新自适应启动图标支持 Android 桌面圆形或方形遮罩。v1.2.1 统一深色配色、原生主题、对话框、输入光标及状态栏／导航栏；深色主按钮为低饱和深蓝白字，普通文字颜色组合静态对比最低 5.02:1。v1.2.2 补充从确切 Maven 版本源包核验的组件版权与上游 NOTICE，设置中可阅读第三方许可；该声明不授予 CloudMount 自身许可。版本号独立于 v1.3.0 光鸭开发候选，不包含候选代码。APK versionCode 7，采用同一签名。
6. 「读写模式」默认关闭。用户确认后开启，见下方安全写入说明。
7. 「移除本机账号」清除加密配置和 Android Keystore 密钥，旧文档 ID 失效；不会删除云端数据。如果已有读取正在进行，建议先关闭该应用，移除后新请求不再获授权。
8. 仅需 Internet 权限。不请求设备管理员、Root、读写所有文件、后台启动或安装未知应用权限。Android 安装 APK 时可能提示允许当前来源，核对可信签名和 SHA-256，不要关闭系统安全保护。

## 读写、暂存与冲突保护（v1.1.0）
- 在主界面明确开启「读写模式」后，CloudMount 和 Android 系统明确授予写权限的其他 SAF 客户端可以操作当前已授权 WebDAV 账号。替换或移除某账号、关闭该账号读写会撤销其后续操作权限，其他账号不受影响；已执行的远端操作无法自动撤销。v1.0 升级保留原有账号和主题，新增读写默认关闭。
- 主界面支持上传单个文件到所选云盘目录、在所选目录新建文件夹；系统 SAF 文件选择器负责定位账号的目标目录。上传和创建文件使用条件新建（If-None-Match: *），不覆盖已存在同名文件。
- 从 CloudMount 来源选择云文件，选择「编辑云端文件」交给支持 ACTION_EDIT/SAF 的应用；Android 将写入指向私有本机暂存，在应用正常关闭文件后异步尝试上传。请回到「待提交 / 失败编辑」检查结果，第三方编辑器关闭文件不代表云端提交完成。
- 编辑现有文件必须有强 ETag；读取原内容、上传、删除和重命名都使用条件检查，避免覆盖其他设备的新版本。拒绝把空文件覆盖既有非空/大小未知的文件，读写暂存上限512 MiB。重命名目标不覆盖。
- 如果提交遇网络中断、授权关闭、同名/版本冲突、服务器拒绝等，保留私有暂存文件。在「待提交 / 失败编辑」可导出副本，或明确重试失败提交（仍使用原始 ETag）。应用异常退出后可能有未确认编辑，先导出暂存并核对云端。云端确认提交后才删除本机暂存。卸载应用会删除其私有暂存，故请先导出所有重要未完成文件。
- CloudMount 内执行永久删除会再确认；通过系统 SAF 的删除操作由系统或发起客户端负责确认，只允许当前账号的全局读写授权已经开启时执行。删除和重命名仅支持文件，禁止递归删除目录。可新建目录。
- 服务器须正确实现标准 WebDAV 条件请求、HEAD 强 ETag、PUT、MKCOL、MOVE、DELETE；不符合时可能拒绝操作。若服务器忽略标准条件头，客户端无法保证冲突保护，因此请先用非重要目录验证服务方实现，编辑重要文件前备份。
- 网络超时可能发生服务器已提交而客户端未收到结果，UI 会提示未确认并保留编辑，不会错误声称成功。

## 国内网盘接入限制
UC 网盘、迅雷云盘、夸克网盘、百度网盘、光鸭云盘均未实现直接登录或挂载；必须获得服务商正式授权、并提供有效的标准 HTTPS WebDAV 接口。不得提交浏览器 Cookie、验证码、使用来路不明的私有接口或他人应用密钥。百度、夸克可能有各自开发者接口，但不等于可以获得通用文件系统挂载能力。

## 更新
默认未配置更新源。在「检查更新 / 更新源」填写自己信任的 HTTPS JSON 清单。支持检查三段版本号、查看发行说明和包大小、确认下载、核对 SHA-256 和文件大小。错误下载不保留；成功后通过系统选择位置保存 APK，用户再让系统验证签名并手动安装。只信任已知发行者，哈希不证明发行者身份。此版本没有已配置或发布的远程更新源。
清单格式例（非真实站点）：
```json
{"version":"2.0.0","notes":"中文更新说明","url":"https://trusted.example/CloudMount-Android-v2.0.0.apk","sha256":"填写实际64位十六进制SHA256","size":123456}
```
未来升级 APK 必须使用与现版相同的签名密钥；密钥与密码不应入 Git 或源 ZIP。

## 云端测试和限制
- 官方 API 35 平台、Build Tools 35.0.0、Temurin JDK 21 已校验并实际用于编译 Android 代码、资源、DEX 与 APK。v1.2.1 附加 20 项常规文字色对比检查（最低 5.02:1）。
- 17 项 JVM 测试覆盖 WebDAV HTTPS、目录范围、恶意跨主机/端口/路径、文档 ID 生效及旧授权失效。
- APK 静态清单、ZIP alignment 和 Android apksigner 签名验证；无 Android 真机或模拟器环境，本次尚未实际运行 Android SAF 写入回调、文档选择器、Android Keystore、界面、真实网盘、下载或更新入口。已通过 17 项路径检查及 21 项真实本地 TLS WebDAV 模拟服务器读写/冲突测试。
- 此 APK 已签名，但不是由 Google Play 商店发布。实际云盘前先使用自己的测试目录只读验证。

## 开发及重复构建
使用官方 Android API 35 `android.jar`、Build Tools 35.0.0、JDK 21；Maven Central 下载并校验所列固定版本 jar，详见 DEPENDENCIES.md。将路径及签名参数通过环境变量传递给 `./build.sh`：ANDROID_BUILD_TOOLS、ANDROID_JAR、JAVA_HOME、MAVEN_LIBS、SIGNING_KEYSTORE、SIGNING_ALIAS（默认 cloudmount）、CM_PASS（密钥密码）。不要公布签名密钥或密码。第三方许可证包含在 APK 的 assets 与源代码包。
