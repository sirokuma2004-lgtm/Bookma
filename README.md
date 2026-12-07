# ブクマ整理

X（旧Twitter）の投稿を共有ボタンから保存し、フォルダで整理する Android アプリ。

## ビルド

- JDK 17 以上、Android SDK（platform 35）、Gradle 8.9 以上
- `gradle assembleRelease` → `app/build/outputs/apk/release/app-release.apk`

### 署名

署名鍵はリポジトリに含めない。ルートに `keystore.properties` と鍵ファイルを置くと、その鍵で署名する
（無ければ既定の debug 鍵）。

```properties
storeFile=keystore/bukumaseiri-signing.p12
storePassword=…
keyAlias=…
keyPassword=…
```

既存のインストールに上書きするには、これまでと同じ鍵が必要。
