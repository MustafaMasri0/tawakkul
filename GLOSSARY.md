# Tawakkul

A Quran-first companion for Android. The reader is the app; prayer times and adhkar lead back to the Quran.

## Quran

**Verse key**:
The address of one verse as `surah:ayah`, such as `2:255`. Every personal record points to a **verse key** or a range of them, never to a **page**.
_Avoid_: Ayah ID, verse number

**Mushaf edition**:
One printed layout of the Quran, with its own page breaks and fonts, such as the Madani 604-page mushaf.
_Avoid_: Mushaf type, Quran version

**Page**:
One page of a **mushaf edition**. Each edition maps its pages to **verse keys**.
_Avoid_: Sheet, screen

**Page font**:
The font made for one **page** of a **mushaf edition**, whose glyphs are the words of that page. Every verse shown anywhere in the app is drawn in its page's font.
_Avoid_: Quran font, glyph font

**Reading view**:
One way of showing the Quran in the reader: Mushaf (whole printed **pages**), Flowing (the words reflowing at any size) or Verse by verse (each verse with its translation).
_Avoid_: Mode, layout, display type

**Reading position**:
The **verse key** where the person last read, which the reader reopens on in any **reading view**.
_Avoid_: Last page, progress, resume point

**Bookmark**:
A saved **verse key** the person chose to come back to, either for a whole **page** (its first verse) or for one verse.
_Avoid_: Favourite, saved page, marker

**Jump**:
Opening the reader somewhere other than the **reading position**, from Contents, search, a **bookmark** or another feature. A jump offers a way back and leaves the **reading position** unchanged until the person turns a **page**.
_Avoid_: Navigate, go to, deep link

**Recent place**:
A **reading position** the person had when a **jump** took them elsewhere. The last five are kept so they can return.
_Avoid_: History, recent page, last read

**Reciter**:
A person whose reading of the Quran can be played, such as Mishari al-Afasy.
_Avoid_: Qari, sheikh, artist

**Recitation**:
One complete recording by a **reciter** in one style: Murattal, Mujawwad or Teaching. A reciter can have several.
_Avoid_: Track, audio, reading

**Follow**:
Turning the **page** with the **recitation** so the verse being recited stays on screen. It stops when the person turns the page and starts again from the "Back to the recitation" chip.
_Avoid_: Auto-scroll, sync, tracking

## Daily rhythm

**Moment**:
A window in the day tied to a prayer, such as after Fajr or between Asr and Maghrib, when the app offers something to do.
_Avoid_: Slot, period, time block

**Live pill**:
The contextual element in the reader's floating toolbar that shows the most relevant thing right now: playing audio, an unfinished **adhkar set**, a **moment**'s offer, the next prayer.
_Avoid_: Dynamic island, status chip

**Hub**:
The page headed "Tawakkul" that holds prayer times, adhkar, extras and settings. It opens from the end of the reader's toolbar.
_Avoid_: Today, My day, home, dashboard

**Iqama**:
The call to stand for congregational prayer, a set time after the adhan that depends on the country.
_Avoid_: Iqamah, second call

**Khutbah time**:
When the Friday sermon starts. It takes the place of the **iqama** for Jumu'ah.
_Avoid_: Sermon time, Friday iqama

**Calculation method**:
The published rule, such as Umm al-Qura, that turns the sun's position into Fajr and Isha times.
_Avoid_: Convention, authority

## Remembrance

**Dhikr**:
One remembrance phrase, with the number of times it is said.
_Avoid_: Zikr, phrase

**Adhkar set**:
An ordered group of **dhikr** said together, such as the morning adhkar or the adhkar after prayer.
_Avoid_: Adhkar list, routine

**Virtue**:
What a hadith promises for saying a **dhikr**, shown only where Hisn al-Muslim gives it.
_Avoid_: Reward, benefit, fadl

**Own dhikr**:
A **dhikr** the person wrote, with an optional target. Without a target it is a free counter.
_Avoid_: Custom dhikr, tasbih

**Follow-up**:
The one quiet notification that may come after a prayer to offer an **adhkar set**.
_Avoid_: Adhkar alert, second notification
