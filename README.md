<img src="assets/icon.svg" width="64" height="64" alt="">

# Flappy Bill — Kotlin + Jetpack Compose 期末專題

致敬 [Whitehouse Arcade](https://www.whitehouse.gov/arcade/) 平台上的經典小遊戲 **Flappy Bill**，使用純 **Kotlin + Jetpack Compose** 原創打造之 Android 手機遊戲。

本專案所有畫面（國家廣場天際線、華盛頓紀念碑、林肯紀念堂、史密森尼城堡、白宮、國會大廈、飄揚星條旗、老鷹與立法法案卷軸）皆透過 Jetpack Compose `Canvas` 向量繪製；所有遊戲音效皆透過純 Kotlin 數學波形（16-bit PCM）即時合成輸出，**零外部圖檔與音訊素材，完全無版權侵權疑慮**。

---

## 核心玩法與必備畫面

- **開始畫面（Start Screen）**：即時捲動的華府國家廣場背景、難度選擇、各難度最高紀錄顯示、四大自創特色說明彈窗、靜音切換與「開始飛行 PLAY」按鈕。
- **遊玩畫面（Gameplay + HUD）**：
  - 觸控點擊螢幕任意處即時拍翅起飛，飛越大理石柱縫累積分數。
  - 即時顯示目前時段、最佳紀錄、Combo 倍率、氣流預警與道具倒數。
  - 右下角專屬「衝刺 DASH」技能鈕與右上角「暫停／靜音」控制鈕（均已攔截觸控穿透，不會誤觸拍翅）。
- **遊戲結束畫面（Game Over Screen）**：
  - 顯示本次得分、歷史最佳（破紀錄會有 `NEW BEST!` 徽章）、獲得之總統勳章、本局統計（最高連擊、收集總統金印、老鷹衝刺次數、抵達時段）。
  - 提供明顯的 **「再玩一次 PLAY AGAIN」** 與「返回開始畫面」按鈕。

---

## 四大自創特色功能（超過作業至少三個之要求）

1. **華府動態晝夜循環與季節氣流（Dynamic Day-Night & Wind Gusts）**
   - 每累積 **5 分** 平滑切換天空色調：`晨曦華府 → 白宮正午 → 國會夕陽 → 星夜華府`（夜晚時白宮窗戶、國會穹頂會點亮暖光，華盛頓紀念碑頂端出現閃爍航空燈）。
   - 飛行中會有氣流預警，隨後隨機吹起 **上升氣流 / 下沉氣流 / 順風加速 / 逆風減速**，並於天空繪製動態風線，考驗即時修正節奏。
2. **三大總統道具系統（Presidential Power-Ups）**
   - **憲法護盾（Shield）**：抵擋一次撞柱或觸地，自動彈回安全高度並獲得短暫無敵閃爍保護。
   - **冗長辯論慢動作（Filibuster Slow-Mo）**：維持 5 秒減緩水平捲動速度，輕鬆穿過窄縫。
   - **總統金印（Golden Seal）**：拾取立即額外獲得 `+3` 分。
3. **精準穿心連擊 & 老鷹衝刺（Precision Combo & Eagle Dash）**
   - 飛過石柱縫中央的金色甜區觸發 **Perfect / Combo 倍率**（最高 `x4`），一次拿 4 分並大幅加速技能充能。
   - 右下角 **DASH** 充能滿 100% 後點擊可發動 **水平無敵高速衝刺**，瞬間維持水平高度穿過障礙。
4. **三段難度、獨立紀錄與總統勳章系統（Difficulty Modes & Medals）**
   - 提供 **輕鬆觀光 / 經典致敬 / 總統挑戰** 三段不同重力、間距、風力與速度曲線，且各自保存獨立最高紀錄。
   - 結算依分數頒發 **銅質國會章（5+）/ 銀質白宮章（15+）/ 金質自由章（30+）/ 總統白金章（50+）**。

---

## 專案目錄結構

```text
app/src/main/java/com/kotlinfinal/flappybill/
├── MainActivity.kt                      # Android 入口與 Edge-to-Edge 設定
├── audio/
│   ├── PcmWaveforms.kt                  # 純 Kotlin 16-bit PCM 波形合成器
│   └── SoundSynthesizer.kt              # 單一串流 AudioTrack 多聲道混音播放器
├── data/
│   └── HighScoreStore.kt                # SharedPreferences 持久化（難度紀錄/靜音）
├── game/
│   ├── GameConfig.kt                    # 虛擬座標系與平衡參數
│   ├── GameModels.kt                    # 狀態機、難度、時段、氣流、道具、事件模型
│   └── FlappyBillEngine.kt              # 純 Kotlin 物理與遊戲引擎（零 Android 依賴）
└── ui/
    ├── FlappyBillApp.kt                 # 遊戲主迴圈（withFrameNanos）與生命週期綁定
    ├── theme/Theme.kt                   # 愛國復古配色與 Material 3 主題
    ├── canvas/
    │   ├── NationalMallRenderer.kt      # Compose Canvas 多層視差華府建築與老鷹繪製
    │   └── FlappyBillCanvas.kt          # 自適應視窗縮放、震動與即時觸控輸入
    └── screens/
        ├── StartScreen.kt               # 開始畫面與「自創特色」展示彈窗
        ├── GameHudOverlay.kt            # 遊玩中 HUD、氣流/道具狀態、衝刺鈕與暫停選單
        └── GameOverScreen.kt            # 結算勳章、統計數據與再玩一次畫面

app/src/test/java/com/kotlinfinal/flappybill/
├── audio/PcmWaveformsTest.kt            # 合成音訊波形驗證測試
└── game/FlappyBillEngineTest.kt         # 遊戲物理、道具、連擊、衝刺與晝夜氣流單元測試
```

---

## 在 Android Studio 執行與打包繳交（E3）

1. 使用 **Android Studio**（建議 Ladybug / Meerkat / Otter 或更新版本）開啟本資料夾。
2. 等待 Gradle Sync 完成（專案使用 Gradle 8.11.1 + AGP 8.9.2 + Kotlin 2.1.21 + Compose BOM `2025.05.00`）。
3. 連接 Android 實體手機或啟動 Android Emulator（Android 7.0 / API 24 以上），點選 **Run (`app`)** 即可遊玩與錄製 YouTube 解說影片。
4. **執行單元測試**：於 Android Studio 終端機執行：
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. **打包繳交 E3**：於 Android Studio 上方選單點選 **`File -> Export -> Export to Zip File...`** 產生乾淨的 `.zip` 壓縮檔提交至 E3。
6. **AI 使用過程報告**：請參閱 [AI_USAGE_REPORT.md](AI_USAGE_REPORT.md)。
