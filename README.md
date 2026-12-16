<div align="center">

<img src="docs/images/letterature-logo.png" alt="LETTERature" width="780" />

*- some words deserve more than a chat bubble -*

<p>
<img src="https://img.shields.io/badge/Platform-Android-8B6B61?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
<img src="https://img.shields.io/badge/Made%20with-Kotlin-B98B80?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
<img src="https://img.shields.io/badge/Connection-Bluetooth-705044?style=for-the-badge&logo=bluetooth&logoColor=white" alt="Bluetooth" />
<img src="https://img.shields.io/badge/Storage-Local-A1887F?style=for-the-badge" alt="Local storage" />
</p>

<kbd>💌 Write</kbd> &nbsp;
<kbd>🎀 Decorate</kbd> &nbsp;
<kbd>🕊️ Send</kbd> &nbsp;
<kbd>🫙 Remember</kbd>

<br>

<img src="docs/images/postal-note.svg" alt="No internet needed. Just two nearby Android devices and a letter worth sending." width="780" />

<br><br>

<h3>𝐏𝐑𝐎𝐉𝐄𝐂𝐓 𝐃𝐄𝐒𝐂𝐑𝐈𝐏𝐓𝐈𝐎𝐍</h3>

</div>

**LETTERature** is an Android digital letter-writing and exchange application that combines the nostalgia of handwritten correspondence with Bluetooth communication. Users can compose personalized letters, decorate them with stationery and stickers, and send them directly to nearby devices without an internet connection.

Unlike ordinary messaging applications, LETTERature turns each letter into a digital keepsake through thoughtful customization, animated envelope experiences, and a locally stored collection of memories.

<br>

<div align="center">

<h3>𝐏𝐔𝐑𝐏𝐎𝐒𝐄</h3>

</div>

LETTERature aims to make digital communication more expressive while demonstrating practical Android development and short-range wireless communication. It provides a creative space for writing, exchanging, and preserving personalized letters without relying on a cloud service.

<br>

<div align="center">

<h3>𝐅𝐄𝐀𝐓𝐔𝐑𝐄𝐒 &amp; 𝐅𝐔𝐍𝐂𝐓𝐈𝐎𝐍𝐀𝐋𝐈𝐓𝐈𝐄𝐒</h3>

</div>

| Feature | Functionality |
|---|---|
| 🖋️ **Writing Desk** | Compose and edit digital letters with personalized text and formatting. |
| 🎨 **Stationery Studio** | Choose from 21 designed templates across seven categories, a blank option, custom colors, and 113 decorative stickers. |
| ↶ **Undo & Redo** | Restore previous editor states, including sticker customization. |
| 📡 **Bluetooth Radar** | Discover and connect to nearby compatible Android devices. |
| 💌 **Letter Exchange** | Preview and send personalized letters directly through Bluetooth Classic. |
| 📬 **Inbox** | Manage pending incoming letters and choose whether to accept or decline them. |
| ✨ **Envelope Experience** | Enjoy animated sending and envelope-opening feedback. |
| 🗃️ **Letter Collection** | Browse drafts, sent letters, received letters, and favorites stored locally. |
| 🫙 **Memory Jar** | Rediscover a saved letter through a random memory preview. |
| 🏷️ **Personal Settings** | Manage a pen name and Bluetooth controls. |

<br>

<div align="center">

<h3>𝐒𝐘𝐒𝐓𝐄𝐌 𝐀𝐑𝐂𝐇𝐈𝐓𝐄𝐂𝐓𝐔𝐑𝐄</h3>

<i>How LETTERature brings two devices together, one letter at a time.</i>

</div>

```mermaid
flowchart LR
    A(["📱 Android Device A"]) --> UIA["LETTERature App<br/>Kotlin · XML"]
    B(["📱 Android Device B"]) --> UIB["LETTERature App<br/>Kotlin · XML"]

    UIA <--> BTA["Bluetooth Communication<br/>Discovery · RFCOMM"]
    UIB <--> BTB["Bluetooth Communication<br/>Discovery · RFCOMM"]

    BTA <-->|"Bluetooth Classic<br/>JSON-Encoded Letter Data"| BTB

    UIA <-->|"Save · Retrieve Letters"| DA[("Room + SQLite<br/>Local Database A")]
    UIB <-->|"Save · Retrieve Letters"| DB[("Room + SQLite<br/>Local Database B")]
```

<br>

<div align="center">

<h3>✦ 𝐀 𝐆𝐋𝐈𝐌𝐏𝐒𝐄 𝐈𝐍𝐓𝐎 𝐋𝐄𝐓𝐓𝐄𝐑𝐚𝐭𝐮𝐫𝐞 ✦</h3>

<i>A peek into a little world of letters, creativity, and memories.</i>

<br>

<table>
<tr>
<td align="center" width="33%">
<img src="docs/images/screenshots/home.jpg" width="230"/>
<br><b>Home</b>
<br><sub>Where every letter begins</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/screenshots/writing-desk.jpg" width="230"/>
<br><b>Writing Desk</b>
<br><sub>Turn your thoughts into keepsakes</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/screenshots/bluetooth-radar.jpg" width="230"/>
<br><b>Bluetooth Radar</b>
<br><sub>Find a connection beyond the internet</sub>
</td>
</tr>
<tr>
<td align="center" width="33%">
<img src="docs/images/screenshots/letter-sent.jpg" width="230"/>
<br><b>Letter Sent</b>
<br><sub>Little words, safely delivered</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/screenshots/envelope-opening.jpg" width="230"/>
<br><b>Envelope Opening</b>
<br><sub>A little magic with every unfolding</sub>
</td>
<td align="center" width="33%">
<img src="docs/images/screenshots/letter-view.jpg" width="230"/>
<br><b>Letter View</b>
<br><sub>Every little detail, worth remembering</sub>
</td>
</tr>
</table>

<br>

<b>And beyond these pages, there is more to discover...</b>

<kbd>💌 The rest is yours to unfold.</kbd>

</div>

<br>


<div align="center">

<h3>✦ ⋆ ˚｡ 𝐓𝐇𝐄 𝐒𝐓𝐀𝐂𝐊 𝐁𝐄𝐇𝐈𝐍𝐃 𝐈𝐓 ˚｡ ⋆ ✦</h3>

</div>

<table align="center">
<tr>

<td align="center" width="25%">
<img src="https://img.icons8.com/color/96/kotlin.png" alt="Kotlin" width="60"/>
<br><b>Kotlin</b>
<br><sub>Native application logic</sub>
</td>

<td align="center" width="25%">
<img src="https://img.icons8.com/color/96/android-studio--v3.png" alt="Android Studio" width="60"/>
<br><b>Android Studio</b>
<br><sub>Development and debugging</sub>
</td>

<td align="center" width="25%">
<img src="https://img.icons8.com/color/96/xml.png" alt="XML" width="60"/>
<br><b>XML</b>
<br><sub>Layouts and interface resources</sub>
</td>

<td align="center" width="25%">
<img src="https://img.icons8.com/fluency/96/bluetooth.png" alt="Bluetooth Classic" width="60"/>
<br><b>Bluetooth Classic</b>
<br><sub>RFCOMM device communication</sub>
</td>

</tr>
<tr>

<td align="center" width="25%">
<img src="https://img.icons8.com/fluency/96/database.png" alt="Room + SQLite" width="60"/>
<br><b>Room + SQLite</b>
<br><sub>Persistent local letter storage</sub>
</td>

<td align="center" width="25%">
<img src="https://img.icons8.com/color/96/json.png" alt="JSON" width="60"/>
<br><b>JSON</b>
<br><sub>Letter payload serialization</sub>
</td>

<td align="center" width="25%">
<img src="https://img.icons8.com/fluency/96/settings.png" alt="Gradle + KSP" width="60"/>
<br><b>Gradle + KSP</b>
<br><sub>Build and Room code generation</sub>
</td>

<td align="center" width="25%">
<img src="https://img.icons8.com/fluency/96/github.png" alt="Git + GitHub" width="60"/>
<br><b>Git + GitHub</b>
<br><sub>Version control</sub>
</td>

</tr>
</table>


<br>

<div align="center">

<h3>𝐓𝐇𝐄 𝐉𝐎𝐔𝐑𝐍𝐄𝐘 𝐎𝐅 𝐀 𝐋𝐄𝐓𝐓𝐄𝐑</h3>

<br>

<img src="docs/images/letter-journey.svg" alt="Write and decorate, preview, connect and send, receive, accept or decline, open and save" width="780"/>

</div>

<br>

<div align="center">

<h3>𝐆𝐄𝐓𝐓𝐈𝐍𝐆 𝐒𝐓𝐀𝐑𝐓𝐄𝐃</h3>

</div>

### Prerequisites

- Android Studio with the Android SDK and a compatible Gradle JDK
- Two Bluetooth-capable Android devices for testing letter exchange
- Access to the repository

### Installation & Running

1. Clone the LETTERature repository:

   ```bash
   git clone https://github.com/Kirstnnlx/LETTERature.git
   ```

   Open the cloned `LETTERature` folder in Android Studio.
2. Check out `master` and allow Gradle to synchronize.
3. Connect an Android device and run the `app` configuration. Repeat for the second device using the same version of the app.
4. Grant the required Bluetooth permissions, discover and connect the devices, then compose and send a letter.

<br>

<div align="center">

<img src="docs/images/letterature-logo.png" alt="LETTERature" width="300"/>

*— little letters, lasting memories —*

<sub>2026 · An academic Android development project</sub>

</div>
