<p align="center"><img src="docs/banner.png" alt="Pennyglass" width="100%"/></p>

<h1 align="center">Pennyglass</h1>
<p align="center"><b>A glass-style expense tracker and budget app for Android.</b><br/>
Scan barcodes and bills, split costs with friends, track recharges, travel and fuel, and make it yours in any colour.</p>

<p align="center">
  <a href="https://github.com/Rahul-Dahale/Pennyglass/releases/latest/download/Pennyglass.apk"><img src="https://img.shields.io/badge/%E2%AC%87%20Download-Pennyglass.apk-1F6FE0?style=for-the-badge&logo=android&logoColor=white" alt="Download APK"/></a>
</p>
<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white"/>
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white"/>
  <img src="https://img.shields.io/badge/Room-local%20database-35ABE9"/>
  <img src="https://img.shields.io/github/license/Rahul-Dahale/Pennyglass"/>
</p>

---

## ✨ Features

| | |
|---|---|
| 🪟 **Glass design** | Frosted glass cards over a soft colour gradient, a floating tab bar, smooth animations |
| 🎨 **Your colour** | Pick Light, Dark or System, then one of 8 theme colours. The whole app, its icons and charts use shades of that colour, and the **home-screen app icon changes colour too** |
| 💰 **Fund** | Add money with just an amount. Your balance updates as you spend |
| 🥧 **Pie chart** | An animated donut chart of the month's spending by category |
| 📱 **Recharges** | Save the mobile number and validity days, and Pennyglass works out the **recharge end date** and reminds you before it expires |
| ✈️ **Travel** | Transport mode (Train, Bus, Plane, Cab, Metro), where you travelled from and your destination |
| ⛽ **Fuel** | Fuel type (Petrol, Diesel, CNG, EV charging, LPG) and the vehicle (Bike, Scooter, Car, Auto, Truck) |
| 🛒 **Grocery cart** | Scan a barcode and the item goes into your cart with its saved price. Register an item once, edit it later. No barcode? Type a name and price. Then add the cart to your expenses |
| 🧾 **Bill scan** | Photograph a bill and Pennyglass reads the total and shop name for you |
| 👥 **Split bills** | Split with friends by name only. Shares add up on what each friend owes you until they pay you back |
| 🎯 **Budgets** | A monthly budget and limits per category, with progress bars |
| 🔒 **Private** | Everything stays on your phone. No account, no internet needed |

## 📲 Install
1. Tap **Download Pennyglass.apk** above (or open the [latest release](https://github.com/Rahul-Dahale/Pennyglass/releases/latest)).
2. Open the file on your Android phone and allow **Install unknown apps** if asked.

## 🚀 Build it yourself
1. Install [Android Studio](https://developer.android.com/studio). Set **Settings → Build Tools → Gradle → Gradle JDK** to **17 or 21**.
2. `git clone https://github.com/Rahul-Dahale/Pennyglass.git`
3. Open the folder in Android Studio, let Gradle sync, and press **Run**.
4. To make an installable file: **Build → Build APK(s)** (`app/build/outputs/apk/debug/app-debug.apk`).

## 🧱 Built with
Kotlin · Jetpack Compose (Material 3) · Room (KSP) · CameraX · ML Kit barcode scanning · ML Kit text recognition

## 🗂 Structure
```
app/src/main/java/com/pennyglass/
├── MainActivity.kt     navigation, add-money, action sheet
├── data/               Room database, categories, appearance settings
└── ui/                 theme and glass components, Home, Activity, Expense editor, Grocery, Bill scan, Split, Budget, Settings
```

## ℹ️ How it counts money
`Fund = money added + money received back − expenses − money lent to friends`.
When you split a bill you pay all of it from your fund: your share becomes an expense, and each friend's share is recorded as money they owe you until they pay it back.

## 📄 License
MIT. Created by **Rahul Dahale** · [github.com/Rahul-Dahale/Pennyglass](https://github.com/Rahul-Dahale/Pennyglass)
