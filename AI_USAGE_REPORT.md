# Kotlin 2026 Fall 期末作業 — AI 使用過程報告

## 一、基本資訊
- **致敬作品**：[Whitehouse Arcade - Flappy Bill](https://www.whitehouse.gov/arcade/flappy-bill/)
- **開發框架**：Kotlin + Jetpack Compose（Android API 24–35）
- **使用之 AI 工具**：T3 Code（Antigravity / Gemini 開發代理）
- **輔助文件用途**：記錄本專案從需求分析、架構規劃、程式實作、原創繪圖與音效合成到單元測試驗證的完整 AI 協作流程，供 E3 作業審查參考。

> **繳交前提醒**：若老師規定需附上完整對話紀錄或開發截圖，請將 T3 Code 本次對話匯出或截圖貼於下方「六、對話紀錄與實機截圖附錄」區塊後再一併繳交。

---

## 二、AI 協作開發流程紀錄

### 階段 1：作業規格與原作機制解析
- **做法**：請 AI 讀取 HackMD 作業說明（確認 Jetpack Compose、開始/遊玩/結束再玩一次畫面、至少 3 項自創特色、零侵權美術音效、AI 報告與 YouTube 解說要求），並實際檢視 Whitehouse Arcade 上的 6 款作品。
- **決策**：選定節奏明快、最適合手機觸控與 Compose `Canvas` 發揮的 **Flappy Bill** 作為致敬對象，並確保 100% 不使用外部圖片或音效檔。

### 階段 2：遊戲架構與四大自創特色設計
- **架構分層**：採用「純 Kotlin 遊戲引擎（無 Android 相依）+ Jetpack Compose UI / Canvas 渲染層 + 程式即時合成音訊層」三層架構，使物理邏輯與碰撞判定可在 JVM 獨立執行單元測試。
- **自創特色規劃（共 4 項，超過作業要求之 3 項）**：
  1. **華府動態晝夜循環與季節氣流**（每 5 分切換時段與建築夜景燈光；氣流預警後施加垂直/水平物理影響）。
  2. **三大總統道具系統**（憲法護盾、冗長辯論慢動作、總統金印 `+3`）。
  3. **精準穿心連擊（Combo x2~x4）與老鷹衝刺（Dash）**。
  4. **三段難度（輕鬆觀光 / 經典致敬 / 總統挑戰）、分開最佳紀錄與總統勳章系統**。

### 階段 3：純 Kotlin 引擎與版權安全繪圖／音訊實作
- **物理與狀態機**：實作 `FlappyBillEngine.kt`，包含 `TITLE -> READY -> PLAYING -> FALLING -> GAME_OVER` 狀態轉換、寬容碰撞盒（hitbox inset）、固定步長保護（`dt <= 0.05s`）與粒子／浮動文字特效。
- **零版權 Compose Canvas 繪圖**：於 `NationalMallRenderer.kt` 實作多層視差捲動，依序繪製漸層天色與日月星辰、浮雲、遠景聯邦建築、林肯紀念堂、華盛頓紀念碑、史密森尼城堡、白宮、國會大廈、飄揚國旗、櫻花樹與榆樹、凹槽大理石柱與金色柱頭、銜著紅色緞帶立法法案的白頭海鵰。
- **零版權 PCM 合成音效**：於 `PcmWaveforms.kt` 用正弦波、三角波、鋸齒波與濾波雜訊生成 9 種音效，透過 `SoundSynthesizer.kt` 單一串流 `AudioTrack` 進行低延遲多音混音，避免同時建立多個 `AudioTrack` 造成資源耗盡。

### 階段 4：Compose UI 整合與觸控體驗調校
- **畫面流程**：實作 `StartScreen.kt`、`GameHudOverlay.kt`、`GameOverScreen.kt` 與 `FlappyBillApp.kt`。
- **觸控細節修正**：透過在 HUD 按鈕加入 `consumeHudTap` 立即消耗 `awaitFirstDown`，確保點擊「暫停」、「靜音」或右下角「DASH 衝刺」時不會穿透觸發背後畫布的拍翅動作；同時避免重複播放 `FLAP` / `DASH` 音效。
- **生命週期處理**：透過 `LifecycleEventObserver` 在 `ON_PAUSE` 自動暫停遊戲與音訊，避免切換畫面後墜毀。

### 階段 5：Gradle 專案配置與單元測試驗證
- **專案配置**：建立 `libs.versions.toml`、Gradle 8.11.1 Wrapper、AGP 8.9.2、Kotlin 2.1.21 與 Compose BOM `2025.05.00` 設定，以及原創向量與五種密度 PNG 啟動圖示。
- **自動化測試**：撰寫 `FlappyBillEngineTest.kt` 與 `PcmWaveformsTest.kt`，覆蓋遊戲狀態流程、撞柱／觸地結束、晝夜與氣流、護盾抵擋與慢動作及金印拾取、連擊與衝刺充能、難度紀錄隔離與音訊波形合法性，並在本地透過 `kotlinc` + JUnit 4 執行全部通過。

---

## 三、如何用自己的話在 YouTube 影片中解說程式碼（錄影提綱建議）
1. **目錄導覽（約 1 分鐘）**：展示 `game/`、`audio/`、`ui/canvas/`、`ui/screens/` 的分層設計，說明為何將遊戲引擎寫成純 Kotlin。
2. **核心玩法與 Canvas 繪圖（約 1.5 分鐘）**：打開 `FlappyBillEngine.kt` 與 `NationalMallRenderer.kt`，說明重力/拍翅、視差捲動與手繪華府地標。
3. **四大自創特色展示（約 2 分鐘）**：
   - 在模擬器/手機點擊「自創特色 (4)」介紹，接著選難度進場實玩。
   - 展示**穿心 Combo**、**Dash 衝刺**、撿取**護盾/慢動作/金印**、累積 5 分觸發**晝夜變化**與**氣流預警**。
4. **遊戲結束與再玩一次（約 1 分鐘）**：刻意撞柱或墜地進入 `GameOverScreen`，說明勳章、統計數據與點擊「再玩一次 PLAY AGAIN」重新遊玩。

---

## 四、使用 AI 工具的反思與收穫
- **優點**：AI 能快速建置 Jetpack Compose 遊戲迴圈（`withFrameNanos`）、視差繪圖公式與 PCM 數位音訊合成程式碼，並協助整理單元測試案例與檢查版本相容性。
- **人工把關重點**：過程中我仍需審閱遊戲手感參數（重力、跳躍初速、柱縫寬度）、確認 Compose 觸控事件不會誤觸、檢查 Material Icons 名稱與 Android Studio 相容性，並實際在 Android Studio / 模擬器上試玩調校體驗。

---

## 五、對話紀錄與實機截圖附錄（提交前可自行補充）
- [ ] 附上與 AI 工具協作之對話截圖或匯出紀錄
- [ ] 附上 Android Studio / 手機模擬器執行開始畫面、遊玩畫面（自創特色展示）、遊戲結束畫面截圖
